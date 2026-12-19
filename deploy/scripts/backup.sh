#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
umask 077
dir="backups/movie-$(date +%Y%m%d-%H%M%S)"
mkdir -p backups
mkdir "$dir"
deploy/scripts/compose.sh exec -T postgres pg_dump -U movie -Fc movie > "$dir/movie.dump"
deploy/scripts/compose.sh exec -T postgres pg_restore -l < "$dir/movie.dump" > "$dir/manifest"
tar cf "$dir/storage.tar" media-storage/storage
echo "$dir"
