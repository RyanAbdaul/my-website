-- V43: redeemable codes that grant free access to a course.
CREATE TABLE access_codes (
    id               UUID PRIMARY KEY,
    code             VARCHAR(40)  NOT NULL UNIQUE,
    course_id        UUID         NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    max_redemptions  INTEGER,
    redemptions      INTEGER      NOT NULL DEFAULT 0,
    expires_at       TIMESTAMPTZ,
    note             VARCHAR(255),
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_access_codes_course_id ON access_codes (course_id);
