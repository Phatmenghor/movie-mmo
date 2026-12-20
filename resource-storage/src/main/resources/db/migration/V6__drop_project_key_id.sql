ALTER TABLE media_projects DROP CONSTRAINT IF EXISTS media_projects_key_pair;
ALTER TABLE media_projects DROP CONSTRAINT IF EXISTS media_projects_key_id_unique;
ALTER TABLE media_projects DROP COLUMN IF EXISTS key_id;
