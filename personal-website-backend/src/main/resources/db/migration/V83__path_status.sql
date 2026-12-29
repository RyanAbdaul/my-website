-- A path gets a status, like a course, instead of only "draft or not". The words are in PathStatus.java.
ALTER TABLE paths ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'DRAFT';
UPDATE paths SET status = 'ACTIVE' WHERE NOT draft;
ALTER TABLE paths DROP COLUMN draft;
