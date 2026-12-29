package com.ryan.personal_website_backend.course.internal;

/**
 * The words of {@link CourseStatus}, as far as they fit a path. Nobody enrolls in a path that costs nothing, so there PAUSED,
 * ON_HOLD and COMPLETED only tell visitors how it is going; whether a course can be joined is up to the course. A path with
 * a price is not sold while it is ON_HOLD.
 */
public enum PathStatus {
    /** Only the admin sees it. */
    DRAFT,
    /** Announced: visitors see its card with a lock, and its map doesn't open yet. */
    COMING_SOON,
    ACTIVE,
    /** New courses are taking a break. */
    PAUSED,
    ON_HOLD,
    /** Every course is there. */
    COMPLETED;

    public boolean listed() {
        return this != DRAFT;
    }

    /** Whether it can be bought, if it has a price. */
    public boolean joinable() {
        return this == ACTIVE || this == PAUSED || this == COMPLETED;
    }

    public boolean mapOpen() {
        return listed() && this != COMING_SOON;
    }
}
