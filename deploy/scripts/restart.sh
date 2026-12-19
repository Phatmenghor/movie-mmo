#!/usr/bin/env bash
set -eu
dc="$(dirname "$0")/compose.sh"
"$dc" restart "$@"
"$dc" up -d --no-build --wait
