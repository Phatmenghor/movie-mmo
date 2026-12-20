CREATE OR REPLACE VIEW media_record_references AS
SELECT substring(path FROM '([0-9a-f-]{36})(?:\.[a-z]+)?(?:\?.*)?$') AS id FROM (
    SELECT image_url AS path FROM categories WHERE NOT is_deleted
    UNION ALL SELECT unnest(ARRAY[profile->>'avatarUrl', profile->>'coverUrl']) FROM users WHERE NOT is_deleted
) refs WHERE path LIKE '/media/%';

DROP INDEX IF EXISTS published_movies_latest;
DROP INDEX IF EXISTS published_movies_genre;

ALTER TABLE movies
    DROP COLUMN IF EXISTS synopsis,
    DROP COLUMN IF EXISTS release_year,
    DROP COLUMN IF EXISTS featured,
    DROP COLUMN IF EXISTS trending,
    DROP COLUMN IF EXISTS published,
    DROP COLUMN IF EXISTS poster,
    DROP COLUMN IF EXISTS backdrop,
    DROP COLUMN IF EXISTS thumbnail,
    DROP COLUMN IF EXISTS title_km,
    DROP COLUMN IF EXISTS synopsis_km;

UPDATE public_cache_revision SET revision = gen_random_uuid();
