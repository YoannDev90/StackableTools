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

# mc|source tree|neoforge|metadata|minecraft range
TARGETS=(
    "1.20.4|1.20|20.4.253|mods|[1.20.4,1.20.5)"
    "1.20.6|1.20|20.6.144|neoforge|[1.20.6,1.20.7)"
    "1.21.1|1.21|21.1.268|neoforge|[1.21,1.21.2)"
    "1.21.4|1.21|21.4.161|neoforge|[1.21.2,1.21.5)"
    "1.21.8|1.21|21.8.57|neoforge|[1.21.5,1.21.9)"
    "1.21.11|1.21.9|21.11.48|neoforge|[1.21.9,1.22)"
    "26.1|26|26.1.2.130|neoforge|[26.1,26.2)"
    "26.2|26|26.2.0.95|neoforge|[26.2,26.3)"
    "26.3|26|26.3.0.118|neoforge|[26.3,26.4)"
)

for target in "${TARGETS[@]}"; do
    IFS='|' read -r mc source neoforge metadata range <<<"$target"
    echo "==> NeoForge $neoforge for Minecraft $mc"
    ./gradlew :neoforge:clean :neoforge:build "${GRADLE_ARGS[@]}" \
        -PneoforgeSourceVersion="$source" \
        -Pneoforge_version="$neoforge" \
        -Pneoforge_minecraft_version="$mc" \
        -Pneoforge_minecraft_dependency="$range" \
        -PneoforgeMetadata="$metadata" >"build-neoforge-${mc}.log" 2>&1
    cp "neoforge/build/libs/stackabletools-${VERSION}.jar" \
        "$DIST/stackabletools-${VERSION}-neoforge-mc${mc}.jar"
    rm -f "build-neoforge-${mc}.log"
done

echo "NeoForge artifacts:"
ls -1 "$DIST"/stackabletools-"$VERSION"-neoforge-mc*.jar
