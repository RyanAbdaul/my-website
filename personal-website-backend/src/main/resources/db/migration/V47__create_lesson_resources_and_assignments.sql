-- V47: per-lesson resources (links / files) and assignments with student submissions reviewed by the admin.
CREATE TABLE lesson_resources (
    id           UUID PRIMARY KEY,
    lesson_id    UUID         NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    title        VARCHAR(255) NOT NULL,
    url          VARCHAR(1000),
    file_key     VARCHAR(255),
    file_name    VARCHAR(255),
    file_size    BIGINT,
    order_index  INTEGER      NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (url IS NOT NULL OR file_key IS NOT NULL)
);
CREATE INDEX idx_lesson_resources_lesson ON lesson_resources (lesson_id);

CREATE TABLE assignments (
    id                   UUID PRIMARY KEY,
    lesson_id            UUID         NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    title                VARCHAR(255) NOT NULL,
    instructions         TEXT         NOT NULL,
    language             VARCHAR(32)  NOT NULL,
    starter_code         TEXT,
    solution             TEXT,
    solution_explanation TEXT,
    order_index          INTEGER      NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_assignments_lesson ON assignments (lesson_id);

CREATE TABLE assignment_submissions (
    id                 UUID PRIMARY KEY,
    assignment_id      UUID        NOT NULL REFERENCES assignments (id) ON DELETE CASCADE,
    student_id         UUID        NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    code               TEXT        NOT NULL,
    student_note       TEXT,
    status             VARCHAR(32) NOT NULL,
    feedback           TEXT,
    corrected_solution TEXT,
    submitted_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    reviewed_at        TIMESTAMPTZ
);
CREATE INDEX idx_submissions_status ON assignment_submissions (status, submitted_at);
CREATE INDEX idx_submissions_student ON assignment_submissions (student_id, assignment_id);
