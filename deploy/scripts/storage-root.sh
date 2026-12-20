#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."

# Use the resolved Compose mount, including overrides set in .env.
deploy/scripts/compose.sh config | awk '
  $1 == "-" && $2 == "type:" { bind = ($3 == "bind"); source = "" }
  bind && $1 == "source:" { source = $0; sub(/^[[:space:]]*source:[[:space:]]*/, "", source) }
  bind && $1 == "target:" && $2 == "/app/storage" && source != "" {
    sub(/^"/, "", source); sub(/"$/, "", source)
    print source
    found = 1
  }
  END { if (!found) exit 1 }
'
