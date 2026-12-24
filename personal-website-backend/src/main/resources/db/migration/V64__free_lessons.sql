-- What people can watch before they pay: the first videos of every course, and whole units.
ALTER TABLE courses ADD COLUMN free_lessons INTEGER NOT NULL DEFAULT 3 CHECK (free_lessons >= 0);
ALTER TABLE units ADD COLUMN free_preview BOOLEAN NOT NULL DEFAULT FALSE;
