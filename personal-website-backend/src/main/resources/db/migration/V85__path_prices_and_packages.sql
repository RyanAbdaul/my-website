-- Paths can cost money, and a package is a path without a map: a few courses together for less than one by one.
-- Everything that exists stays as it is: a PATH that costs nothing.
ALTER TABLE paths
    ADD COLUMN kind  VARCHAR(20)    NOT NULL DEFAULT 'PATH',
    ADD COLUMN price NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (price >= 0);

-- The courses of a paid path are paid. This is the exception: a course without a price that stays free there too.
ALTER TABLE courses ADD COLUMN always_free BOOLEAN NOT NULL DEFAULT FALSE;

-- Who has which path or package. What they can watch is still in enrollments; this row is why courses that join the
-- path later, or open later, open for them too.
CREATE TABLE path_owners (
    path_id    UUID        NOT NULL REFERENCES paths (id) ON DELETE CASCADE,
    student_id UUID        NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    since      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (path_id, student_id)
);
CREATE INDEX idx_path_owners_student ON path_owners (student_id);

-- A payment is for a course, a path or a service.
ALTER TABLE payment_requests ADD COLUMN path_id UUID REFERENCES paths (id) ON DELETE SET NULL;
CREATE UNIQUE INDEX uq_payment_requests_path_pending ON payment_requests (student_id, path_id) WHERE status = 'PENDING';
