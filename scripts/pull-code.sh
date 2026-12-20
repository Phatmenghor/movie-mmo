#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

git symbolic-ref --quiet HEAD >/dev/null || {
  echo "Switch to a branch before pulling." >&2
  exit 1
}
git rev-parse --verify --quiet '@{upstream}' >/dev/null || {
  echo "The current branch has no upstream. Set its upstream before pulling." >&2
  exit 1
}
if [[ -n "$(git status --porcelain)" ]]; then
  echo "Commit or stash local changes before pulling." >&2
  exit 1
fi

exec git pull --ff-only
