#!/usr/bin/env bash
# Restore to a fresh database and staging directory only. Never overwrite live data.
set -euo pipefail
source_dir=$(cd "${1:?Pass a backup folder}" && pwd)
cd "$(dirname "$0")/../.."
umask 077
name="restore_$(date +%s)"
mkdir "backups/$name"
tar xf "$source_dir/storage.tar" -C "backups/$name"
dc=deploy/scripts/compose.sh
"$dc" exec -T postgres createdb -U movie "$name"
"$dc" exec -T postgres pg_restore -U movie --exit-on-error -d "$name" < "$source_dir/movie.dump"
"$dc" exec -T postgres psql -U movie -d "$name" -c 'select version,success from flyway_schema_history'
echo "Restored to $name and backups/$name"
