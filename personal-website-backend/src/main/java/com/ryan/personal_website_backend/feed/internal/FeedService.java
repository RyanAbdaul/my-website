package com.ryan.personal_website_backend.feed.internal;

import com.ryan.personal_website_backend.course.CourseCatalog;
import com.ryan.personal_website_backend.course.CourseSummary;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.YouTubeLinks;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class FeedService {

    static final int FEED_PAGE_SIZE = 10;
    static final int COMMENT_PAGE_SIZE = 20;
    static final int MAX_TAGS = 10;
    static final int MAX_TAG_LENGTH = 40;

    private final ShortVideoRepo shorts;
    private final ShortCommentRepo comments;
    private final CourseCatalog courseCatalog;
    private final StudentDirectory studentDirectory;

    // ------------------------------------------------------------ public feed

    PageResponse<ShortResponse> feed(Collection<String> tags, int page) {
        Set<String> wanted = tags == null ? Set.of() : tags.stream()
                .map(FeedService::normalizeTag).filter(Objects::nonNull).collect(Collectors.toSet());
        PageRequest pageable = PageRequest.of(Math.max(page, 0), FEED_PAGE_SIZE);
        Page<ShortVideo> result = wanted.isEmpty()
                ? shorts.newestFirst(pageable)
                : shorts.newestFirstWithAnyTag(wanted, pageable);
        PageResponse<ShortResponse> found = toResponses(result);
        return new PageResponse<>(withSuggestedCourses(found.items()), found.page(), found.size(), found.totalItems(), found.totalPages());
    }

    /** What visitors see: a short the admin didn't link to a course points to the one that fits its tags. */
    ShortResponse getPublic(UUID id) {
        requirePublic(id);
        return withSuggestedCourses(List.of(get(id))).getFirst();
    }

    /** Only the course the admin picked, so the edit form never saves a suggestion as a choice. */
    ShortResponse get(UUID id) {
        return toResponses(List.of(require(id))).getFirst();
    }

    List<TagResponse> tags() {
        return shorts.tagCounts().stream().map(row -> new TagResponse(row.getTag(), row.getCount())).toList();
    }

    PageResponse<CommentResponse> comments(UUID shortId, int page) {
        requirePublic(shortId);
        Page<ShortComment> result = commentPage(shortId, page);
        Map<UUID, StudentRef> authors = authorsOf(result.getContent());
        return PageResponse.of(result, c -> new CommentResponse(c.getId(), c.getShortId(),
                nameOf(authors.get(c.getStudentId())), c.getBody(), c.getCreatedAt()));
    }

    @Transactional
    CommentResponse addComment(UUID shortId, String studentEmail, CommentRequest request) {
        requirePublic(shortId);
        StudentRef author = studentDirectory.requireByEmail(studentEmail);
        ShortComment comment = new ShortComment();
        comment.setShortId(shortId);
        comment.setStudentId(author.id());
        comment.setBody(request.body().trim());
        comment = comments.saveAndFlush(comment);
        return new CommentResponse(comment.getId(), shortId, author.name(), comment.getBody(),
                comment.getCreatedAt() == null ? Instant.now() : comment.getCreatedAt());
    }

    // ------------------------------------------------------------ admin

    PageResponse<ShortResponse> adminList(String query, int page) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), 20);
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return toResponses(shorts.searchByTitle(q, pageable));
    }

    @Transactional
    ShortResponse create(ShortRequest request) {
        String youtubeId = YouTubeLinks.videoId(request.url());
        if (shorts.existsByYoutubeId(youtubeId)) throw new ConflictException("This short is already in the feed.");
        ShortVideo shortVideo = new ShortVideo();
        shortVideo.setYoutubeId(youtubeId);
        apply(shortVideo, request);
        if (shortVideo.getPublishedAt() == null) shortVideo.setPublishedAt(Instant.now());
        return get(shorts.saveAndFlush(shortVideo).getId());
    }

    @Transactional
    ShortResponse update(UUID id, ShortRequest request) {
        ShortVideo shortVideo = require(id);
        String youtubeId = YouTubeLinks.videoId(request.url());
        if (shorts.existsByYoutubeIdAndIdNot(youtubeId, id)) {
            throw new ConflictException("Another short in the feed already uses this video.");
        }
        shortVideo.setYoutubeId(youtubeId);
        apply(shortVideo, request);
        return get(shorts.saveAndFlush(shortVideo).getId());
    }

    @Transactional
    void delete(UUID id) {
        ShortVideo shortVideo = require(id);
        shortVideo.setDeletedAt(Instant.now());
        ActivityNote.about(shortVideo.getTitle());
    }

    PageResponse<AdminCommentResponse> adminComments(UUID shortId, int page) {
        require(shortId);
        Page<ShortComment> result = commentPage(shortId, page);
        Map<UUID, StudentRef> authors = authorsOf(result.getContent());
        return PageResponse.of(result, c -> {
            StudentRef author = authors.get(c.getStudentId());
            return new AdminCommentResponse(c.getId(), c.getShortId(), nameOf(author),
                    author == null ? null : author.email(), c.getBody(), c.getCreatedAt());
        });
    }

    @Transactional
    void deleteComment(UUID commentId) {
        if (!comments.existsById(commentId)) throw new NotFoundException("Comment not found.");
        comments.deleteById(commentId);
    }

    // ------------------------------------------------------------ helpers

    private void apply(ShortVideo shortVideo, ShortRequest request) {
        shortVideo.setTitle(request.title().trim());
        if (request.draft() != null) shortVideo.setDraft(request.draft());
        ActivityNote.about(shortVideo.getTitle());
        if (request.courseId() != null) courseCatalog.require(request.courseId());
        shortVideo.setCourseId(request.courseId());
        if (request.publishedAt() != null) shortVideo.setPublishedAt(request.publishedAt());
        Set<String> tags = new LinkedHashSet<>();
        if (request.tags() != null) {
            for (String raw : request.tags()) {
                String tag = normalizeTag(raw);
                if (tag != null) tags.add(tag);
            }
        }
        if (tags.size() > MAX_TAGS) throw new BadRequestException("A short can have at most " + MAX_TAGS + " tags.");
        shortVideo.getTags().clear();
        shortVideo.getTags().addAll(tags);
    }

    /** Lower-case, no leading '#', inner whitespace collapsed to '-'. Null when nothing is left. */
    static String normalizeTag(String raw) {
        if (raw == null) return null;
        String tag = raw.trim().replaceFirst("^#+", "").trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "-");
        if (tag.isEmpty()) return null;
        if (tag.length() > MAX_TAG_LENGTH) {
            throw new BadRequestException("Tags can be at most " + MAX_TAG_LENGTH + " characters.");
        }
        return tag;
    }

    private void requirePublic(UUID id) {
        if (require(id).isDraft()) throw new NotFoundException("Short not found.");
    }

    private ShortVideo require(UUID id) {
        return shorts.findById(id).orElseThrow(() -> new NotFoundException("Short not found."));
    }

    private Page<ShortComment> commentPage(UUID shortId, int page) {
        return comments.findByShortIdOrderByCreatedAtDesc(shortId, PageRequest.of(Math.max(page, 0), COMMENT_PAGE_SIZE));
    }

    private Map<UUID, StudentRef> authorsOf(List<ShortComment> list) {
        return studentDirectory.findAllById(list.stream().map(ShortComment::getStudentId).collect(Collectors.toSet()));
    }

    private static String nameOf(StudentRef student) {
        return student == null ? "Former student" : student.name();
    }

    private List<ShortResponse> withSuggestedCourses(List<ShortResponse> items) {
        if (items.stream().allMatch(item -> item.course() != null)) return items;
        List<CourseSummary> courses = courseCatalog.all();
        return items.stream().map(item -> item.course() != null ? item : CourseMatcher.bestMatch(item.tags(), courses)
                .map(course -> new ShortResponse(item.id(), item.youtubeId(), item.title(), item.tags(),
                        new CourseLink(course.id(), course.title()), item.publishedAt(), item.commentCount(), item.draft()))
                .orElse(item)).toList();
    }

    private PageResponse<ShortResponse> toResponses(Page<ShortVideo> page) {
        List<ShortResponse> items = toResponses(page.getContent());
        return new PageResponse<>(items, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    private List<ShortResponse> toResponses(List<ShortVideo> list) {
        if (list.isEmpty()) return List.of();
        Set<UUID> ids = list.stream().map(ShortVideo::getId).collect(Collectors.toSet());
        Map<UUID, Long> commentCounts = comments.countByShortIds(ids).stream()
                .collect(Collectors.toMap(ShortCommentRepo.CommentCount::getShortId, ShortCommentRepo.CommentCount::getCount));
        Map<UUID, CourseSummary> courses = courseCatalog.findAll(list.stream()
                .map(ShortVideo::getCourseId).filter(Objects::nonNull).collect(Collectors.toSet()));
        return list.stream().map(s -> {
            CourseSummary course = s.getCourseId() == null ? null : courses.get(s.getCourseId());
            return new ShortResponse(s.getId(), s.getYoutubeId(), s.getTitle(),
                    s.getTags().stream().sorted().toList(),
                    course == null ? null : new CourseLink(course.id(), course.title()),
                    s.getPublishedAt(), commentCounts.getOrDefault(s.getId(), 0L), s.isDraft());
        }).toList();
    }
}
