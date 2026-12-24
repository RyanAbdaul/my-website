-- The switch that closes the site for everyone except the admin, and what visitors read meanwhile.
CREATE TABLE site_status (
    id              INTEGER PRIMARY KEY CHECK (id = 1),
    closed          BOOLEAN     NOT NULL DEFAULT FALSE,
    message_en      VARCHAR(500),
    message_ar      VARCHAR(500),
    -- When visitors can come back; empty when that isn't known yet.
    opens_at        TIMESTAMPTZ,
    opens_by_itself BOOLEAN     NOT NULL DEFAULT FALSE,
    changed_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
INSERT INTO site_status (id) VALUES (1);

-- What visitors, students and clients do. What the admin changes is in admin_activity.
CREATE TABLE site_log (
    id          UUID PRIMARY KEY,
    happened_at TIMESTAMPTZ  NOT NULL,
    kind        VARCHAR(16)  NOT NULL CHECK (kind IN ('SIGN_IN', 'MONEY', 'LEARNING', 'CLIENTS', 'BROWSING', 'PROBLEM', 'OTHER')),
    action      VARCHAR(255) NOT NULL,
    item        VARCHAR(255),
    -- The account's email; empty for a visitor who isn't signed in.
    actor       VARCHAR(255),
    -- Random, and only until the browser tab closes: ties together what one visitor did.
    visitor     VARCHAR(36),
    address     VARCHAR(45),
    device      VARCHAR(60),
    path        VARCHAR(255),
    -- The server's answer; empty for what the browser reported.
    status      INTEGER
);
CREATE INDEX idx_site_log_time ON site_log (happened_at DESC);
CREATE INDEX idx_site_log_action ON site_log (action, happened_at DESC);
