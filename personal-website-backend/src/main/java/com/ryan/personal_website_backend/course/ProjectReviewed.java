package com.ryan.personal_website_backend.course;

import java.util.UUID;

/** The admin approved the project of a course (its boss is beaten) or sent it back. Not published when only the feedback changes. */
public record ProjectReviewed(UUID studentId, UUID courseId, String projectTitle, boolean approved) {
}
