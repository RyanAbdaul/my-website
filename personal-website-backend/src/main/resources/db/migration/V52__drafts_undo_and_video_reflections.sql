-- Undo: deleted items wait here for 30 days. Drafts: only the admin sees them until they are published.
ALTER TABLE courses  ADD COLUMN deleted_at TIMESTAMPTZ;
ALTER TABLE sections ADD COLUMN deleted_at TIMESTAMPTZ;
ALTER TABLE units    ADD COLUMN deleted_at TIMESTAMPTZ;
ALTER TABLE lessons  ADD COLUMN deleted_at TIMESTAMPTZ, ADD COLUMN draft BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE shorts   ADD COLUMN deleted_at TIMESTAMPTZ, ADD COLUMN draft BOOLEAN NOT NULL DEFAULT FALSE;

-- An article with a video is a "video reflection". published_at stays empty until the first publish.
ALTER TABLE articles
    ADD COLUMN deleted_at   TIMESTAMPTZ,
    ADD COLUMN draft        BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN youtube_id   VARCHAR(32),
    ADD COLUMN course_id    UUID REFERENCES courses (id) ON DELETE SET NULL,
    ADD COLUMN published_at TIMESTAMP;
UPDATE articles SET published_at = created_time;

-- The same short can be added again while the old one is in the trash.
ALTER TABLE shorts DROP CONSTRAINT IF EXISTS shorts_youtube_id_key;
CREATE UNIQUE INDEX uq_shorts_youtube_id ON shorts (youtube_id) WHERE deleted_at IS NULL;

-- Emptying the trash deletes articles directly in the database.
ALTER TABLE article_tag DROP CONSTRAINT IF EXISTS article_tag_article_id_fkey;
ALTER TABLE article_tag ADD CONSTRAINT fk_article_tag_article FOREIGN KEY (article_id) REFERENCES articles (id) ON DELETE CASCADE;
