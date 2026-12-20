-- Remove the view dependency on ads while retaining the remaining media references.
CREATE OR REPLACE VIEW media_record_references AS
SELECT substring(path FROM '([0-9a-f-]{36})(?:\.[a-z]+)?(?:\?.*)?$') AS id FROM (
    SELECT unnest(ARRAY[poster, backdrop, thumbnail]) AS path FROM movies
    UNION ALL SELECT image_url FROM categories WHERE NOT is_deleted
    UNION ALL SELECT unnest(ARRAY[profile->>'avatarUrl', profile->>'coverUrl']) FROM users WHERE NOT is_deleted
) refs WHERE path LIKE '/media/%';

DROP TABLE IF EXISTS ads CASCADE;
DROP TABLE IF EXISTS settings CASCADE;
