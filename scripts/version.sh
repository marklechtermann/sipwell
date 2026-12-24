#!/usr/bin/env bash
# The version of the next release, taken over from Hydra's scheme.
#
#   scripts/version.sh next     the higher of version.txt and the highest v* tag plus one patch
#   scripts/version.sh prefix   the version in version.txt
#   scripts/version.sh latest   the highest v* tag without its "v", or nothing if there is none
#
# Every version is plain X.Y.Z. The Git tags are the only memory of the counter, nothing is committed back.
# To start a new minor or major line, raise version.txt (for example to 0.2.0).
set -euo pipefail

root="$(git rev-parse --show-toplevel)"

prefix() {
  local value
  value="$(sed -n 's|^\([0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*\)$|\1|p' "$root/version.txt" | head -n 1)"
  if [ -z "$value" ]; then
    echo "version.sh: version.txt does not hold a version of the form X.Y.Z" >&2
    exit 1
  fi
  echo "$value"
}

latest() {
  git -C "$root" tag --list 'v[0-9]*.[0-9]*.[0-9]*' | sed -n 's|^v\([0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*\)$|\1|p' | sort -V | tail -n 1
}

higher() {
  printf '%s\n%s\n' "$1" "$2" | sort -V | tail -n 1
}

case "${1:-}" in
  prefix) prefix ;;
  latest) latest ;;
  next)
    start="$(prefix)"
    tag="$(latest)"
    if [ -z "$tag" ]; then
      echo "$start"
    else
      IFS=. read -r major minor patch <<<"$tag"
      higher "$start" "$major.$minor.$((patch + 1))"
    fi
    ;;
  *)
    echo "usage: $0 next | prefix | latest" >&2
    exit 2
    ;;
esac
