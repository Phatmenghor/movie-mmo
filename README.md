# ShadowMovies

Movie catalog, browser playback, administration, and a standalone disk-backed media service. The stack follows the reference project’s Spring Boot, Flyway, PostgreSQL 16, Next.js standalone Docker build, theme tokens, typography, and header, sidebar, and inline ad placements. Movie-specific pages use the same visual tokens and a responsive catalog layout.

## Run the stack

Docker Desktop and Compose are needed. The workspace already has an `.env` with generated local credentials. For a new installation, copy `.env.example` to `.env` and populate it with a database password, a unique Redis password, a JWT secret of at least 32 bytes, a media key of at least 32 bytes, and an admin password of at least 6 characters and at most 72 UTF-8 bytes. The bootstrap account is created only when there is no active administrator. Existing users and passwords are preserved.

```sh
deploy/scripts/start.sh
deploy/scripts/status.sh
```

| Service | Default address |
| --- | --- |
| Public site | http://localhost:3300 |
| Admin login | http://localhost:3300/admin/login |
| Backend API | http://localhost:8381/api/v1 |
| Backend health | http://localhost:8381/actuator/health |
| Media health | http://localhost:8390/health |
| Images | http://localhost:3300/media/images/{category}/{uuid} |
| PostgreSQL | `postgres:5432/movie` on the Compose network |

PostgreSQL data is in the `movie-pg` volume. Media is persisted under `media-storage/storage/images` and `media-storage/storage/metadata`. The frontend forwards API requests, uploads and media streams on its own origin. Set `PUBLIC_SITE_URL` to the exact browser origin so same-origin authentication checks and secure HTTPS cookies work. For an internet deployment, terminate HTTPS at the ingress, restrict direct backend and storage access at the network boundary and back up the database and media directory together.

## Git workflow

Use `./scripts/pull-code.sh` to fast-forward a clean working tree from its configured upstream. Use `./scripts/push-code.sh "Describe your changes"` to stage repository-wide additions, edits, and deletions, commit them, and push to the current branch's upstream. Git respects `.gitignore` for new files and uses your local credentials.

## Architecture

The Next.js App Router lives in frontend/src/app. Shared controls live in src/components/ui. Public catalog reads use features/catalog/controller, repository and service in the Java backend. Flyway V3 versions public cache keys via transactional PostgreSQL triggers. V4 indexes referenced images by UUID, URL, MIME type, decoded length and ETag. The service keeps image bytes on disk. Legacy references are indexed in scheduled batches.

Redis stores public JSON under shadowmovies:v2 with a database revision and a 90-second default TTL. Set CACHE_TTL_SECONDS to zero to disable caching. Writes change the revision atomically. Old keys expire even if Redis was unavailable during a write. Searches and admin requests go directly to PostgreSQL. Docker monitors Redis separately so a cache outage leaves the backend healthy.

Five Compose services include Redis 7 (internal), `frontend` (Next.js, 3300), `backend` (Spring Boot, 8381), `media-storage` (Node.js, 8390) and `postgres` (internal). Movie video is hosted **only** on three external providers: **Dailymotion, Rumble and PeerTube**. ShadowMovies stores the provider's video ID and a backend-built embed URL, never video bytes. YouTube, local MP4/WebM, direct HLS and local video upload were removed from the active application.

```
Browser -> frontend -> backend -> PostgreSQL        (catalog, providers, sources, ads, users)
Browser -> frontend -> media-storage -> images/*.b64 (decoded to binary image responses)
Browser -> official provider player (iframe)         (video traffic never passes through ShadowMovies)
```

### Image storage (Base64)

Uploaded images are validated by file signature, size and decoded pixel count, auto-oriented, stripped of EXIF/GPS metadata, optionally optimized to WebP (alpha preserved, never enlarged), then stored **as Base64 text** in `media-storage/storage/images/{category}/{uuid}.b64` via a temp file and atomic rename. Metadata (type, size, dimensions, sha256) is in `media-storage/storage/metadata/{uuid}.json`. Categories: `posters`, `thumbnails`, `banners`, `advertisements`, `genres`, `general`. PostgreSQL indexes metadata and references such as `/media/images/posters/{uuid}`; no Base64 is ever stored in the database or returned by a catalog API.

Public requests to `GET /media/images/{category}/{uuid}` are served as **normal binary images** (`image/webp`, `image/jpeg` or `image/png`) with the decoded `Content-Length`, an `ETag` (sha256) and immutable caching (a changed image always gets a new UUID). Browsers cannot render a Base64 file directly, and sending Base64 would add ~33% transfer size, so the service decodes on the fly. Base64 also costs about **33% more disk space** than the binary image.

Limits: 16 MB per image (`IMAGE_MAX_SIZE_MB`), 50 megapixels decoded, animated images rejected. Unreferenced images older than 24 hours are removed automatically; an image still referenced by a movie, genre, advertisement or user profile is never deleted. Legacy `/media/photos/{uuid}.{png,jpg,webp}` URLs are still resolved from `images/general`.

Migrating older binary images (none existed in this installation):

```sh
deploy/scripts/compose.sh exec media-storage node migrate.mjs --dry-run
deploy/scripts/compose.sh exec media-storage node migrate.mjs
```

The migration is idempotent, verifies each checksum, copies originals to `storage/.legacy-backup/` (nothing is deleted) and prints a JSON report.

