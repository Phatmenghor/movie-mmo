CREATE TABLE users (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 email varchar(254) NOT NULL UNIQUE,
 password_hash varchar(100) NOT NULL,
 role varchar(12) NOT NULL CHECK(role IN ('ADMIN','EDITOR')),
 enabled boolean NOT NULL DEFAULT true
);
CREATE TABLE genres (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 name varchar(80) NOT NULL
);
CREATE UNIQUE INDEX genres_name_idx ON genres(lower(name));
CREATE TABLE movies (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 title varchar(200) NOT NULL,
 synopsis text NOT NULL,
 release_year integer NOT NULL CHECK(release_year BETWEEN 1888 AND 2200),
 rating numeric(3,1) NOT NULL CHECK(rating BETWEEN 0 AND 10),
 genre_id bigint REFERENCES genres ON DELETE SET NULL,
 featured boolean NOT NULL DEFAULT false,
 trending boolean NOT NULL DEFAULT false,
 published boolean NOT NULL DEFAULT false,
 poster text, backdrop text, local_video text, youtube text, trailer text,
 primary_source varchar(13) NOT NULL CHECK (
   (primary_source = 'LOCAL_STORAGE' AND local_video IS NOT NULL)
   OR (primary_source = 'YOUTUBE' AND youtube IS NOT NULL)
 )
);
CREATE TABLE ads (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 title varchar(150) NOT NULL,
 slot_id varchar(100) NOT NULL,
 placement varchar(10) NOT NULL CHECK(placement IN ('header','sidebar','inline')),
 banner text, script_url text, target_url text,
 enabled boolean NOT NULL DEFAULT false,
 impressions bigint NOT NULL DEFAULT 0, clicks bigint NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX ads_one_active_per_placement ON ads(placement) WHERE enabled;
CREATE TABLE settings (key text PRIMARY KEY, value text NOT NULL);
CREATE TABLE media_cleanup (path text PRIMARY KEY);
INSERT INTO settings VALUES ('ads.enabled','false');
INSERT INTO genres(name) VALUES ('Animation'), ('Adventure'), ('Documentary'), ('Drama'), ('Science fiction');
INSERT INTO movies(title,synopsis,release_year,rating,genre_id,featured,trending,published,youtube,primary_source)
SELECT 'Big Buck Bunny','A gentle rabbit turns the tables on three woodland troublemakers.',2008,7.8,id,true,true,true,'aqz-KE-bpKQ','YOUTUBE'
FROM genres WHERE name='Animation';
INSERT INTO ads(title,slot_id,placement) VALUES
 ('Header promotion','header-demo','header'), ('Sidebar promotion','sidebar-demo','sidebar'), ('Inline promotion','inline-demo','inline');
