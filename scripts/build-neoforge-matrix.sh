#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

DIST="${1:-dist}"
VERSION="$(grep '^mod_version' gradle.properties | cut -d= -f2)"
mkdir -p "$DIST"

GRADLE_ARGS=(--no-daemon --console=plain)
JAVA_PATHS=()
for java_home in "${JAVA17_HOME:-}" "${JAVA21_HOME:-}" "${JAVA25_HOME:-}"; do
    [[ -n "$java_home" && -d "$java_home" ]] && JAVA_PATHS+=("$java_home")
done
if ((${#JAVA_PATHS[@]})); then
    IFS=,
    GRADLE_ARGS+=("-Dorg.gradle.java.installations.paths=${JAVA_PATHS[*]}")
    unset IFS
fi

# id|compile mc|source tree|neoforge|metadata|minecraft range
TARGETS=(
    "1.20|1.20.4|1.20|20.4.253|both|[1.20.4,1.20.7)"
    "1.21|1.21.1|1.21|21.1.268|neoforge|[1.21,1.21.9)"
    "1.21.9|1.21.11|1.21.9|21.11.48|neoforge|[1.21.9,1.22)"
    "26|26.1|26|26.1.2.130|neoforge|[26.1,26.4)"
)

for target in "${TARGETS[@]}"; do
    IFS='|' read -r id mc source neoforge metadata range <<<"$target"
    echo "==> NeoForge $neoforge for Minecraft $range"
    if ! ./gradlew :neoforge:clean :neoforge:build "${GRADLE_ARGS[@]}" \
        -PneoforgeSourceVersion="$source" \
        -Pneoforge_version="$neoforge" \
        -Pneoforge_minecraft_version="$mc" \
        -Pneoforge_minecraft_dependency="$range" \
        -PneoforgeMetadata="$metadata" >"build-neoforge-${id}.log" 2>&1; then
        cat "build-neoforge-${id}.log" >&2
        exit 1
    fi
    cp "neoforge/build/libs/stackabletools-${VERSION}.jar" \
        "$DIST/stackabletools-${VERSION}-neoforge-mc${id}.jar"
    rm -f "build-neoforge-${id}.log"
done

echo "NeoForge artifacts:"
ls -1 "$DIST"/stackabletools-"$VERSION"-neoforge-mc*.jar
