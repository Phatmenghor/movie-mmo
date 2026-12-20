ALTER TABLE media_assets
    ADD COLUMN project varchar(32) NOT NULL DEFAULT 'movie',
    ADD COLUMN category varchar(32),
    ADD COLUMN filename varchar(200),
    ADD COLUMN width integer,
    ADD COLUMN height integer,
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN storage_month varchar(7);

UPDATE media_assets SET category = COALESCE(substring(path FROM '^/media/images/([^/]+)/'), 'general');

ALTER TABLE media_assets ALTER COLUMN category SET NOT NULL;
CREATE INDEX media_assets_project_created_idx ON media_assets(project, created_at DESC, id DESC);
CREATE INDEX media_assets_project_category_idx ON media_assets(project, category);

CREATE TABLE media_variants (
    asset_id uuid NOT NULL REFERENCES media_assets(id) ON DELETE CASCADE,
    size varchar(5) NOT NULL CHECK (size IN ('SMALL','LARGE')),
    width integer NOT NULL CHECK (width > 0),
    height integer NOT NULL CHECK (height > 0),
    bytes bigint NOT NULL CHECK (bytes > 0),
    etag varchar(80) NOT NULL,
    file_key text,
    body bytea,
    PRIMARY KEY (asset_id, size),
    CHECK ((file_key IS NULL) <> (body IS NULL))
);

CREATE TABLE media_file_cleanup (file_key text PRIMARY KEY);

CREATE VIEW media_record_references AS
SELECT substring(path FROM '([0-9a-f-]{36})(?:\.[a-z]+)?(?:\?.*)?$') AS id FROM (
    SELECT unnest(ARRAY[poster, backdrop, thumbnail]) AS path FROM movies
    UNION ALL SELECT banner FROM ads
    UNION ALL SELECT image FROM genres
    UNION ALL SELECT unnest(ARRAY[profile->>'avatarUrl', profile->>'coverUrl']) FROM users WHERE NOT is_deleted
) refs WHERE path LIKE '/media/%';

CREATE TABLE media_projects (
    code varchar(32) PRIMARY KEY CHECK (code ~ '^[a-z][a-z0-9-]{0,31}$'),
    created_at timestamptz NOT NULL DEFAULT now(),
    key_hash bytea,
    key_changed_at timestamptz,
    CHECK (key_hash IS NULL OR octet_length(key_hash) = 32)
);
INSERT INTO media_projects(code) SELECT DISTINCT project FROM media_assets ON CONFLICT DO NOTHING;
INSERT INTO media_projects(code) VALUES ('movie') ON CONFLICT DO NOTHING;
ALTER TABLE media_assets ADD CONSTRAINT media_assets_project_fk FOREIGN KEY (project) REFERENCES media_projects(code);
