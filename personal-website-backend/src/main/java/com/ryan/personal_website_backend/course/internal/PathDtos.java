package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.Localized;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// ---------------------------------------------------------------- for visitors and students

/** {@code beatenAt}: when this student's project was approved; null for everybody else. */
record PathCourseView(CourseResponse course, String boss, String scene, boolean hasProject, Instant beatenAt) {
}

/**
 * {@code price}: for all of it, 0 when nobody has to buy it. {@code regularPrice}: what its courses cost one by one, only when
 * that is more. {@code restPrice}: the same without the courses this student has; null when they can't all be bought alone.
 * {@code owned}: this student bought it.
 */
record PathView(UUID id, @Localized String title, @Localized String description, PathStatus status, PathKind kind, BigDecimal price,
                BigDecimal regularPrice, BigDecimal restPrice, boolean forSale, boolean owned, List<PathCourseView> courses) {
}

/** {@code instructions} are only for those who have the course. {@code submissions}: the student's own, newest first. */
record CourseProjectView(UUID id, UUID courseId, @Localized String courseTitle, @Localized String title, @Localized String instructions,
                         String boss, String scene, boolean canSubmit, List<ProjectSubmissionView> submissions) {
}

record ProjectSubmissionView(UUID id, String repoUrl, String liveUrl, String studentNote, String status, String feedback,
                             Instant submittedAt, Instant reviewedAt) {
}

/** A boss that stands in a course, and when the student beat it. */
record BossView(String boss, UUID courseId, @Localized String courseTitle, Instant beatenAt) {
}

record ProjectAnswerRequest(
        @NotBlank @Size(max = 1000) @Pattern(regexp = "^https?://\\S+$", message = "The link must start with https://") String repoUrl,
        @Size(max = 1000) @Pattern(regexp = "^$|^https?://\\S+$", message = "The link must start with https://") String liveUrl,
        @Size(max = 2000) String note
) {
}

// ---------------------------------------------------------------- for the admin

/** {@code owners}: how many bought it. {@code forSale} is false for a package that has stopped being cheaper than its courses. */
record AdminPath(UUID id, String title, String description, PathStatus status, PathKind kind, BigDecimal price, boolean forSale, long owners,
                 List<UUID> courseIds) {
}

record PathRequest(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 5000) String description,
        @NotNull PathStatus status,
        /** Null keeps it as it is; a new one is a path. */
        PathKind kind,
        /** Null keeps it as it is; a new one costs nothing. */
        @DecimalMin("0.0") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @NotNull @Size(max = 100) List<@NotNull UUID> courseIds
) {
}

/** The end of a course: its boss, its colour on the map, and its project (null: it has none). */
record CourseEnd(
        @Pattern(regexp = "^[a-z0-9-]{1,60}$") String boss,
        @Pattern(regexp = "^[a-z]{1,20}$") String scene,
        @Valid ProjectText project
) {
}

record ProjectText(@NotBlank @Size(max = 255) String title, @NotBlank @Size(max = 20_000) String instructions) {
}

record AdminProjectRow(UUID id, String status, Instant submittedAt, Instant reviewedAt, Instant feedbackDueBy, UUID studentId, String studentName,
                       String studentEmail, UUID courseId, String courseTitle, String projectTitle, String boss, int attempt) {
}

record AdminProjectDetail(AdminProjectRow submission, String repoUrl, String liveUrl, String studentNote, String feedback,
                          String instructions, List<ProjectSubmissionView> previousAttempts) {
}

record ProjectReviewRequest(
        @NotNull @Pattern(regexp = "APPROVED|NEEDS_WORK") String status,
        @NotBlank(message = "please tell the student what was good or what to fix") @Size(max = 20_000) String feedback
) {
}
