-- Submitted code is run in the background and compared with the model solution. Only the admin sees the result.
CREATE TABLE assignment_checks (
    assignment_id UUID    NOT NULL REFERENCES assignments (id) ON DELETE CASCADE,
    order_index   INTEGER NOT NULL,
    before_code   TEXT,
    typed         TEXT,
    after_code    TEXT,
    PRIMARY KEY (assignment_id, order_index)
);

ALTER TABLE assignment_submissions
    ADD COLUMN check_result   VARCHAR(20) NOT NULL DEFAULT 'UNCHECKED',
    ADD COLUMN check_details  TEXT,
    ADD COLUMN check_asked_at TIMESTAMPTZ;

CREATE INDEX idx_submissions_check ON assignment_submissions (check_result, check_asked_at);
