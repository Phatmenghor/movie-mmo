#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
dc=deploy/scripts/compose.sh
export COMPOSE_PROJECT_NAME=movie-verification
export MOVIE_STORAGE="$PWD/backups/verification-storage"
export FRONTEND_PORT=${TEST_PORT:-13300} BACKEND_PORT=18381 MEDIA_PORT=18390
export PUBLIC_SITE_URL="http://localhost:$FRONTEND_PORT"
export APP_ADMIN_EMAIL=verification@example.org
export ACCESS_TOKEN_TTL_MS=15000
export PLAYBACK_READINESS_TIMEOUT_MS=4000 PROVIDER_HEALTH_INTERVAL_MS=3600000
mkdir -p "$MOVIE_STORAGE" docs/evidence
trap '"$dc" down' EXIT
"$dc" up -d --no-build --wait
RUN_BROWSER=1 node tests/integration.mjs
node tests/auth.mjs
node tests/redis.mjs