### Video providers and sources

Admin → **Video providers** (permissions control viewing and changes): enable/disable, priority, connection test, health, and the approved PeerTube instances (HTTPS public hostnames only; private, loopback and link-local addresses are refused, including after DNS resolution; redirects are never followed). Admin → Movies → Actions → **Video sources**: paste a video URL, validate and preview it, then save. Accepted input:

| Provider | Accepted | Stored embed |
| --- | --- | --- |
| Dailymotion | video URL, `dai.ly` link, embed URL or ID | `https://www.dailymotion.com/embed/video/{id}` |
| Rumble | the **embed** URL from Share → Embed (page URLs are rejected) or embed ID | `https://rumble.com/embed/{id}/` |
| PeerTube | `/w/{id}` or `/videos/watch/{id}` URL on an approved instance | `{origin}/videos/embed/{id}` |

Embed HTML is never accepted or stored. A movie can have any mix of sources; duplicates are rejected; publishing a movie requires at least one enabled source. Upload directly on a provider's site and enter the link. Optional official API upload also sends a file to Dailymotion or PeerTube when authorized account configuration is present. Dailymotion uses a private API key with `video.manage` and `DAILYMOTION_PROFILE_ID`. PeerTube uses `PEERTUBE_INSTANCE_URL`, `PEERTUBE_UPLOAD_TOKEN` and `PEERTUBE_UPLOAD_CHANNEL`. Visibility defaults to private at the provider. Add the returned link after processing and after configuring the provider's intended visibility. Rumble uses manual upload. No provider accounts are configured in the default deployment. Legacy YouTube/local video values were archived in `legacy_video_sources`, and affected movies show "needs new video source" until an admin adds one.

### Playback and failover

`/watch/[id]` mounts exactly one official provider iframe. Sources are ordered by source priority (default: Dailymotion, Rumble, PeerTube) with providers whose health check reports DOWN moved last. A source counts as ready only when the provider host answered a reachability probe, the iframe loaded and, for PeerTube, the official embed API reported `ready`. If it is not ready within `PLAYBACK_READINESS_TIMEOUT_MS`, or the player reports an error, it is retried (`PLAYBACK_MAX_RETRIES`, exponential backoff) and then the next source is used; failed sources are remembered for the session; if none remain the page shows an unavailable state with **Try again**. Users can also switch servers manually. Failover is purely technical: it does not bypass geo, copyright or access restrictions. Position is restored after a switch only when both sources have known durations within 2 seconds and the player supports seeking (PeerTube embed API). Rumble exposes no verified player API, so its readiness and errors cannot be observed beyond load.

The backend checks each enabled provider on a schedule (`PROVIDER_HEALTH_INTERVAL_MS`); three consecutive failures mark a provider DOWN until a probe succeeds. Playback events are stored for 30 days. Public endpoints are `GET /api/v1/movies/{id}/sources` and `POST /api/v1/playback/events`.

### Provider accounts and free-plan limits

No provider accounts are configured by this project. Embedding public videos does not need API credentials. Creating accounts, email/phone verification, terms and uploads are done by you on the providers' own sites; check each provider's current free-plan upload, storage and embedding rules before relying on it. For PeerTube choose an instance that allows registration, uploads and embedding, then approve its origin under Admin → Providers.

## Administration

1. Sign in using `APP_ADMIN_EMAIL` and `APP_ADMIN_PASSWORD` from `.env`.
2. Create a movie as a draft with poster, banner and thumbnail, add its video sources, then publish.
3. Configure ads under Advertisements and enable them under Settings. Each placement accepts one active creative. Banner and destination links use built-in impressions and click counts. External scripts run inside isolated frames. Visitors do not sign in.
4. Assign users a role. The built-in Administrator role controls users and privileged permissions. The Editor role covers catalog, sources, images and advertisements. Role permissions are enforced by the backend.

## Authentication and languages

The browser uses short-lived bearer access tokens and a rotating HttpOnly refresh cookie. PostgreSQL stores hashed refresh tokens and session state. Password resets revoke sessions, and changing your password signs out your other sessions. User, role, audit, catalog and media management lists use the reference pagination contract. JSON APIs are served under `/api/v1`. The standalone image service authorizes uploads through `/api/v1/admin/media/upload-session`. The versioned account API uses stable user UUIDs, while existing numeric movie links remain valid.

Use the globe menu for **English** or **ខ្មែរ**. The browser cookie drives SSR and metadata, and the same locale persists through sign-in and navigation. Movie titles, descriptions and summaries, genre names, and advertisement titles can be edited in both languages. Empty Khmer fields fall back to the English content. Catalog URLs remain stable. Adding `?lang=en` or `?lang=km` selects an alternate language for direct links.

## Operations and verification

See [deployment and recovery](deploy/README.md) and [review results](docs/CODEX_REVIEW_REPORT.md). From the repository root after starting the stack, run

```sh
(cd backend && mvn test)
(cd frontend && npm ci && npm run typecheck && npm run lint && npm test && npm run build)
(cd media-storage && npm ci)
node --test tests/media.test.mjs
npm ci --prefix tests
tests/node_modules/.bin/playwright install chromium
HEADED=1 deploy/scripts/test.sh
```

The integration suite creates temporary records and simulates provider responses. Keep it on the isolated test stack. No provider account is required.
