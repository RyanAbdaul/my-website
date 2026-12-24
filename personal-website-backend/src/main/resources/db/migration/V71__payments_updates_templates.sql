-- Vodafone Cash moves into the admin panel, next to InstaPay, and each can be switched off without losing its details.
ALTER TABLE payment_settings
    ADD COLUMN instapay_name   VARCHAR(120),
    ADD COLUMN instapay_on     BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN vodafone_number VARCHAR(20),
    ADD COLUMN vodafone_name   VARCHAR(120),
    ADD COLUMN vodafone_on     BOOLEAN NOT NULL DEFAULT TRUE,
    -- False for InstaPay details saved before this: the names and Vodafone Cash then still come from the server's settings.
    ADD COLUMN complete        BOOLEAN NOT NULL DEFAULT FALSE;

-- A pause on top of the step a project is at, and roughly how many parts the work has.
ALTER TABLE service_requests
    ADD COLUMN on_hold         BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN hold_reason     VARCHAR(500),
    ADD COLUMN planned_updates INTEGER NOT NULL DEFAULT 10 CHECK (planned_updates BETWEEN 2 AND 40);

-- "The database is made and hosted": what the client sees as done so far.
CREATE TABLE service_updates (
    id         UUID PRIMARY KEY,
    request_id UUID         NOT NULL REFERENCES service_requests (id) ON DELETE CASCADE,
    body       VARCHAR(300) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_service_updates_request ON service_updates (request_id, created_at DESC);

-- Texts the admin reuses in the boxes of a project. `box` is where it was written; it can be used in all of them.
CREATE TABLE client_templates (
    id         UUID PRIMARY KEY,
    box        VARCHAR(32) NOT NULL,
    name       VARCHAR(80) NOT NULL,
    body       TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
