ALTER TABLE media_assets ADD COLUMN IF NOT EXISTS file_key TEXT;
ALTER TABLE media_assets ADD COLUMN IF NOT EXISTS base64_data TEXT;

WITH preferred_variants AS (
    SELECT DISTINCT ON (asset_id) asset_id, file_key, body, width, height, bytes, etag
    FROM media_variants
    ORDER BY asset_id, CASE size WHEN 'LARGE' THEN 0 ELSE 1 END
)
UPDATE media_assets a
SET file_key = v.file_key,
    base64_data = replace(encode(v.body, 'base64'), E'\n', ''),
    width = v.width,
    height = v.height,
    decoded_bytes = v.bytes,
    etag = v.etag
FROM preferred_variants v
WHERE a.id = v.asset_id;

DROP VIEW IF EXISTS media_record_references;
DROP TABLE IF EXISTS media_variants;
DROP TABLE IF EXISTS media_cleanup;
DROP TABLE IF EXISTS media_file_cleanup;
