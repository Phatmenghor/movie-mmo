#!/usr/bin/env bash
set -eu
exec "$(dirname "$0")/compose.sh" stop "$@"
