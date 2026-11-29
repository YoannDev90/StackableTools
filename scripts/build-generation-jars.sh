#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

VERSION="$(grep '^mod_version' gradle.properties | cut -d= -f2)"
DIST="${1:-dist}"

rm -rf "$DIST"
mkdir -p "$DIST"

while IFS= read -r generation; do
  ID="$(jq -r '.id' <<<"$generation")"
  SOURCE="$(jq -r '.source' <<<"$generation")"
  MC_SRC="$(jq -r '.mc_src' <<<"$generation")"
  MC_VER="$(jq -r '.minecraft_version' <<<"$generation")"
  FABRIC_API="$(jq -r '.fabric_api_version' <<<"$generation")"
  YARN="$(jq -r '.yarn_mappings // empty' <<<"$generation")"
  LOADER="$(jq -r '.loader_version // empty' <<<"$generation")"
  MC_DEP="$(jq -r '.minecraft_dependency' <<<"$generation")"

  if [ ! -d "fabric/mc-$SOURCE" ]; then
    echo "Missing source tree fabric/mc-$SOURCE for generation $ID" >&2
    exit 1
  fi

  echo "Building generation $ID from fabric/mc-$SOURCE..."
  PROPS=(
    -DmcVersion="$MC_SRC"
    -PmcVersion="$MC_SRC"
    -PsourceVersion="$SOURCE"
    -Pminecraft_version="$MC_VER"
    -Pfabric_api_version="$FABRIC_API"
    -PminecraftDependency="$MC_DEP"
  )
  [ -n "$YARN" ] && PROPS+=(-Pyarn_mappings="$YARN")
  [ -n "$LOADER" ] && PROPS+=(-Ploader_version="$LOADER")

  built=false
  for attempt in 1 2 3; do
    if ./gradlew :clean :build "${PROPS[@]}" --no-daemon -q > "build-generation-${ID}.log" 2>&1; then
      built=true
      break
    fi
    if ! grep -qE 'Could not (resolve|GET|HEAD|download)|429 Too Many Requests|Connection reset|Read timed out|Temporary failure in name resolution' "build-generation-${ID}.log"; then
      cat "build-generation-${ID}.log" >&2
      exit 1
    fi
    echo "Dependency/network failure for generation $ID on attempt ${attempt}; retrying in $((attempt * 20))s..."
    sleep $((attempt * 20))
  done

  if [ "$built" != true ]; then
    cat "build-generation-${ID}.log" >&2
    exit 1
  fi

  JAR="build/libs/stackabletools-${VERSION}.jar"
  if [ ! -f "$JAR" ]; then
    echo "Expected $JAR was not produced" >&2
    exit 1
  fi
  cp "$JAR" "$DIST/stackabletools-${VERSION}-mc${ID}.jar"
  rm -f "build-generation-${ID}.log"
done < <(jq -c '.generations[]' versions.json)

echo "Building NeoForge 26.3..."
./gradlew :neoforge:clean :neoforge:build --no-daemon -q > "build-neoforge.log" 2>&1
cp "neoforge/build/libs/stackabletools-${VERSION}.jar" "$DIST/stackabletools-${VERSION}-neoforge-mc26.3.jar"
rm -f "build-neoforge.log"

echo "Built generation artifacts:"
ls -lh "$DIST"
