#!/usr/bin/env bash
# Run on your Mac, once: lets GitHub start a release on the server, and nothing else.
# Makes a new key, allows it on the server for release.sh only, and copies its secret half for you to paste into GitHub.
# Running it again replaces the key.
set -euo pipefail
server="${1:-root@77.216.215.217}"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

ssh-keygen -q -t ed25519 -N '' -C github-release -f "$tmp/key"
line="command=\"/root/bashmobarmeg/deploy/release.sh\",restrict $(cat "$tmp/key.pub")"
ssh "$server" 'set -e
  test -x /root/bashmobarmeg/deploy/release.sh || { echo "release.sh is not on the server yet"; exit 1; }
  f=/root/.ssh/authorized_keys
  cp -p "$f" "$f.before-github"
  { grep -v " github-release$" "$f.before-github" || true; cat; } > "$f"' <<< "$line"
pbcopy < "$tmp/key"

echo "The server accepts the new key. Its secret half is on your clipboard."
echo "1. Open https://github.com/RyanAbdaul/my-website/settings/secrets/actions/new"
echo "2. Name: RELEASE_KEY   Secret: paste   then Add secret"
echo "3. Copy something else afterwards, so the key leaves your clipboard."
