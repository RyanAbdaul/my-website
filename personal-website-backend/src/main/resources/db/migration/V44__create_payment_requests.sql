-- V44: manual payments (InstaPay / Vodafone Cash) that the admin reviews.
-- Student and course details are copied onto the row so the record (and refund details)
-- survive even if the student account or the course is later deleted.
CREATE TABLE payment_requests (
    id                UUID PRIMARY KEY,
    student_id        UUID REFERENCES students (id) ON DELETE SET NULL,
    student_name      VARCHAR(255)  NOT NULL,
    student_email     VARCHAR(255)  NOT NULL,
    course_id         UUID REFERENCES courses (id) ON DELETE SET NULL,
    course_title      VARCHAR(255)  NOT NULL,
    amount            NUMERIC(12, 2) NOT NULL,
    currency          VARCHAR(3)    NOT NULL DEFAULT 'EGP',
    method            VARCHAR(32)   NOT NULL,
    sender_account    VARCHAR(255)  NOT NULL,
    contact_phone     VARCHAR(32)   NOT NULL,
    student_note      TEXT,
    receipt_key       VARCHAR(255)  NOT NULL,
    status            VARCHAR(32)   NOT NULL,
    admin_note        TEXT,
    refund_reference  VARCHAR(255),
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    reviewed_at       TIMESTAMPTZ,
    refunded_at       TIMESTAMPTZ
);

CREATE INDEX idx_payment_requests_status ON payment_requests (status, created_at DESC);
CREATE INDEX idx_payment_requests_student ON payment_requests (student_id);
-- At most one open (pending) request per student and course.
CREATE UNIQUE INDEX uq_payment_requests_pending
    ON payment_requests (student_id, course_id) WHERE status = 'PENDING';
