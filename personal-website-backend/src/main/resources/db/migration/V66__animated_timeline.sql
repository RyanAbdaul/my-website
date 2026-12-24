-- Whether the small character walks down the timeline on the About page. Switched in the admin panel.
ALTER TABLE users ADD COLUMN animated_timeline BOOLEAN NOT NULL DEFAULT TRUE;
