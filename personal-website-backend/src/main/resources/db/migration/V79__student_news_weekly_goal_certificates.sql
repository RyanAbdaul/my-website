-- What a student is told: a review came in, a payment was accepted. Shown on the site and sent by email.
CREATE TABLE student_news (
    id         UUID PRIMARY KEY,
    student_id UUID        NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    kind       VARCHAR(30) NOT NULL,
    subject    TEXT        NOT NULL,
    link       TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at    TIMESTAMPTZ,
    mailed_at  TIMESTAMPTZ,
    -- Not before this, so several reviews in a row become one email.
    mail_after TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_student_news_student ON student_news (student_id, created_at DESC);

-- When a video was finished, for the weekly campfire. Unknown for everything finished before today.
ALTER TABLE progress ADD COLUMN completed_at TIMESTAMPTZ;

CREATE TABLE learning_goals (
    student_id UUID PRIMARY KEY REFERENCES students (id) ON DELETE CASCADE,
    per_week   INTEGER NOT NULL CHECK (per_week BETWEEN 1 AND 50)
);

-- Made when a student asks for it. Whoever has the link can see it.
CREATE TABLE course_certificates (
    id         UUID PRIMARY KEY,
    student_id UUID        NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    course_id  UUID        NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    issued_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (student_id, course_id)
);
