#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROPERTIES="$ROOT/gradle.properties"
DRY_RUN=false

if [[ "${1:-}" == "--dry-run" ]]; then
    DRY_RUN=true
    shift
fi

usage() {
    echo "Usage: $0 [--dry-run] [major|minor|patch|X.Y.Z]" >&2
    echo "  Default: patch" >&2
}

if [[ $# -gt 1 ]]; then
    usage
    exit 1
fi

current="$(sed -n 's/^mod_version=//p' "$PROPERTIES" | head -n1)"
if [[ ! "$current" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
    echo "Invalid current mod_version: $current" >&2
    exit 1
fi

part="${1:-patch}"
case "$part" in
    major|minor|patch)
        IFS=. read -r major minor patch <<< "$current"
        case "$part" in
            major) new="$((major + 1)).0.0" ;;
            minor) new="$major.$((minor + 1)).0" ;;
            patch) new="$major.$minor.$((patch + 1))" ;;
        esac
        ;;
    *)
        new="${part#v}"
        if [[ ! "$new" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
            echo "Invalid version: $part" >&2
            usage
            exit 1
        fi
        ;;
esac

if [[ "$new" == "$current" ]]; then
    echo "mod_version is already $current"
    exit 0
fi

if [[ "$DRY_RUN" == true ]]; then
    echo "Would bump mod_version: $current -> $new"
    exit 0
fi

tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT
sed "s/^mod_version=.*/mod_version=$new/" "$PROPERTIES" > "$tmp"
cat "$tmp" > "$PROPERTIES"
echo "Bumped mod_version: $current -> $new"
