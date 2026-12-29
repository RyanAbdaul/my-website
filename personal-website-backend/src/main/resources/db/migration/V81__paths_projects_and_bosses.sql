-- A path is several courses in an order. A course can be in many paths, or in none.
CREATE TABLE paths (
    id          UUID PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL DEFAULT '',
    -- The colour of its card. Null: the site picks one.
    scene       VARCHAR(20),
    -- Only the admin sees it until it is published.
    draft       BOOLEAN      NOT NULL DEFAULT TRUE,
    order_index INTEGER      NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at  TIMESTAMPTZ
);

CREATE TABLE path_courses (
    path_id     UUID    NOT NULL REFERENCES paths (id) ON DELETE CASCADE,
    course_id   UUID    NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    order_index INTEGER NOT NULL,
    PRIMARY KEY (path_id, order_index),
    -- Checked at the end of the transaction: while two courses change places, one of them is there twice for a moment.
    CONSTRAINT uq_path_courses UNIQUE (path_id, course_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX idx_path_courses_course ON path_courses (course_id);

-- The boss at the end of the course, by its id in the site's catalogue (frontend/src/lib/bossCatalog.ts), and the colour
-- of the course on the map. The server doesn't know the bosses; null: the site picks one that stays the same.
ALTER TABLE courses
    ADD COLUMN boss      VARCHAR(60),
    ADD COLUMN map_scene VARCHAR(20);

-- The project at the end of a course. Getting it approved is what beats the boss.
CREATE TABLE course_projects (
    id           UUID PRIMARY KEY,
    course_id    UUID         NOT NULL UNIQUE REFERENCES courses (id) ON DELETE CASCADE,
    title        VARCHAR(255) NOT NULL,
    instructions TEXT         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE project_submissions (
    id           UUID PRIMARY KEY,
    project_id   UUID          NOT NULL REFERENCES course_projects (id) ON DELETE CASCADE,
    student_id   UUID          NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    repo_url     VARCHAR(1000) NOT NULL,
    live_url     VARCHAR(1000),
    student_note TEXT,
    status       VARCHAR(32)   NOT NULL,
    feedback     TEXT,
    -- Which boss fell, kept when it is approved: a collection doesn't change when the course gets another boss later.
    beaten_boss  VARCHAR(60),
    submitted_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    reviewed_at  TIMESTAMPTZ
);
CREATE INDEX idx_project_submissions_status ON project_submissions (status, submitted_at);
CREATE INDEX idx_project_submissions_student ON project_submissions (student_id, project_id);
-- Two clicks at the same moment must not become two answers that wait.
CREATE UNIQUE INDEX uq_project_submissions_waiting ON project_submissions (project_id, student_id) WHERE status = 'PENDING';
