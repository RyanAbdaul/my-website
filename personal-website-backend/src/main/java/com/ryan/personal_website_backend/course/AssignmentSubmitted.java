package com.ryan.personal_website_backend.course;

import java.util.UUID;

/** A student submitted an assignment that needs review. Published after commit. */
public record AssignmentSubmitted(UUID submissionId, String studentName, String assignmentTitle, String courseTitle) {
}
