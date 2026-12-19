#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
docker info >/dev/null
dc=deploy/scripts/compose.sh
"$dc" config -q
port=$(sed -n 's/^FRONTEND_PORT=//p' .env | head -1)
if command -v lsof >/dev/null; then
  for spec in frontend:3300 backend:8381 media-storage:8390; do
    service=${spec%:*}
    case $service in
      backend) key=BACKEND_PORT ;;
      media-storage) key=MEDIA_PORT ;;
      frontend) key=FRONTEND_PORT ;;
    esac
    value=$(sed -n "s/^$key=//p" .env | head -1)
    value=${value:-${spec#*:}}
    if lsof -nPiTCP:"$value" -sTCP:LISTEN >/dev/null && [ -z "$("$dc" ps -q "$service")" ]; then
      echo "Port $value is already occupied" >&2
      exit 1
    fi
  done
fi
"$dc" up --build -d --wait --wait-timeout 180
"$dc" ps
echo "Open http://localhost:${FRONTEND_PORT:-${port:-3300}}"
