package com.ryan.personal_website_backend.course.internal;

public enum CourseStatus {
    /** Being built: hidden from the public catalog. */
    DRAFT,
    /** Announced: shown closed on the paths it is in, and nowhere else. It has no page of its own yet. */
    COMING_SOON,
    /** Listed and open for enrollment. */
    ACTIVE,
    /** Listed and open for enrollment, but new videos are taking a break. */
    PAUSED,
    /** Listed, but closed to new students. Those who have it keep learning. */
    ON_HOLD,
    /** Listed and open for enrollment; all content has been published. */
    COMPLETED,
    /** Hidden from the catalog; existing students keep access. */
    ARCHIVED;

    /** Whether visitors find it in the catalog. */
    public boolean listed() {
        return joinable() || this == ON_HOLD;
    }

    /** Whether somebody new can enroll in it or buy it. */
    public boolean joinable() {
        return this == ACTIVE || this == PAUSED || this == COMPLETED;
    }

    /** Whether it has a page that visitors can open. An archived course keeps its page for its students. */
    public boolean hasPage() {
        return this != DRAFT && this != COMING_SOON;
    }

    public boolean onPaths() {
        return listed() || this == COMING_SOON;
    }
}
