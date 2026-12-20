#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
docker info >/dev/null
dc=deploy/scripts/compose.sh
"$dc" config -q
env_file=${MOVIE_ENV_FILE:-.env}
configured_port() {
  local key=$1
  if [[ -n ${!key:-} ]]; then
    printf '%s\n' "${!key}"
  elif [[ -f "$env_file" ]]; then
    sed -n "s/^$key=//p" "$env_file" | head -1
  fi
}
port=$(configured_port FRONTEND_PORT)
if command -v lsof >/dev/null; then
  for spec in frontend:3300 backend:8381 media-storage:8390; do
    service=${spec%:*}
    case $service in
    backend) key=BACKEND_PORT ;;
    media-storage) key=MEDIA_PORT ;;
    frontend) key=FRONTEND_PORT ;;
    esac
    value=$(configured_port "$key")
    value=${value:-${spec#*:}}
    if lsof -nPiTCP:"$value" -sTCP:LISTEN >/dev/null && [ -z "$("$dc" ps -q "$service")" ]; then
      echo "Port $value is already occupied" >&2
      exit 1
    fi
  done
fi
"$dc" build backend media-storage frontend
storage=$(bash deploy/scripts/storage-root.sh)
legacy="$PWD/media-storage/storage"
if [[ "$storage" == "$PWD/backend/storage" && -d "$legacy" ]]; then
  if [[ -e "$storage" ]] && ! rmdir "$storage"; then
    echo "Both storage directories exist. Merge them before starting to avoid overwriting images." >&2
    exit 1
  fi
  "$dc" stop frontend backend media-storage
  mv "$legacy" "$storage"
fi
mkdir -p "$storage"
"$dc" up --no-build --remove-orphans -d --wait --wait-timeout 180
"$dc" ps
echo "Open http://localhost:${FRONTEND_PORT:-${port:-3300}}"
