#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"

resolve_jdk_bin() {
  if command -v javac >/dev/null 2>&1 && javac -version >/dev/null 2>&1; then
    echo ""
    return
  fi
  for candidate in \
    "/opt/homebrew/opt/openjdk@17/bin" \
    "/opt/homebrew/opt/openjdk/bin" \
    "/usr/local/opt/openjdk@17/bin" \
    "/usr/local/opt/openjdk/bin"; do
    if [[ -x "$candidate/javac" && -x "$candidate/java" ]]; then
      echo "$candidate/"
      return
    fi
  done
  echo "ERROR: Could not find a working JDK (javac/java). Install OpenJDK 17+." >&2
  exit 1
}

JDK_BIN="$(resolve_jdk_bin)"
JAVAC="${JDK_BIN}javac"
JAVA="${JDK_BIN}java"

BUILD_MAIN="$ROOT_DIR/out/main"
BUILD_TEST="$ROOT_DIR/out/test"
mkdir -p "$BUILD_MAIN" "$BUILD_TEST"

# Compile main Java sources + copy web resources
find src/main/java -name "*.java" > "$ROOT_DIR/out/sources.txt"
"$JAVAC" --release 17 -encoding UTF-8 -d "$BUILD_MAIN" @"$ROOT_DIR/out/sources.txt"
cp -R src/main/resources/* "$BUILD_MAIN/"

if [[ "${1:-}" == "--test" ]]; then
  find src/test/java -name "*.java" > "$ROOT_DIR/out/test-sources.txt"
  "$JAVAC" --release 17 -encoding UTF-8 -cp "$BUILD_MAIN" -d "$BUILD_TEST" @"$ROOT_DIR/out/test-sources.txt"
  "$JAVA" -cp "$BUILD_MAIN:$BUILD_TEST" com.nie.bdms.BdmsTestSuite
  exit 0
fi

exec "$JAVA" -cp "$BUILD_MAIN" com.nie.bdms.Main "$@"
