package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.course.CourseCatalog;
import com.ryan.personal_website_backend.course.CourseSummary;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CatalogService implements CourseCatalog {

    private static final EnumSet<CourseStatus> LISTED = EnumSet.of(CourseStatus.ACTIVE, CourseStatus.COMPLETED);

    private final CourseRepo courseRepo;
    private final LessonRepo lessonRepo;
    private final EnrollmentRepo enrollmentRepo;

    // ------------------------------------------------------------ public catalog

    List<CourseResponse> listPublic(String title, BigDecimal minPrice, BigDecimal maxPrice) {
        String normalized = title == null ? "" : title.trim().toLowerCase();
        return toResponses(courseRepo.search(LISTED, normalized, minPrice, maxPrice));
    }

    List<CourseResponse> featured() {
        return listPublic(null, null, null).stream().limit(6).toList();
    }

    /** Drafts and courses that come soon only open for the admin; archived courses stay reachable for their students. */
    CourseResponse get(UUID courseId, boolean viewerIsAdmin) {
        Course course = require(courseId, viewerIsAdmin);
        return toResponses(List.of(course)).getFirst();
    }

    Course require(UUID courseId, boolean viewerIsAdmin) {
        return courseRepo.findById(courseId)
                .filter(course -> viewerIsAdmin || course.getStatus().hasPage())
                .orElseThrow(() -> new NotFoundException("Course not found."));
    }

    // ------------------------------------------------------------ admin

    List<AdminCourseRow> listForAdmin() {
        List<Course> courses = courseRepo.findAllByOrderByCreateTimeDesc();
        Map<UUID, long[]> lessonStats = lessonStats(courses.stream().map(Course::getId).toList());
        Map<UUID, Long> enrollments = enrollmentRepo.countByCourse().stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
        return courses.stream().map(course -> {
            long[] stats = lessonStats.getOrDefault(course.getId(), new long[2]);
            return new AdminCourseRow(course.getId(), course.getTitle(), course.getDescription(),
                    course.getCreateTime() == null ? null : course.getCreateTime().toInstant(),
                    course.getThumbnailLink(), course.getPrice(), course.getStatus(), stats[0], stats[1],
                    enrollments.getOrDefault(course.getId(), 0L));
        }).toList();
    }

    @Transactional
    CourseResponse create(CourseRequest request) {
        Course course = new Course();
        apply(course, request);
        return get(courseRepo.save(course).getId(), true);
    }

    @Transactional
    CourseResponse update(UUID courseId, CourseRequest request) {
        Course course = require(courseId, true);
        apply(course, request);
        return get(courseId, true);
    }

    /** To the trash. Everything in it, enrollments included, stays and comes back with a restore. */
    @Transactional
    void delete(UUID courseId) {
        Course course = require(courseId, true);
        course.setDeletedAt(java.time.Instant.now());
        ActivityNote.about(course.getTitle());
    }

    private static void apply(Course course, CourseRequest request) {
        course.setTitle(request.title().trim());
        ActivityNote.about(course.getTitle());
        course.setDescription(request.description().trim());
        course.setPrice(request.price());
        course.setThumbnailLink(request.thumbnailLink() == null || request.thumbnailLink().isBlank()
                ? null : request.thumbnailLink().trim());
        course.setStatus(request.status() == null ? CourseStatus.DRAFT : request.status());
        if (request.freeLessons() != null) course.setFreeLessons(request.freeLessons());
    }

    // ------------------------------------------------------------ CourseCatalog API

    @Override
    public Optional<CourseSummary> find(UUID courseId) {
        return courseRepo.findById(courseId).map(CatalogService::summary);
    }

    @Override
    public CourseSummary require(UUID courseId) {
        return find(courseId).orElseThrow(() -> new NotFoundException("Course not found."));
    }

    @Override
    public Map<UUID, CourseSummary> findAll(Collection<UUID> courseIds) {
        return courseRepo.findAllById(courseIds).stream()
                .map(CatalogService::summary)
                .collect(Collectors.toMap(CourseSummary::id, Function.identity()));
    }

    @Override
    public List<CourseSummary> all() {
        return courseRepo.findAllByOrderByCreateTimeDesc().stream().map(CatalogService::summary).toList();
    }

    // ------------------------------------------------------------ mapping

    List<CourseResponse> toResponses(List<Course> courses) {
        Map<UUID, long[]> stats = lessonStats(courses.stream().map(Course::getId).toList());
        return courses.stream().map(course -> toResponse(course, stats.getOrDefault(course.getId(), new long[2])))
                .toList();
    }

    static CourseResponse toResponse(Course course, long[] stats) {
        return new CourseResponse(course.getId(), course.getTitle(), course.getDescription(),
                course.getCreateTime() == null ? null : course.getCreateTime().toInstant(),
                course.getThumbnailLink(), course.getPrice(), course.getStatus(), stats[0], stats[1], course.getFreeLessons());
    }

    /** courseId → [lessonCount, totalMinutes] */
    Map<UUID, long[]> lessonStats(Collection<UUID> courseIds) {
        if (courseIds.isEmpty()) return Map.of();
        Map<UUID, long[]> result = new HashMap<>();
        for (Object[] row : lessonRepo.statsByCourse(courseIds)) {
            result.put((UUID) row[0], new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }
        return result;
    }

    private static CourseSummary summary(Course course) {
        return new CourseSummary(course.getId(), course.getTitle(), course.getPrice(), course.getThumbnailLink(),
                course.getStatus() == CourseStatus.ACTIVE || course.getStatus() == CourseStatus.COMPLETED);
    }
}
