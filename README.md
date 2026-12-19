# ShadowMovies

Movie catalog, browser playback, administration, and a standalone disk-backed media service. The stack follows the reference project’s Spring Boot, Flyway, PostgreSQL 16, Next.js standalone Docker build, theme tokens, typography, and header, sidebar, and inline ad placements. Movie-specific pages use the same visual tokens and a responsive catalog layout.

## Run the stack

Docker Desktop and Compose are needed. The workspace already has an `.env` with generated local credentials. For a new installation, copy `.env.example` to `.env` and populate it with a database password, a JWT secret of at least 32 bytes, a media key of at least 32 bytes, and an admin password of 12–72 UTF-8 bytes. The seed uses the configured account only when its email does not already exist.

```sh
docker compose up -d --build --wait
docker compose ps
```

| Service | Default address |
| --- | --- |
| Public site | http://localhost:3300 |
| Admin login | http://localhost:3300/admin/login |
| Backend API | http://localhost:8381/api |
| Backend health | http://localhost:8381/actuator/health |
| Media health | http://localhost:8390/health |
| Images | http://localhost:3300/media/images/{category}/{uuid} |
| PostgreSQL | `postgres:5432/movie` on the Compose network |

PostgreSQL data is in the `movie-pg` volume. Media is persisted under `media-storage/storage/photos` and `media-storage/storage/videos`. The frontend forwards API requests, uploads and media streams on its own origin. Configure `PUBLIC_SITE_URL` for direct cross-origin calls. For an internet deployment, terminate HTTPS at the ingress, restrict direct backend and storage access at the network boundary and back up the database and media directory together.

## Architecture (current)

Four Compose services, unchanged ports: `frontend` (Next.js, 3300), `backend` (Spring Boot, 8381), `media-storage` (Node.js, 8390) and `postgres` (internal). Movie video is hosted **only** on three external providers: **Dailymotion, Rumble and PeerTube**. ShadowMovies stores the provider's video ID and a backend-built embed URL, never video bytes. YouTube, local MP4/WebM, direct HLS and local video upload were removed from the active application.

```
Browser -> frontend -> backend -> PostgreSQL        (catalog, providers, sources, ads, users)
Browser -> frontend -> media-storage -> images/*.b64 (decoded to binary image responses)
Browser -> official provider player (iframe)         (video traffic never passes through ShadowMovies)
```

### Image storage (Base64)

Uploaded images are validated by file signature, size and decoded pixel count, auto-oriented, stripped of EXIF/GPS metadata, optionally optimized to WebP (alpha preserved, never enlarged), then stored **as Base64 text** in `media-storage/storage/images/{category}/{uuid}.b64` via a temp file and atomic rename. Metadata (type, size, dimensions, sha256) is in `media-storage/storage/metadata/{uuid}.json`. Categories: `posters`, `thumbnails`, `banners`, `advertisements`, `genres`, `general`. PostgreSQL holds only the URL, e.g. `/media/images/posters/{uuid}`; no Base64 is ever stored in the database or returned by a catalog API.

Public requests to `GET /media/images/{category}/{uuid}` are served as **normal binary images** (`image/webp`, `image/jpeg` or `image/png`) with the decoded `Content-Length`, an `ETag` (sha256) and immutable caching (a changed image always gets a new UUID). Browsers cannot render a Base64 file directly, and sending Base64 would add ~33% transfer size, so the service decodes on the fly. Base64 also costs about **33% more disk space** than the binary image.

Limits: 16 MB per image (`IMAGE_MAX_SIZE_MB`), 50 megapixels decoded, animated images rejected. Unreferenced images older than 24 hours are removed automatically; an image still referenced by any movie or ad is never deleted. Legacy `/media/photos/{uuid}.{png,jpg,webp}` URLs are still resolved from `images/general`.

Migrating older binary images (none existed in this installation):

```sh
docker compose exec media-storage node migrate.mjs --dry-run
docker compose exec media-storage node migrate.mjs
```

The migration is idempotent, verifies each checksum, copies originals to `storage/.legacy-backup/` (nothing is deleted) and prints a JSON report.

### Video providers and sources

Admin → **Providers** (admins can change settings; editors can view): enable/disable, priority, connection test, health, and the approved PeerTube instances (HTTPS public hostnames only; private, loopback and link-local addresses are refused, including after DNS resolution; redirects are never followed). Admin → Movies → **Sources**: paste a video URL, validate and preview it, then save. Accepted input:

