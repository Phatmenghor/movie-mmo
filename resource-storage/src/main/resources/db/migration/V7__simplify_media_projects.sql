ALTER TABLE media_projects
    ADD COLUMN IF NOT EXISTS name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS project_key VARCHAR(255);

UPDATE media_projects SET name = code WHERE name IS NULL;
ALTER TABLE media_projects ALTER COLUMN name SET NOT NULL;

UPDATE media_projects
SET is_deleted = TRUE, deleted_at = COALESCE(deleted_at, deletion_requested_at)
WHERE deletion_requested_at IS NOT NULL;

DROP INDEX IF EXISTS media_projects_key_hash_unique;

ALTER TABLE media_projects
    DROP COLUMN IF EXISTS key_hash,
    DROP COLUMN IF EXISTS key_changed_at,
    DROP COLUMN IF EXISTS deletion_requested_at;

CREATE UNIQUE INDEX IF NOT EXISTS media_projects_project_key_unique
    ON media_projects (project_key) WHERE project_key IS NOT NULL;
