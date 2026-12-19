-- A committed write changes the namespace even if Redis is offline.
CREATE TABLE public_cache_revision (
    singleton boolean PRIMARY KEY DEFAULT true CHECK (singleton),
    revision uuid NOT NULL DEFAULT gen_random_uuid()
);
INSERT INTO public_cache_revision DEFAULT VALUES;
CREATE FUNCTION invalidate_public_cache() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    UPDATE public_cache_revision SET revision = gen_random_uuid();
    RETURN NULL;
END;
$$;
DO $$
DECLARE relation text;
BEGIN
    FOREACH relation IN ARRAY ARRAY['movies','genres','settings','video_providers','movie_video_sources','video_provider_health']
    LOOP
        EXECUTE format('CREATE TRIGGER refresh_cache AFTER INSERT OR UPDATE OR DELETE ON %I FOR EACH STATEMENT EXECUTE FUNCTION invalidate_public_cache()', relation);
    END LOOP;
END;
$$;
-- Impression and click counters are never part of the public response.
CREATE TRIGGER refresh_cache AFTER INSERT OR DELETE OR UPDATE OF title,slot_id,placement,banner,script_url,target_url,enabled
ON ads FOR EACH STATEMENT EXECUTE FUNCTION invalidate_public_cache();
CREATE INDEX published_movies_latest ON movies(id DESC) WHERE published;
CREATE INDEX published_movies_genre ON movies(genre_id,id DESC) WHERE published;