| Provider | Accepted | Stored embed |
| --- | --- | --- |
| Dailymotion | video URL, `dai.ly` link, embed URL or ID | `https://www.dailymotion.com/embed/video/{id}` |
| Rumble | the **embed** URL from Share → Embed (page URLs are rejected) or embed ID | `https://rumble.com/embed/{id}/` |
| PeerTube | `/w/{id}` or `/videos/watch/{id}` URL on an approved instance | `{origin}/videos/embed/{id}` |

Embed HTML is never accepted or stored. A movie can have any mix of sources; duplicates are rejected; publishing a movie requires at least one enabled source. Manual upload is the workflow: upload the video on the provider's site, then paste the link. **Automatic API upload is not implemented**: it needs authorized provider accounts and verified upload APIs, which are not configured. Legacy YouTube/local video values were archived in `legacy_video_sources`, and affected movies show "needs new video source" until an admin adds one.

### Playback and failover

`/watch/[id]` mounts exactly one official provider iframe. Sources are ordered by source priority (default: Dailymotion, Rumble, PeerTube) with providers whose health check reports DOWN moved last. A source counts as ready only when the provider host answered a reachability probe, the iframe loaded and, for PeerTube, the official embed API reported `ready`. If it is not ready within `PLAYBACK_READINESS_TIMEOUT_MS`, or the player reports an error, it is retried (`PLAYBACK_MAX_RETRIES`, exponential backoff) and then the next source is used; failed sources are remembered for the session; if none remain the page shows an unavailable state with **Try again**. Users can also switch servers manually. Failover is purely technical: it does not bypass geo, copyright or access restrictions. Position is restored after a switch only when both sources have known durations within 2 seconds and the player supports seeking (PeerTube embed API; Dailymotion's iframe messages are best-effort and not verified against current official documentation). Rumble exposes no verified player API, so its readiness and errors cannot be observed beyond load.

The backend checks each enabled provider on a schedule (`PROVIDER_HEALTH_INTERVAL_MS`); three consecutive failures mark a provider DOWN until a probe succeeds. Playback events are stored for 30 days. Public endpoints: `GET /api/movies/{id}/sources`, `POST /api/playback/events`.

### Provider accounts and free-plan limits

No provider accounts are configured by this project. Embedding public videos does not need API credentials. Creating accounts, email/phone verification, terms and uploads are done by you on the providers' own sites; check each provider's current free-plan upload, storage and embedding rules before relying on it. For PeerTube choose an instance that allows registration, uploads and embedding, then approve its origin under Admin → Providers.

## Administration

1. Sign in using `APP_ADMIN_EMAIL` and `APP_ADMIN_PASSWORD` from `.env`.
2. Create a movie as a draft with poster, banner and thumbnail, add its video sources, then publish.
3. Configure ads under Ads and enable the public ad switch. Each placement accepts one active creative. Banner and destination links use built-in impressions and click counts. External scripts run inside isolated frames. Visitors do not sign in.
4. Admins manage users and providers. Editors manage catalog, sources, images and ads.

## Backup, restore and rollback

```sh
mkdir -p backups && docker compose exec -T postgres pg_dump -U movie movie > backups/db-$(date +%Y%m%d-%H%M%S).sql
tar czf backups/media-$(date +%Y%m%d-%H%M%S).tgz media-storage/storage
```

Restore: stop the stack, extract the media archive over `media-storage/storage`, start `postgres`, and load the dump into an empty `movie` database (`psql -U movie movie < backups/db-….sql`). Never run `docker compose down -v`: it deletes the `movie-pg` volume. To roll back the video migration, restore the pre-migration dump and redeploy the previous code; `legacy_video_sources` also keeps the old per-movie video values.

## Verification

```sh
mvn -f backend/pom.xml verify
npm --prefix frontend ci
npm --prefix frontend run build
node --test tests/media.test.mjs
node tests/fixtures/generate.mjs   # regenerate original test images
docker compose up -d --build --wait
node tests/integration.mjs
```

Run live integration against a fresh local test stack. It checks container health and logs, PostgreSQL migrations and seeds, JWT and roles, actual media uploads and disk bytes, byte ranges, genre and movie CRUD, three public ad placements and counters, frontend HTTP routes, and file cleanup. It removes temporary catalog records and restores the ad switch. The fixture PNG and MP4 are copied from the reference project's test suite.

To add Chromium verification for local playback and seeking, player switching, login, admin uploads, and CRUD:

```sh
npm install --prefix tests --no-save --package-lock=false playwright
tests/node_modules/.bin/playwright install chromium
RUN_BROWSER=1 node tests/integration.mjs
```
