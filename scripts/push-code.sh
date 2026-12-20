#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

if (( $# > 1 )); then
  echo "Usage: $0 [\"commit message\"]" >&2
  exit 1
fi

branch=$(git symbolic-ref --quiet --short HEAD) || {
  echo "Switch to a branch before pushing." >&2
  exit 1
}
remote=$(git config --get "branch.$branch.remote") || {
  echo "The current branch has no upstream. Set its upstream before pushing." >&2
  exit 1
}
destination=$(git config --get "branch.$branch.merge") || {
  echo "The current branch has no upstream destination." >&2
  exit 1
}
if [[ "$remote" == "." || "$destination" != refs/heads/* ]]; then
  echo "The upstream must be a branch on a Git remote." >&2
  exit 1
fi

git add --all -- .
if ! git diff --cached --quiet; then
  git commit -m "${1:-Update ShadowMovies}"
fi
exec git push -- "$remote" "HEAD:$destination"
