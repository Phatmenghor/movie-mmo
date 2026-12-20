ALTER TABLE media_projects ADD COLUMN IF NOT EXISTS status VARCHAR(32);

UPDATE media_projects
SET status = CASE WHEN project_key IS NULL OR is_deleted THEN 'INACTIVE' ELSE 'ACTIVE' END
WHERE status IS NULL;

ALTER TABLE media_projects ALTER COLUMN status SET DEFAULT 'ACTIVE';
ALTER TABLE media_projects ALTER COLUMN status SET NOT NULL;
