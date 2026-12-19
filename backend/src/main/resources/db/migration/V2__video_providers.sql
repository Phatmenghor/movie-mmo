-- Archive legacy video fields (YouTube / local storage) before they leave the active schema.
CREATE TABLE legacy_video_sources (
 movie_id bigint PRIMARY KEY,
 local_video text, youtube text, trailer text, primary_source varchar(13),
 archived_at timestamptz NOT NULL DEFAULT now()
);
INSERT INTO legacy_video_sources(movie_id, local_video, youtube, trailer, primary_source)
SELECT id, local_video, youtube, trailer, primary_source FROM movies
WHERE local_video IS NOT NULL OR youtube IS NOT NULL OR trailer IS NOT NULL;

ALTER TABLE movies ADD COLUMN thumbnail text;
ALTER TABLE movies ADD COLUMN needs_video_migration boolean NOT NULL DEFAULT false;
UPDATE movies SET needs_video_migration = true WHERE id IN (SELECT movie_id FROM legacy_video_sources);
ALTER TABLE movies DROP COLUMN local_video, DROP COLUMN youtube, DROP COLUMN trailer, DROP COLUMN primary_source;

CREATE TABLE video_providers (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 provider_code varchar(12) NOT NULL UNIQUE CHECK (provider_code IN ('DAILYMOTION','RUMBLE','PEERTUBE')),
 display_name varchar(50) NOT NULL,
 enabled boolean NOT NULL DEFAULT true,
 priority integer NOT NULL CHECK (priority BETWEEN 1 AND 1000),
 configuration jsonb NOT NULL DEFAULT '{}'::jsonb,
 manual_upload_enabled boolean NOT NULL DEFAULT true,
 auto_upload_available boolean NOT NULL DEFAULT false,
 connection_status varchar(12) NOT NULL DEFAULT 'UNTESTED' CHECK (connection_status IN ('UNTESTED','OK','FAILED')),
 last_verified_at timestamptz,
 created_at timestamptz NOT NULL DEFAULT now(),
 updated_at timestamptz NOT NULL DEFAULT now()
);
INSERT INTO video_providers(provider_code, display_name, priority, configuration) VALUES
 ('DAILYMOTION','Dailymotion',1,'{}'), ('RUMBLE','Rumble',2,'{}'), ('PEERTUBE','PeerTube',3,'{"allowed_origins":[]}');

CREATE TABLE movie_video_sources (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 movie_id bigint NOT NULL REFERENCES movies ON DELETE CASCADE,
 provider_id bigint NOT NULL REFERENCES video_providers,
 external_video_id varchar(100) NOT NULL,
 source_url text NOT NULL,
 embed_url text NOT NULL,
 display_name varchar(80) NOT NULL,
 priority integer NOT NULL CHECK (priority BETWEEN 1 AND 1000),
 enabled boolean NOT NULL DEFAULT true,
 status varchar(12) NOT NULL DEFAULT 'UNVERIFIED' CHECK (status IN ('UNVERIFIED','ACTIVE','BROKEN')),
 duration_seconds integer CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
 last_checked_at timestamptz,
 last_success_at timestamptz,
 created_at timestamptz NOT NULL DEFAULT now(),
 updated_at timestamptz NOT NULL DEFAULT now(),
 UNIQUE (movie_id, embed_url)
);
CREATE INDEX movie_video_sources_movie_idx ON movie_video_sources(movie_id, priority);
CREATE INDEX movie_video_sources_provider_idx ON movie_video_sources(provider_id);

CREATE TABLE video_provider_health (
 provider_id bigint PRIMARY KEY REFERENCES video_providers ON DELETE CASCADE,
 health_status varchar(10) NOT NULL DEFAULT 'UNKNOWN' CHECK (health_status IN ('UNKNOWN','UP','DEGRADED','DOWN')),
 failure_count integer NOT NULL DEFAULT 0,
 last_error_code varchar(40),
 last_checked_at timestamptz,
 updated_at timestamptz NOT NULL DEFAULT now()
);
INSERT INTO video_provider_health(provider_id) SELECT id FROM video_providers;

CREATE TABLE video_playback_events (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 movie_id bigint NOT NULL REFERENCES movies ON DELETE CASCADE,
 source_id bigint REFERENCES movie_video_sources ON DELETE SET NULL,
 event_type varchar(12) NOT NULL CHECK (event_type IN ('ready','playing','error','failover','unavailable')),
 error_code varchar(40),
 created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX video_playback_events_movie_idx ON video_playback_events(movie_id, created_at DESC);
