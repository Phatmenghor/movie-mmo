ALTER TABLE media_asset_data
    ADD COLUMN created_at timestamptz,
    ADD COLUMN is_deleted boolean NOT NULL DEFAULT false,
    ALTER COLUMN base64_data DROP NOT NULL,
    ADD COLUMN small_file_key text,
    ADD COLUMN small_base64_data text,
    ADD COLUMN original_file_key text,
    ADD COLUMN original_base64_data text,
    ADD COLUMN original_content_type text;

UPDATE media_asset_data AS payload
SET created_at = asset.created_at,
    is_deleted = asset.is_deleted
FROM media_assets AS asset
WHERE asset.id = payload.asset_id;

ALTER TABLE media_asset_data ALTER COLUMN created_at SET NOT NULL;
