-- The About page offers a CV download and social links, and projects can link to a live site, their code, or both.
ALTER TABLE users ADD COLUMN cv_url TEXT;
ALTER TABLE users ADD COLUMN linkedin_url TEXT;
ALTER TABLE users ADD COLUMN github_url TEXT;

ALTER TABLE projects ALTER COLUMN project_url DROP NOT NULL;
ALTER TABLE projects ADD COLUMN repo_url VARCHAR(1000);
ALTER TABLE projects ADD COLUMN technologies TEXT[] NOT NULL DEFAULT '{}';

-- Until now a repository link had to go in the only link field.
UPDATE projects SET repo_url = project_url, project_url = NULL
WHERE project_url ~* '^https?://(www\.)?(github|gitlab)\.com/';
