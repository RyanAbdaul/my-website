package com.ryan.personal_website_backend.course;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who can watch which course. */
public interface CourseAccess {

    boolean hasAccess(UUID studentId, UUID courseId);

    /** Idempotent: granting access a student already has is a no-op. */
    void grant(UUID studentId, UUID courseId, AccessSource source);

    /** Idempotent: revoking access a student does not have is a no-op. */
    void revoke(UUID studentId, UUID courseId);

    List<StudentEnrollment> enrollmentsOf(UUID studentId);

    Map<UUID, Long> enrollmentCounts(Collection<UUID> studentIds);

    long totalEnrollments();
}
