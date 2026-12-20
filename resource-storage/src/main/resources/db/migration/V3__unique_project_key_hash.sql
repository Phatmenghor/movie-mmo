CREATE UNIQUE INDEX media_projects_key_hash_unique ON media_projects (key_hash) WHERE key_hash IS NOT NULL;
