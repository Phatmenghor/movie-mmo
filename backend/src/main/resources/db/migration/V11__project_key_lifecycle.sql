ALTER TABLE media_projects ADD COLUMN key_id uuid, ADD COLUMN deletion_requested_at timestamptz;
UPDATE media_projects SET key_id = gen_random_uuid() WHERE key_hash IS NOT NULL;
ALTER TABLE media_projects ADD CONSTRAINT media_projects_key_id_unique UNIQUE (key_id),
    ADD CONSTRAINT media_projects_key_pair CHECK ((key_id IS NULL) = (key_hash IS NULL));
