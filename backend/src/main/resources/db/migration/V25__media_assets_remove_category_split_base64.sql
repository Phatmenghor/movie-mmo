CREATE TABLE IF NOT EXISTS media_asset_data (
    asset_id uuid PRIMARY KEY REFERENCES media_assets(id) ON DELETE CASCADE,
    base64_data text NOT NULL
);

INSERT INTO media_asset_data (asset_id, base64_data)
SELECT id, base64_data
FROM media_assets
WHERE base64_data IS NOT NULL
ON CONFLICT DO NOTHING;

-- Keep existing file keys so stored files remain readable in place.
CREATE TEMP TABLE media_path_updates ON COMMIT DROP AS
SELECT path AS old_path,
       CASE WHEN path LIKE '/media/files/%' THEN
           regexp_replace(path, '^/media/files/([^/]+/[0-9]{4}-[0-9]{2})/[^/]+/([^/]+)$', '/media/\1/\2')
       ELSE
           '/media/' || project || '/' || to_char(created_at AT TIME ZONE 'UTC', 'YYYY-MM') || '/' || id
       END AS new_path
FROM media_assets
WHERE path ~ '^/media/files/[^/]+/[0-9]{4}-[0-9]{2}/[^/]+/[^/]+$'
   OR path LIKE '/media/images/%'
   OR path LIKE '/media/photos/%';

UPDATE categories AS category
SET image_url = paths.new_path
FROM media_path_updates AS paths
WHERE category.image_url = paths.old_path;

UPDATE users AS account
SET profile = jsonb_set(account.profile, '{avatarUrl}', to_jsonb(paths.new_path))
FROM media_path_updates AS paths
WHERE account.profile->>'avatarUrl' = paths.old_path;

UPDATE users AS account
SET profile = jsonb_set(account.profile, '{coverUrl}', to_jsonb(paths.new_path))
FROM media_path_updates AS paths
WHERE account.profile->>'coverUrl' = paths.old_path;

UPDATE media_assets AS asset
SET path = paths.new_path
FROM media_path_updates AS paths
WHERE asset.path = paths.old_path;

DROP INDEX IF EXISTS media_assets_project_category_idx;

ALTER TABLE media_assets
    DROP COLUMN IF EXISTS category,
    DROP COLUMN IF EXISTS base64_data;
