package com.ryan.personal_website_backend.course.internal;

public enum CourseStatus {
    /** Being built: hidden from the public catalog. */
    DRAFT,
    /** Announced: shown closed on the paths it is in, and nowhere else. It has no page of its own yet. */
    COMING_SOON,
    /** Listed and open for enrollment. */
    ACTIVE,
    /** Listed; all content has been published. */
    COMPLETED,
    /** Hidden from the catalog; existing students keep access. */
    ARCHIVED;

    public boolean listed() {
        return this == ACTIVE || this == COMPLETED;
    }

    /** Whether it has a page that visitors can open. An archived course keeps its page for its students. */
    public boolean hasPage() {
        return this != DRAFT && this != COMING_SOON;
    }

    public boolean onPaths() {
        return listed() || this == COMING_SOON;
    }
}
