package com.ryan.personal_website_backend.article.internal;

import com.ryan.personal_website_backend.article.ArticleLookup;
import com.ryan.personal_website_backend.article.ArticlePublished;
import com.ryan.personal_website_backend.article.ArticleSnapshot;
import com.ryan.personal_website_backend.course.CourseCatalog;
import com.ryan.personal_website_backend.course.CourseSummary;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.YouTubeLinks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
@Transactional(readOnly = true)
class ArticleService implements ArticleLookup {

    private final ArticleRepo articleRepo;
    private final TagRepo tagRepo;
    private final CourseCatalog courses;
    private final ApplicationEventPublisher events;

    public List<ResponseArticleDTO> getAllArticles(String query, List<String> tags, Boolean video, LocalDate from, LocalDate to) {
        Specification<Article> specification = Specification.allOf(
                published(), hasVideo(video), hasQuery(query), hasAnyTag(tags), createdOnOrAfter(from), createdBefore(to)
        );
        return toResponses(articleRepo.findAll(specification, Sort.by(Sort.Direction.DESC, "publishedAt")));
    }

    /** Newest work first, drafts included. */
    List<ResponseArticleDTO> getArticlesForAdmin() {
        return toResponses(articleRepo.findAll(Sort.by(Sort.Direction.DESC, "createTime")));
    }

    public ResponseArticleDTO getArticleById(UUID id, boolean admin) {
        Article article = articleRepo.findById(id).filter(found -> admin || !found.isDraft())
                .orElseThrow(() -> new NotFoundException("Article with ID " + id + " not found"));
        return mapToResponseDTO(article);
    }

    @Transactional
    public ResponseArticleDTO createArticle(CreateArticleDTO dto) {
        Article article = new Article();
        article.setTitle(dto.getTitle());
        article.setContent(dto.getContent());
        article.setTags(resolveTags(dto.getTags()));
        apply(article, dto.getVideoUrl(), dto.getCourseId(), Boolean.TRUE.equals(dto.getDraft()));
        return mapToResponseDTO(article);
    }

    @Transactional
    public ResponseArticleDTO updateArticle(UUID id, UpdateArticleDTO dto) {
        Article article = articleRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Article with ID " + id + " not found"));

        article.setTitle(dto.getTitle());
        article.setContent(dto.getContent());
        article.setTags(resolveTags(dto.getTags()));
        apply(article, dto.getVideoUrl(), dto.getCourseId(), dto.getDraft() == null ? article.isDraft() : dto.getDraft());
        return mapToResponseDTO(article);
    }

    /** Announces the article (LinkedIn) the first time it goes public, never while it is a draft. */
    private void apply(Article article, String videoUrl, UUID courseId, boolean draft) {
        article.setYoutubeId(videoUrl == null || videoUrl.isBlank() ? null : YouTubeLinks.videoId(videoUrl));
        article.setCourseId(courseId == null ? null : courses.require(courseId).id());
        article.setDraft(draft);
        boolean firstTime = !draft && article.getPublishedAt() == null;
        if (firstTime) article.setPublishedAt(Timestamp.from(Instant.now()));
        articleRepo.saveAndFlush(article);
        ActivityNote.about(article.getTitle());
        if (firstTime) events.publishEvent(new ArticlePublished(article.getId()));
    }

    public List<ResponseArticleDTO> getArticlesByTag(String tagName) {
        return toResponses(articleRepo.findByTagsNameIgnoreCaseAndDraftFalse(tagName));
    }

    @Transactional
    public void deleteArticle(UUID id) {
        Article article = articleRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Article with ID " + id + " not found"));
        article.setDeletedAt(Instant.now());
        ActivityNote.about(article.getTitle());
    }

    private List<Tag> resolveTags(List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return new ArrayList<>();
        }
        List<Tag> tags = new ArrayList<>();
        for (String tagName : tagNames) {
            String trimmedName = tagName.trim();
            if (!trimmedName.isEmpty()) {
                Tag tag = tagRepo.findByNameIgnoreCase(trimmedName)
                        .orElseGet(() -> {
                            Tag newTag = new Tag();
                            newTag.setName(trimmedName);
                            return tagRepo.save(newTag);
                        });
                tags.add(tag);
            }
        }
        return tags;
    }

    @Override
    public java.util.Optional<ArticleSnapshot> find(UUID articleId) {
        return articleRepo.findById(articleId).filter(article -> !article.isDraft()).map(article -> new ArticleSnapshot(article.getId(), article.getTitle(),
                article.getContent(), article.getTags() == null ? List.of() : article.getTags().stream().map(Tag::getName).toList()));
    }

    private ResponseArticleDTO mapToResponseDTO(Article article) {
        return toResponses(List.of(article)).getFirst();
    }

    private List<ResponseArticleDTO> toResponses(List<Article> articles) {
        Map<UUID, CourseSummary> linked = courses.findAll(articles.stream().map(Article::getCourseId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        return articles.stream().map(article -> response(article, linked.get(article.getCourseId()))).toList();
    }

    private static ResponseArticleDTO response(Article article, CourseSummary course) {
        List<String> tagNames = article.getTags() != null ?
                article.getTags().stream().map(Tag::getName).toList() : List.of();

        return ResponseArticleDTO.builder()
                .id(article.getId())
                .title(article.getTitle())
                .content(article.getContent())
                .createTime(article.getPublishedAt() == null ? article.getCreateTime() : article.getPublishedAt())
                .tags(tagNames)
                .draft(article.isDraft())
                .youtubeId(article.getYoutubeId())
                .courseId(article.getCourseId())
                .courseTitle(course == null || !course.purchasable() ? null : course.title())
                .build();
    }

    private static Specification<Article> published() {
        return (root, criteriaQuery, builder) -> builder.isFalse(root.get("draft"));
    }

    /** True: only video reflections. False: only plain articles. Null: both. */
    private static Specification<Article> hasVideo(Boolean video) {
        return (root, criteriaQuery, builder) -> video == null ? builder.conjunction()
                : video ? builder.isNotNull(root.get("youtubeId")) : builder.isNull(root.get("youtubeId"));
    }

    private Specification<Article> hasQuery(String query) {
        return (root, criteriaQuery, builder) -> {
            if (query == null || query.isBlank()) return builder.conjunction();
            String pattern = "%" + query.trim().toLowerCase() + "%";
            return builder.or(
                    builder.like(builder.lower(root.get("title")), pattern),
                    builder.like(builder.lower(root.get("content")), pattern)
            );
        };
    }

    private Specification<Article> hasAnyTag(List<String> tags) {
        return (root, criteriaQuery, builder) -> {
            if (tags == null || tags.isEmpty()) return builder.conjunction();
            criteriaQuery.distinct(true);
            List<String> normalizedTags = tags.stream().filter(tag -> tag != null && !tag.isBlank())
                    .map(tag -> tag.trim().toLowerCase()).toList();
            if (normalizedTags.isEmpty()) return builder.conjunction();
            return builder.lower(root.join("tags").get("name")).in(normalizedTags);
        };
    }

    private Specification<Article> createdOnOrAfter(LocalDate from) {
        return (root, criteriaQuery, builder) -> from == null ? builder.conjunction()
                : builder.greaterThanOrEqualTo(root.get("publishedAt"), Timestamp.valueOf(from.atStartOfDay()));
    }

    private Specification<Article> createdBefore(LocalDate to) {
        return (root, criteriaQuery, builder) -> to == null ? builder.conjunction()
                : builder.lessThan(root.get("publishedAt"), Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
    }
}
