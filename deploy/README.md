# ShadowMovies deployment

From this directory run `./scripts/start.sh`. The stack runs the frontend, Movie backend, [Resource Storage](../resource-storage/README.md), PostgreSQL, and Redis. The media middleware owns image uploads, delivery, indexing, project keys, and cleanup. Movie authorizes its browser users and calls Resource Storage with the server-side project key in MEDIA_KEY. Set STORAGE_ADMIN_KEY to a separate secret for provisioning project keys. Resource Storage has its own Maven build, Docker image and operator API. The bundled setup uses the existing database tables for reference cleanup compatibility.

- Production defaults to file storage. Spring writes compressed JPEGs to `backend/storage/{project}/{YYYY-MM}/{category}/` and keeps the index in PostgreSQL.
- Set `SPRING_PROFILES_ACTIVE=dev` to default to PostgreSQL byte storage. `MEDIA_STORAGE_MODE=FILE` or `DATABASE` overrides either profile. Each asset retains its original storage location when the configuration changes.
- The storage volume also contains legacy Base64 files. Keep it mounted until those legacy references are no longer needed. Existing public URLs continue to resolve.
- Open Swagger UI at `http://localhost:8381/swagger-ui/index.html` for Movie and at `http://localhost:8390/swagger-ui/index.html` for media with local Docker. Set `SWAGGER_ENABLED=false` to disable documentation on a deployment. The backend port is bound to loopback in Compose.

## Back up and restore

For a consistent file-mode snapshot, pause writes and stop the frontend and backend using `./scripts/stop.sh frontend backend media-storage`. Keep PostgreSQL running and execute `./scripts/backup.sh`. This archives the database and mounted image directory. Save `.env` securely outside Git. Database-mode JPEGs travel in the PostgreSQL dump. Keep any legacy or file-mode uploads in the archive alongside it.

To rehearse recovery, run `./scripts/restore.sh ../backups/movie-TIMESTAMP` using a trusted archive. The script restores into a new staging database and directory. Verify both before changing the deployment. Do not downgrade an applied Flyway history in place.


## Verification

After building, run `./scripts/test.sh` with Node 24 or newer and Chromium installed using `npm ci --prefix tests` and `tests/node_modules/.bin/playwright install chromium`. The isolated verification project uses localhost ports 13300, 18381, and 18390, a separate database, short access-token lifetimes, and its own image directory. It stops its containers on exit. `HEADED=1` shows Chromium.

On the default mount, startup moves the old media directory to `backend/storage` before starting the middleware. An explicit `MOVIE_STORAGE` override remains under operator control. Movie and media share PostgreSQL so media cleanup can check Movie references before deleting bytes.
