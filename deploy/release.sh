#!/usr/bin/env bash
# Back up, then put one commit of main on this server. GitHub's release runs it over SSH, with a key that can run nothing
# else (see allow-github.sh). By hand: ./release.sh <commit>
set -euo pipefail

# Inside a function, so that bash has read all of it before the checkout replaces this file.
main() {
  local sha="${SSH_ORIGINAL_COMMAND:-${1:-}}"
  [[ "$sha" =~ ^[0-9a-f]{40}$ ]] || { echo "Give the full id of a commit"; exit 1; }
  cd "$(dirname "$0")/.."

  exec 9> /tmp/bashmobarmeg-release.lock
  flock -n 9 || { echo "Another release is running"; exit 1; }

  git fetch --quiet origin main
  git merge-base --is-ancestor "$sha" origin/main || { echo "Refused: $sha is not on main"; exit 1; }
  # Going back needs a person: the older code may not fit the database any more.
  git merge-base --is-ancestor HEAD "$sha" || { echo "Refused: the server has something that $sha does not"; exit 1; }
  git diff --quiet HEAD || { echo "Refused: files were changed on the server:"; git diff --stat HEAD; exit 1; }

  echo "== Backup"
  deploy/backup.sh
  echo "== Update to $sha"
  git checkout --quiet -B main "$sha"
  deploy/deploy.sh --no-pull
  exit 0
}
main "$@"
