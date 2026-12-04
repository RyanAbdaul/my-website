package com.ryan.personal_website_backend.course.internal;

public enum CourseStatus {
    /** Being built: hidden from the public catalog. */
    DRAFT,
    /** Listed and open for enrollment. */
    ACTIVE,
    /** Listed; all content has been published. */
    COMPLETED,
    /** Hidden from the catalog; existing students keep access. */
    ARCHIVED;

    public boolean listed() {
        return this == ACTIVE || this == COMPLETED;
    }
}
