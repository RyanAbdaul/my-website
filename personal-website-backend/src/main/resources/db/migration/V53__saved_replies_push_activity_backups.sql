-- Feedback the admin reuses when reviewing code.
CREATE TABLE saved_replies (
    id         UUID PRIMARY KEY,
    title      VARCHAR(80) NOT NULL UNIQUE,
    body       TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

-- Phone alerts (Web Push). The key pair identifies this site to the push services; made on first use.
CREATE TABLE push_keys (
    id          INTEGER PRIMARY KEY CHECK (id = 1),
    public_key  TEXT NOT NULL,
    private_key TEXT NOT NULL
);
CREATE TABLE push_subscriptions (
    id         UUID PRIMARY KEY,
    endpoint   TEXT         NOT NULL UNIQUE,
    p256dh     VARCHAR(255) NOT NULL,
    auth       VARCHAR(255) NOT NULL,
    device     VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
);

-- What was changed in the admin panel, and by whom.
CREATE TABLE admin_activity (
    id          UUID PRIMARY KEY,
    happened_at TIMESTAMPTZ  NOT NULL,
    actor       VARCHAR(255) NOT NULL,
    action      VARCHAR(255) NOT NULL,
    item        VARCHAR(255)
);
CREATE INDEX idx_admin_activity_time ON admin_activity (happened_at DESC);

-- Written by deploy/backup.sh after it restored the new backup to prove that it works.
CREATE TABLE backup_runs (
    id          BIGSERIAL PRIMARY KEY,
    finished_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ok          BOOLEAN     NOT NULL,
    detail      TEXT        NOT NULL
);
