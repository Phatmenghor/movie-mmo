ALTER TABLE categories DROP COLUMN IF EXISTS slug;
ALTER TABLE movie_types DROP COLUMN IF EXISTS slug;
ALTER TABLE movie_groups DROP COLUMN IF EXISTS slug;
ALTER TABLE movies
    DROP COLUMN IF EXISTS needs_video_migration,
    DROP COLUMN IF EXISTS summary_en,
    DROP COLUMN IF EXISTS summary_km;

UPDATE public_cache_revision SET revision = gen_random_uuid();
