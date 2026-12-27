-- How often each template was pasted, so the most used ones come first.
ALTER TABLE client_templates ADD COLUMN uses INTEGER NOT NULL DEFAULT 0;
