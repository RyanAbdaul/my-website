-- A client's private link becomes a project page: progress, what was agreed, and messages both ways.
ALTER TABLE service_requests
    ADD COLUMN preview_url        VARCHAR(500),
    ADD COLUMN waiting_for        VARCHAR(500),
    ADD COLUMN included           TEXT,
    ADD COLUMN change_rounds      INTEGER CHECK (change_rounds BETWEEN 0 AND 99),
    ADD COLUMN change_rounds_used INTEGER NOT NULL DEFAULT 0 CHECK (change_rounds_used BETWEEN 0 AND 99),
    ADD COLUMN delivery_date      DATE,
    ADD COLUMN refund_rule        TEXT,
    ADD COLUMN agreed_at          TIMESTAMPTZ;

-- `answered` only matters for messages from the client: false until the admin replies or says no answer is needed.
CREATE TABLE service_messages (
    id          UUID PRIMARY KEY,
    request_id  UUID        NOT NULL REFERENCES service_requests (id) ON DELETE CASCADE,
    from_client BOOLEAN     NOT NULL,
    problem     BOOLEAN     NOT NULL DEFAULT FALSE,
    body        TEXT        NOT NULL,
    answered    BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_service_messages_request ON service_messages (request_id, created_at);
CREATE INDEX idx_service_messages_unanswered ON service_messages (request_id) WHERE from_client AND NOT answered;

CREATE TABLE service_message_files (
    message_id UUID         NOT NULL REFERENCES service_messages (id) ON DELETE CASCADE,
    position   INTEGER      NOT NULL,
    file_key   VARCHAR(255) NOT NULL,
    file_name  VARCHAR(255) NOT NULL,
    file_size  BIGINT       NOT NULL,
    PRIMARY KEY (message_id, position)
);
