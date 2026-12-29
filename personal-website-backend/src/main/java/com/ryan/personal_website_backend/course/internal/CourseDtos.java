package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.Localized;
import com.ryan.personal_website_backend.course.AccessSource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// ---------------------------------------------------------------- responses

/** {@code price}: what it costs alone. When that is 0 and it isn't {@code free}, it is sold only with a path. */
record CourseResponse(UUID id, @Localized String title, @Localized String description, Instant createTime, String thumbnailLink,
                      BigDecimal price, boolean free, CourseStatus status, long lessonCount, long totalMinutes, int freeLessons,
                      boolean alwaysFree) {
}

record AdminCourseRow(UUID id, String title, String description, Instant createTime, String thumbnailLink,
                      BigDecimal price, boolean free, CourseStatus status, long lessonCount, long totalMinutes,
                      long enrollmentCount, boolean alwaysFree) {
}

/**
 * {@code videoLink} is null and {@code locked} true when the viewer has no access to the lesson.
 * {@code free}: anyone can watch it. {@code freePreview}: because the admin marked this very lesson,
 * not because of its unit or its place at the start of the course.
 */
record LessonView(UUID id, UUID courseId, UUID unitId, @Localized String title, String videoLink, Integer durationMinutes,
                  boolean freePreview, boolean free, Integer orderIndex, Instant createTime, boolean locked,
                  long resourceCount, long assignmentCount, boolean draft) {
}

record UnitView(UUID id, UUID sectionId, @Localized String title, @Localized String description, Integer orderIndex,
                boolean freePreview, List<LessonView> lessons) {
}

record SectionView(UUID id, UUID courseId, @Localized String title, @Localized String description, Integer orderIndex,
                   List<UnitView> units) {
}

/** Admin view of a whole course outline, including lessons that were never placed in a unit. */
record CurriculumResponse(UUID courseId, String courseTitle, List<SectionView> sections,
                          List<LessonView> unassignedLessons) {
}

record CourseProgressResponse(List<UUID> completedLessonIds, UUID lastLessonId) {
}

record MyCourseResponse(CourseResponse course, AccessSource source, Instant enrolledAt,
                        int completedLessons, UUID lastLessonId) {
}

record ReviewResponse(UUID id, String studentName, UUID courseId, Integer rating, String comment,
                      Instant createTime) {
}

record CourseEnrollmentRow(UUID enrollmentId, UUID studentId, String studentName, String studentEmail,
                           AccessSource source, Instant enrolledAt) {
}

record AccessCodeResponse(UUID id, String code, UUID courseId, String courseTitle, Integer maxRedemptions,
                          int redemptions, Instant expiresAt, String note, boolean active, boolean usable,
                          Instant createdAt) {
}

record RedeemResponse(UUID courseId, @Localized String courseTitle) {
}

// ---------------------------------------------------------------- requests

record CourseRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank String description,
        @NotNull @DecimalMin("0.0") BigDecimal price,
        String thumbnailLink,
        CourseStatus status,
        /** Null keeps it as it is; new courses without it get the default. */
        @Min(0) @Max(1000) Integer freeLessons,
        /** Free even in a paid path; only without a price. Null keeps it as it is. */
        Boolean alwaysFree
) {
}

/** {@code position} is 1-based; null appends at the end. */
record SectionRequest(@NotBlank @Size(max = 255) String title, @Size(max = 5000) String description,
                      @Min(1) Integer position) {
}

record UnitRequest(@NotBlank @Size(max = 255) String title, @Size(max = 5000) String description,
                   @Min(1) Integer position,
                   /** Null keeps it as it is. */
                   Boolean freePreview) {
}

record LessonRequest(
        @NotBlank @Size(max = 255) String title,
        @Pattern(regexp = "^$|^https?://\\S+$", message = "must be a full http(s) link") String videoLink,
        @Min(0) @Max(1440) Integer durationMinutes,
        Boolean freePreview,
        @Min(1) Integer position,
        /** Null keeps it as it is; new lessons without it are published. */
        Boolean draft
) {
}

/** Lesson id → minutes. */
record LessonLengths(@NotEmpty @Size(max = 500) java.util.Map<@NotNull UUID, @NotNull @Min(1) @Max(1440) Integer> minutes) {
}

record BulkLessonsRequest(@NotEmpty @Size(max = 200) List<@Valid LessonRequest> lessons) {
}

/** Moves a unit to another section, or a lesson to another unit, at a 1-based position (null = end). */
record MoveRequest(@NotNull UUID targetId, @Min(1) Integer position) {
}

record ReorderRequest(@NotNull List<UUID> ids) {
}

record ProgressUpdate(@NotNull Boolean isComplete) {
}

record LastLessonRequest(@NotNull UUID lessonId) {
}

record ReviewRequest(@NotNull UUID courseId, @NotNull @Min(1) @Max(5) Integer rating,
                     @Size(max = 4000) String comment) {
}

record AccessCodeRequest(
        @NotNull UUID courseId,
        @Pattern(regexp = "^$|^[A-Za-z0-9-]{4,40}$", message = "use 4–40 letters, digits or dashes") String code,
        @Min(1) Integer maxRedemptions,
        Instant expiresAt,
        @Size(max = 255) String note
) {
}

record RedeemRequest(@NotBlank @Size(max = 40) String code) {
}
