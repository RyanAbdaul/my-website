package com.ryan.personal_website_backend.course;

/** How a student obtained access to a course. */
public enum AccessSource {
    /** Enrolled themselves in a free course. */
    FREE,
    /** A manual payment was approved. */
    PAYMENT,
    /** The administrator granted access directly. */
    ADMIN_GRANT,
    /** Redeemed a free-access code. */
    ACCESS_CODE,
    /** Came with a path or a package the student bought. */
    PATH
}
