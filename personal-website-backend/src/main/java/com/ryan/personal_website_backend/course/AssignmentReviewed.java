package com.ryan.personal_website_backend.course;

import java.util.UUID;

/** The admin approved an answer or sent it back. Published after commit, and not again when only the feedback changes. */
public record AssignmentReviewed(UUID studentId, UUID lessonId, UUID assignmentId, String assignmentTitle, boolean approved) {
}
