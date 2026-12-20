#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
dc=deploy/scripts/compose.sh
export COMPOSE_PROJECT_NAME=movie-verification SPRING_PROFILES_ACTIVE=local
export MOVIE_STORAGE="$PWD/backups/verification-storage" MEDIA_STORAGE_MODE=FILE
export FRONTEND_PORT=${TEST_PORT:-13300} BACKEND_PORT=18381 MEDIA_PORT=18390
export PUBLIC_SITE_URL="http://localhost:$FRONTEND_PORT"
export APP_ADMIN_EMAIL=verification@example.org
export ACCESS_TOKEN_TTL_MS=15000
export PLAYBACK_READINESS_TIMEOUT_MS=4000 PROVIDER_HEALTH_INTERVAL_MS=3600000
# Keep multipart boundary tests independent of deployment overrides.
export VIDEO_UPLOAD_MAX_SIZE=10MB VIDEO_UPLOAD_MAX_REQUEST=82MB
export IMAGE_MAX_SIZE_MB=10 IMAGE_UPLOAD_MAX_SIZE=10MB IMAGE_UPLOAD_MAX_REQUEST=82MB IMAGE_MAX_BATCH=8
mkdir -p "$MOVIE_STORAGE" docs/evidence
finish() {
  result=$?
  if [ "$result" -ne 0 ]; then
    mkdir -p backups
    "$dc" logs --no-color >backups/verification-failure.log || true
  fi
  "$dc" down
}
trap finish EXIT
"$dc" up -d --no-build --wait
RUN_BROWSER=1 node tests/integration.mjs
node tests/auth.mjs
node tests/redis.mjs
unset MEDIA_STORAGE_MODE
export SPRING_PROFILES_ACTIVE=dev
"$dc" up -d --no-build --wait media-storage
node tests/media-database.mjs
