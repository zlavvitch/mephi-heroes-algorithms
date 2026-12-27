#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
GAME="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
if [[ ! -f "$GAME" ]]; then
    echo "Game JAR not found: $GAME" >&2
    exit 1
fi
if [[ ! -f dist/obf.jar ]]; then
    echo "Build dist/obf.jar first" >&2
    exit 1
fi
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/jars"
cp dist/obf.jar "$TMP/jars/obf.jar"
if command -v javac >/dev/null 2>&1; then
    javac -cp "$GAME" -d "$TMP" integration/LoaderSmokeTest.java
else
    java -m jdk.compiler/com.sun.tools.javac.Main -cp "$GAME" -d "$TMP" integration/LoaderSmokeTest.java
fi
(cd "$TMP" && java -cp "$GAME:$TMP" LoaderSmokeTest)
