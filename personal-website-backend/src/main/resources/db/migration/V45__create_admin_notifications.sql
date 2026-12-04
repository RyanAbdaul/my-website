-- V45: in-app notifications for the administrator (e.g. "new payment to review").
CREATE TABLE admin_notifications (
    id          UUID PRIMARY KEY,
    type        VARCHAR(64)  NOT NULL,
    title       VARCHAR(255) NOT NULL,
    body        TEXT,
    link        VARCHAR(255),
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_admin_notifications_unread ON admin_notifications (created_at DESC) WHERE read_at IS NULL;
