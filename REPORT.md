> Historical architecture before the migration. See [the current review](docs/CODEX_REVIEW_REPORT.md).

This is a historical deployment report. The current stack uses [Spring Boot media middleware](deploy/README.md).

# ShadowMovies: Architecture and Service Report

Movie catalog and streaming site with an admin panel, ad placements, and a standalone disk-backed media service.
Run mode: Docker Compose (project `movie-streaming`). All 4 containers healthy.

## Services

| Service | Tech | Host port | Container port | Status |
|---|---|---|---|---|
| frontend | Next.js 16.4.6, React 19, Tailwind 3.4 | 3300 | 3000 | healthy |
| backend | Spring Boot 3.5.16, Java 25, Security, JDBC, Flyway, JWT, Actuator | 8381 | 8081 | healthy |
| media-storage | Node.js (server.mjs), disk storage | 8390 | 8090 | healthy |
| postgres | PostgreSQL 16 alpine | internal only | 5432 | healthy |

Startup order: postgres -> backend -> frontend (frontend also waits for media-storage).
Storage: volume `movie-pg` (database); `./media-storage/storage` (photos/, videos/, .uploads/).

## How services connect

Browser -> frontend (:3300)
- /api/*     -> backend:8081
- /uploads/* -> media-storage:8090
- /media/*   -> media-storage:8090 (byte-range streaming)
backend -> postgres (db/user "movie"); backend -> media-storage (shared MEDIA_KEY)
media-storage -> backend /api/v1/admin/media/upload-session (upload authorization)

## Backend

Files: MovieApplication.java, Catalog.java, Security.java, migration V1__catalog.sql.
Tables: users, genres, movies, ads, settings, media_cleanup.

Public endpoints: GET /api/v1/movies, /api/v1/movies/home, /api/v1/movies/{id}, /api/v1/genres, /api/v1/ads;
POST /api/v1/ads/{id}/impression, /api/v1/ads/{id}/click, /api/v1/auth/login.

Admin endpoints use bearer authentication under `/api/v1/admin`. Management list requests use POST to each resource’s `/all` route.
GET and PUT `/api/v1/admin/ads/settings` control public ads.

Roles: admin (manages users) and editor (catalog, media, ads).
Admin seed from APP_ADMIN_EMAIL / APP_ADMIN_PASSWORD if the email doesn't exist.
Health: http://localhost:8381/actuator/health -> UP

## Media service

Limits: photos 16 MB, videos 20 GB, 8 MB upload chunks. Formats: png, jpg, webp, mp4, webm (UUID names).
Endpoints: POST /uploads, /uploads/{uuid}, GET /media/{photos|videos}/{uuid}.{ext} (byte ranges), GET /health, /internal/*.
Background cleanup keeps files still referenced by another movie or ad.
Health: http://localhost:8390/health -> UP

## Frontend

Public: / (home), /movies, /movies/[id], /watch/[id] (local MP4/WebM or YouTube, source switcher).
Admin: /admin/login, /admin (movies, genres, ads, users).
Proxy routes: /api, /uploads, /media. Ads in header, sidebar and inline.
Status: http://localhost:3300 -> HTTP 200

## Config (.env keys)

DB_PASSWORD, JWT_SECRET (>=32 bytes), MEDIA_KEY (>=32 bytes), APP_ADMIN_EMAIL, APP_ADMIN_PASSWORD (12-72 bytes).
Optional: PUBLIC_SITE_URL, FRONTEND_PORT, BACKEND_PORT, MEDIA_PORT.

## Tests

tests/media.test.mjs, tests/integration.mjs (live stack), tests/browser.mjs (Playwright); backend: mvn -f backend/pom.xml verify.
Not run in this session.

## Commands

docker compose up -d --build --wait
docker compose ps
docker compose logs -f <service>
docker compose down

## Production notes

HTTPS at ingress; restrict ports 8381 and 8390; back up movie-pg and media-storage/storage together; set PUBLIC_SITE_URL.
