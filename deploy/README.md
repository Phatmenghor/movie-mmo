# ShadowMovies operations

Use Docker Desktop or Docker Engine with Compose v2. Run these commands from deploy. Use the repository root .env for all scripts. On a new host copy ../.env.example to ../.env, restrict file permissions and fill all required values. Generate independent random secrets with openssl rand -hex 32. Set PUBLIC_SITE_URL to the actual frontend origin.

```sh
./scripts/start.sh
./scripts/status.sh
./scripts/logs.sh --tail 50
./scripts/restart.sh
./scripts/backup.sh
./scripts/stop.sh
```

Start builds all images and waits for Docker health. The Maven and Node builds run inside Docker. The frontend listens on 3300. Only the local host can reach ports 8381 and 8390 directly. Keep PostgreSQL and Redis internal. Use an HTTPS reverse proxy for public traffic. Restrict access to Docker and backups. The movie-streaming project owns movie-streaming_movie-pg. Changing the project name selects different storage.

Before backup, pause writes and stop backend, frontend and media-storage with ./scripts/stop.sh frontend backend media-storage. Leave postgres running. Restart with ./scripts/start.sh. Back up .env separately in secure storage. To rehearse recovery use ./scripts/restore.sh ../backups/movie-TIMESTAMP with a trusted archive. This creates an isolated restore_TIMESTAMP database and extracts media under backups. Check the tables and media before any cutover. For rollback deploy the previous source against a fresh movie database restored from that version's dump with the corresponding storage tree. Never downgrade an applied Flyway history in place.

After building, run ./scripts/test.sh with Node 24+ and the verification browser installed using `npm ci --prefix tests` and `tests/node_modules/.bin/playwright install chromium` from the repository root. This starts movie-verification on 13300, 18381 and 18390, uses its own database, short access-token TTL and backups/verification-storage, and removes those containers and their network on exit. The verification database volume and image files are retained. TEST_PORT=3300 requires the main frontend to be stopped. HEADED=1 shows Chromium. The Redis interruption test only runs under movie-verification.
