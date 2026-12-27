package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.Localized;
import com.fasterxml.jackson.annotation.JsonRawValue;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// ---------------------------------------------------------------- student-facing

/** {@code downloadUrl} is set for uploaded files (needs the student's token); {@code url} for links. */
record ResourceView(UUID id, @Localized String title, String url, String fileName, Long fileSize, String downloadUrl) {
}

record SubmissionView(UUID id, UUID assignmentId, String code, String studentNote, String status, String feedback,
                      String correctedSolution, Instant submittedAt, Instant reviewedAt, Instant feedbackDueBy) {
}

record ExampleView(String input, String output, @Localized String explanation) {
}

/** The model solution is only included once one of the student's submissions has been reviewed. */
record AssignmentView(UUID id, UUID lessonId, @Localized String title, String level, @Localized String instructions, List<ExampleView> examples, String language, String starterCode,
                      String solution, @Localized String solutionExplanation, List<SubmissionView> submissions) {
}

record LessonExtras(UUID lessonId, @Localized String lessonTitle, UUID courseId, @Localized String courseTitle, List<ResourceView> resources, List<AssignmentView> assignments, boolean canSubmit) {
}

/** A course the student has, with every class (video) that has assignments, in course order. */
record BoardCourse(UUID courseId, @Localized String title, String thumbnailLink, List<BoardClass> classes) {
}

record BoardClass(UUID lessonId, @Localized String title, @Localized String sectionTitle, List<BoardAssignment> assignments) {
}

/** {@code statuses}: one for each of the student's attempts, newest first. The page works the fight out from them. */
record BoardAssignment(UUID id, @Localized String title, String level, String language, List<String> statuses) {
}

/** One row per assignment the student worked on, with their latest attempt. */
record MyAssignmentRow(UUID assignmentId, @Localized String assignmentTitle, UUID lessonId, @Localized String lessonTitle, UUID courseId,
                       @Localized String courseTitle, int attempts, SubmissionView latest) {
}

record SubmitRequest(@NotBlank @Size(max = 100_000, message = "is too long") String code,
                     @Size(max = 2000) String note) {
}

// ---------------------------------------------------------------- admin

record AdminAssignment(UUID id, UUID lessonId, String title, String instructions, List<AssignmentExample> examples, List<AssignmentCheck> checks, String language, String starterCode,
                       String solution, String solutionExplanation, Integer orderIndex, long submissions,
                       long pendingSubmissions) {
}

record AdminLessonExtras(UUID lessonId, String lessonTitle, List<ResourceView> resources,
                         List<AdminAssignment> assignments) {
}

/** Without {@code examples} or {@code checks}, the ones it has stay. */
record AssignmentRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 20_000) String instructions,
        @Size(max = 20) List<@Valid AssignmentExample> examples,
        @Size(max = 10) List<@NotNull @Valid AssignmentCheck> checks,
        @NotBlank @Pattern(regexp = "java|python|sql|javascript|typescript|html|css|text") String language,
        @Size(max = 50_000) String starterCode,
        @Size(max = 50_000) String solution,
        @Size(max = 20_000) String solutionExplanation
) {
}

/** Runs the model solution alone, to see what will be expected from the students. */
record TryChecksRequest(@NotBlank @Pattern(regexp = "python|sql") String language, @NotBlank @Size(max = 50_000) String solution,
                        @NotEmpty @Size(max = 10) List<@NotNull @Valid AssignmentCheck> checks) {
}

record ResourceLinkRequest(@NotBlank @Size(max = 255) String title,
                           @NotBlank @Pattern(regexp = "^https?://\\S+$", message = "must be a full http(s) link") String url) {
}

record AdminSubmissionRow(UUID id, String status, Instant submittedAt, Instant reviewedAt, Instant feedbackDueBy,
                          UUID studentId, String studentName, String studentEmail, UUID assignmentId,
                          String assignmentTitle, UUID lessonId, String lessonTitle, UUID courseId, String courseTitle,
                          long attempt, String checkResult) {
}

/** {@code check}: what running the code showed, as the code runner wrote it. The student's {@link SubmissionView} has nothing of it. */
record AdminSubmissionDetail(AdminSubmissionRow submission, String code, String studentNote, String feedback,
                             String correctedSolution, String instructions, String language, String modelSolution,
                             String solutionExplanation, List<SubmissionView> previousAttempts,
                             @JsonRawValue String check) {
}

record SubmissionReviewRequest(
        @NotNull @Pattern(regexp = "APPROVED|NEEDS_WORK") String status,
        @NotBlank(message = "please tell the student what was good or what to fix") @Size(max = 20_000) String feedback,
        @Size(max = 50_000) String correctedSolution
) {
}
