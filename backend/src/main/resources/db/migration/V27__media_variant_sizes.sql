ALTER TABLE media_assets
    ADD COLUMN small_bytes bigint CHECK (small_bytes >= 0),
    ADD COLUMN medium_bytes bigint CHECK (medium_bytes >= 0),
    ADD COLUMN original_bytes bigint CHECK (original_bytes >= 0);

-- Existing main payloads remain at their current resolution and URL.
UPDATE media_assets SET medium_bytes = decoded_bytes;

-- The legacy file-backed variants have no byte count in PostgreSQL.
UPDATE media_assets AS asset
SET small_bytes = CASE WHEN payload.small_base64_data IS NOT NULL THEN
        octet_length(payload.small_base64_data)::bigint / 4 * 3
        - CASE WHEN right(payload.small_base64_data, 2) = '==' THEN 2
               WHEN right(payload.small_base64_data, 1) = '=' THEN 1 ELSE 0 END
    END,
    original_bytes = CASE WHEN payload.original_base64_data IS NOT NULL THEN
        octet_length(payload.original_base64_data)::bigint / 4 * 3
        - CASE WHEN right(payload.original_base64_data, 2) = '==' THEN 2
               WHEN right(payload.original_base64_data, 1) = '=' THEN 1 ELSE 0 END
    END
FROM media_asset_data AS payload
WHERE asset.id = payload.asset_id
  AND (payload.small_base64_data IS NOT NULL OR payload.original_base64_data IS NOT NULL);
