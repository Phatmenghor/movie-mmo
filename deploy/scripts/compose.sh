#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/../.."
env_file=${MOVIE_ENV_FILE:-.env}
if [ -e "$env_file" ]; then
  exec docker compose --env-file "$env_file" -f deploy/docker-compose.yml "$@"
fi
exec docker compose --env-file /dev/null -f deploy/docker-compose.yml "$@"
