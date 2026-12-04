-- V48: the "Feeds" tab — the owner's YouTube Shorts, their tags and student comments.
-- Tags are kept in their own table (not the article `tags` table) so the feed module stays independent.
CREATE TABLE shorts (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    youtube_id    VARCHAR(32)  NOT NULL UNIQUE,
    title         VARCHAR(255) NOT NULL,
    course_id     UUID REFERENCES courses (id) ON DELETE SET NULL,
    published_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_shorts_published ON shorts (published_at DESC, id DESC);

CREATE TABLE short_tags (
    short_id  UUID        NOT NULL REFERENCES shorts (id) ON DELETE CASCADE,
    tag       VARCHAR(64) NOT NULL,
    PRIMARY KEY (short_id, tag)
);

CREATE INDEX idx_short_tags_tag ON short_tags (tag);

CREATE TABLE short_comments (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    short_id    UUID        NOT NULL REFERENCES shorts (id) ON DELETE CASCADE,
    student_id  UUID        NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    body        TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_short_comments_short ON short_comments (short_id, created_at DESC);
