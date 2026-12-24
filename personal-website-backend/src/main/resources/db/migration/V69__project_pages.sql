-- Every project has its own page. All of this is optional: a part that is empty doesn't show.
ALTER TABLE projects
    ADD COLUMN role        VARCHAR(200),
    ADD COLUMN started_on  DATE,
    -- Empty while it is still being worked on.
    ADD COLUMN finished_on DATE,
    ADD COLUMN purpose     TEXT,
    -- One on each line; "Name: explanation" shows the name as a title.
    ADD COLUMN highlights  TEXT[] NOT NULL DEFAULT '{}',
    ADD COLUMN features    TEXT[] NOT NULL DEFAULT '{}',
    ADD COLUMN how_built   TEXT,
    ADD COLUMN challenge   TEXT,
    ADD COLUMN learned     TEXT,
    ADD COLUMN screenshots TEXT[] NOT NULL DEFAULT '{}',
    ADD COLUMN video_url   VARCHAR(1000);
