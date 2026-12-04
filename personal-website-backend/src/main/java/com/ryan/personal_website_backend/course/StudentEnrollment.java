package com.ryan.personal_website_backend.course;

import java.time.Instant;
import java.util.UUID;

public record StudentEnrollment(UUID enrollmentId, UUID courseId, String courseTitle, AccessSource source,
                                Instant enrolledAt, int completedLessons, int totalLessons) {
}
