package com.ryan.personal_website_backend.course;

import java.util.UUID;

/** A student sent the project of a course, and it needs a review. Published after commit. */
public record ProjectSubmitted(UUID submissionId, String studentName, String projectTitle, String courseTitle) {
}
