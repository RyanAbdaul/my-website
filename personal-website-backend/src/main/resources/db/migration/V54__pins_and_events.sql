-- Pinned to the top of its own page and, with on_home, of the home page. An announcement has no target.
CREATE TABLE pins (
    id         UUID PRIMARY KEY,
    kind       VARCHAR(32)  NOT NULL,
    target_id  UUID,
    title      VARCHAR(200),
    link       VARCHAR(500),
    on_home    BOOLEAN      NOT NULL,
    until      TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL,
    CHECK ((kind = 'ANNOUNCEMENT') = (target_id IS NULL)),
    CHECK (kind <> 'ANNOUNCEMENT' OR title IS NOT NULL)
);
CREATE UNIQUE INDEX uq_pins_target ON pins (kind, target_id) WHERE target_id IS NOT NULL;

CREATE TABLE events (
    id               UUID PRIMARY KEY,
    title            VARCHAR(200) NOT NULL,
    description      TEXT,
    starts_at        TIMESTAMPTZ  NOT NULL,
    duration_minutes INTEGER      NOT NULL,
    join_url         VARCHAR(500),
    recording_url    VARCHAR(500),
    capacity         INTEGER,
    draft            BOOLEAN      NOT NULL,
    cancelled        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ  NOT NULL,
    deleted_at       TIMESTAMPTZ
);
CREATE INDEX idx_events_starts_at ON events (starts_at);

CREATE TABLE event_signups (
    event_id    UUID        NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    student_id  UUID        NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    reminded_at TIMESTAMPTZ,
    PRIMARY KEY (event_id, student_id)
);
