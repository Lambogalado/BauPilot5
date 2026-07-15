#!/usr/bin/env sh
set -eu

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_VERSION=8.11.1
GRADLE_USER_HOME=${GRADLE_USER_HOME:-"$HOME/.gradle"}
DIST_ROOT="$GRADLE_USER_HOME/wrapper/dists/gradle-$GRADLE_VERSION-bin"
GRADLE_HOME="$DIST_ROOT/gradle-$GRADLE_VERSION"
GRADLE_BIN="$GRADLE_HOME/bin/gradle"
ZIP_FILE="$DIST_ROOT/gradle-$GRADLE_VERSION-bin.zip"
URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"

if [ ! -f "$GRADLE_BIN" ]; then
  mkdir -p "$DIST_ROOT"
  echo "Gradle $GRADLE_VERSION wird beim ersten Start heruntergeladen..."
  if command -v curl >/dev/null 2>&1; then
    curl -L --fail --retry 3 --connect-timeout 30 -o "$ZIP_FILE" "$URL"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ZIP_FILE" "$URL"
  else
    echo "Fehler: AndroidIDE benoetigt curl oder wget." >&2
    exit 1
  fi

  if command -v unzip >/dev/null 2>&1; then
    unzip -q -o "$ZIP_FILE" -d "$DIST_ROOT"
  else
    echo "Fehler: AndroidIDE benoetigt unzip." >&2
    exit 1
  fi
fi

exec sh "$GRADLE_BIN" -p "$APP_HOME" "$@"
