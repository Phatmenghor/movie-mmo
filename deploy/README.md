# ShadowMovies deployment

From this directory run `./scripts/start.sh`. The stack runs the frontend, Movie backend, [Resource Storage](../resource-storage/README.md), PostgreSQL, and Redis. The media middleware owns image uploads, delivery, project keys, and soft deletion. Movie authorizes its browser users and calls Resource Storage with the server-side project key in MEDIA_KEY. The development project and storage operator have separate keys. Resource Storage has its own Maven build, Docker image and operator API. The bundled setup shares the media project and asset tables with Movie.

## Local startup

Run `./scripts/start.sh`. No .env file is needed on a fresh development stack. The [Compose YAML](docker-compose.yml) supplies the PostgreSQL password, Redis password, JWT signing value, and separate media keys. The development admin username and password are defined there as well. Backend, media, and frontend ports bind to loopback by default.

An existing .env file or an environment override still takes precedence. Keep existing credentials with an existing PostgreSQL volume because PostgreSQL applies its bootstrap password only when initializing a new database. Replace the published development credentials before using shared hosts or public ingress.

## Spring profiles

Set `SPRING_PROFILES_ACTIVE=local`, `dev`, or `prod` in Compose or in the launching environment. Both services default to `local` in `application.yml`. Use `default` explicitly to start with Swagger off and local connection defaults.

| Profile | Swagger default | Resource Storage default | Upload per file |
| --- | --- | --- | --- |
| `local` | On | Compressed JPEG files | 10 MB |
| `dev` | On | PostgreSQL image bytes | 10 MB |
| `prod` | Off | Compressed JPEG files | 10 MB |
| `default` | Off | Compressed JPEG files | 10 MB |

Open the selected `application-{profile}.yml` in each service to see its PostgreSQL connection, multipart limits, and Swagger default. Movie also shows its Redis connection there. The base `application.yml` holds the active-profile default and shared behavior such as pool sizing and timeouts. Production requires explicit PostgreSQL and Redis connection addresses, supplied by bundled Compose. Local profile files show the development values and accept overrides from the environment. Bundled Compose supplies the required connection values to the production profile.

The 82 MB multipart request limit leaves room for up to eight 10 MB files plus form overhead. To change the limit, update the selected profile or set `VIDEO_UPLOAD_MAX_SIZE` for Movie and `IMAGE_MAX_SIZE_MB` for Resource Storage. If an image comes through Movie, both services' limits apply. `VIDEO_UPLOAD_MAX_REQUEST` and `IMAGE_UPLOAD_MAX_REQUEST` override total request sizes. The provider upload service uses Movie’s multipart file limit by default. `VIDEO_UPLOAD_MAX_BYTES` can impose a lower cap on provider uploads. `SWAGGER_ENABLED` and `MEDIA_STORAGE_MODE` can override profile defaults.

File mode writes the medium (or single compressed) JPEG as `backend/storage/{project}/{YYYY-MM}/{id}.jpg` and indexes it in PostgreSQL. Batch uploads also store a small JPEG and the original in the same month directory. Each asset keeps its original storage location when the mode changes. Keep the existing mount for assets stored on disk.

With local Docker, open [Movie Swagger UI](http://localhost:8381/swagger-ui/index.html) or [Resource Storage Swagger UI](http://localhost:8390/swagger-ui/index.html). Both backend ports are bound to loopback in the bundled Compose setup.

## Back up and restore

For a consistent file-mode snapshot, pause writes and stop the frontend and backend using `./scripts/stop.sh frontend backend media-storage`. Keep PostgreSQL running and execute `./scripts/backup.sh`. This archives the database and mounted image directory. Save `.env` securely outside Git. Database-mode JPEGs travel in the PostgreSQL dump. Keep any legacy or file-mode uploads in the archive alongside it.

To rehearse recovery, run `./scripts/restore.sh ../backups/movie-TIMESTAMP` using a trusted archive. The script restores into a new staging database and directory. Verify both before changing the deployment. Do not downgrade an applied Flyway history in place.


## Verification

After building, run `./scripts/test.sh` with Node 24 or newer and Chromium installed using `npm ci --prefix tests` and `tests/node_modules/.bin/playwright install chromium`. The isolated verification project uses localhost ports 13300, 18381, and 18390, a separate database, short access-token lifetimes, and its own image directory. It stops its containers on exit. `HEADED=1` shows Chromium.

On the default mount, startup moves the old media directory to `backend/storage` before starting the middleware. An explicit `MOVIE_STORAGE` override remains under operator control. Movie and Resource Storage share PostgreSQL so Movie can soft-delete replaced assets.
