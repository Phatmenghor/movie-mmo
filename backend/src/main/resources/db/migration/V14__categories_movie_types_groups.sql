-- Keep the BIGSERIAL keys for movie links and map BaseUUIDEntity to public_id.
CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    name_km VARCHAR(120),
    slug VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    image_url VARCHAR(255),
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by VARCHAR(120),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by VARCHAR(120),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    deleted_at TIMESTAMPTZ,
    deleted_by VARCHAR(120)
);

CREATE TABLE movie_types (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    name_km VARCHAR(120),
    slug VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by VARCHAR(120),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by VARCHAR(120),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    deleted_at TIMESTAMPTZ,
    deleted_by VARCHAR(120)
);

CREATE TABLE movie_groups (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    name_km VARCHAR(120),
    slug VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by VARCHAR(120),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by VARCHAR(120),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    deleted_at TIMESTAMPTZ,
    deleted_by VARCHAR(120)
);

ALTER TABLE movies
    ADD COLUMN category_id BIGINT REFERENCES categories(id),
    ADD COLUMN movie_type_id BIGINT REFERENCES movie_types(id),
    ADD COLUMN group_id BIGINT REFERENCES movie_groups(id);

DO $$
BEGIN
    IF to_regclass('genres') IS NOT NULL THEN
        WITH normalized AS (
            SELECT *, trim(both '-' FROM regexp_replace(lower(name), '[^a-z0-9]+', '-', 'g')) AS normalized_slug
            FROM genres
        ), ranked AS (
            SELECT *, row_number() OVER (PARTITION BY normalized_slug ORDER BY id) AS slug_rank
            FROM normalized
        )
        INSERT INTO categories (id, public_id, name, name_km, slug, image_url, created_at, updated_at)
        SELECT id, public_id, name, name_km,
               CASE
                   WHEN normalized_slug = '' THEN 'genre--' || id
                   WHEN slug_rank = 1 THEN normalized_slug
                   ELSE normalized_slug || '--' || id
               END,
               image, created_at, updated_at
        FROM ranked;

        PERFORM setval(pg_get_serial_sequence('categories', 'id'),
                       COALESCE((SELECT max(id) FROM categories), 1),
                       EXISTS (SELECT 1 FROM categories));

        UPDATE movies SET category_id = genre_id WHERE genre_id IS NOT NULL;
    END IF;
END;
$$;

CREATE OR REPLACE VIEW media_record_references AS
SELECT substring(path FROM '([0-9a-f-]{36})(?:\.[a-z]+)?(?:\?.*)?$') AS id FROM (
    SELECT unnest(ARRAY[poster, backdrop, thumbnail]) AS path FROM movies
    UNION ALL SELECT banner FROM ads
    UNION ALL SELECT image_url FROM categories WHERE NOT is_deleted
    UNION ALL SELECT unnest(ARRAY[profile->>'avatarUrl', profile->>'coverUrl']) FROM users WHERE NOT is_deleted
) refs WHERE path LIKE '/media/%';

ALTER TABLE movies DROP COLUMN IF EXISTS genre_id;
DROP TABLE IF EXISTS genres;

INSERT INTO categories (name, slug, sort_order) VALUES
    ('Action', 'action', 10),
    ('Drama', 'drama', 20),
    ('Comedy', 'comedy', 30),
    ('Sci-Fi', 'sci-fi', 40),
    ('Horror', 'horror', 50),
    ('Animation', 'animation', 60)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO movie_types (name, slug, sort_order) VALUES
    ('AI China', 'ai-china', 10),
    ('Khmer Dub', 'khmer-dub', 20),
    ('Subtitled', 'subtitled', 30),
    ('Original', 'original', 40)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO movie_groups (name, slug, sort_order) VALUES
    ('Trending', 'trending', 10),
    ('Top Rated', 'top-rated', 20),
    ('New Releases', 'new-releases', 30),
    ('Featured', 'featured', 40)
ON CONFLICT (slug) DO NOTHING;

CREATE INDEX movies_category_idx ON movies(category_id, id DESC);
CREATE INDEX movies_movie_type_idx ON movies(movie_type_id, id DESC);
CREATE INDEX movies_group_idx ON movies(group_id, id DESC);

DO $$
DECLARE relation text;
BEGIN
    FOREACH relation IN ARRAY ARRAY['categories', 'movie_types', 'movie_groups']
    LOOP
        EXECUTE format('CREATE TRIGGER refresh_cache AFTER INSERT OR UPDATE OR DELETE ON %I
                        FOR EACH STATEMENT EXECUTE FUNCTION invalidate_public_cache()', relation);
    END LOOP;
END;
$$;

UPDATE public_cache_revision SET revision = gen_random_uuid();
