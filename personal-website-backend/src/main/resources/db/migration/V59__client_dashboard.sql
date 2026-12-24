-- Things added to a project after the first request: what the client asks for, and what the admin offers.
CREATE TABLE service_changes (
    id          UUID PRIMARY KEY,
    request_id  UUID        NOT NULL REFERENCES service_requests (id) ON DELETE CASCADE,
    from_client BOOLEAN     NOT NULL,
    status      VARCHAR(16) NOT NULL,
    title       VARCHAR(200),
    note        TEXT,
    plan        VARCHAR(32),
    created_at  TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_service_changes_request ON service_changes (request_id, created_at);
CREATE INDEX idx_service_changes_open ON service_changes (request_id) WHERE status = 'REQUESTED';

CREATE TABLE service_change_lines (
    change_id UUID           NOT NULL REFERENCES service_changes (id) ON DELETE CASCADE,
    position  INTEGER        NOT NULL,
    code      VARCHAR(32)    NOT NULL,
    period    VARCHAR(8)     NOT NULL,
    egp       NUMERIC(12, 2) NOT NULL,
    title     VARCHAR(200),
    PRIMARY KEY (change_id, position)
);

-- An offer has its own words instead of a known code.
ALTER TABLE service_request_lines ADD COLUMN title VARCHAR(200);
