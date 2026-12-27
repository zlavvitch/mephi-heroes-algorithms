#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

LIB=libs/heroes_task_lib-1.0-SNAPSHOT.jar
if [[ ! -f "$LIB" ]]; then
    echo "Missing dependency: $LIB" >&2
    exit 1
fi

if command -v javac >/dev/null 2>&1; then
    compiler=(javac --release 17)
else
    # В окружении с Java runtime могут быть модули без отдельных бинарников.
    compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17)
fi
if command -v jar >/dev/null 2>&1; then
    packer=(jar)
else
    packer=(java -m jdk.jartool/sun.tools.jar.Main)
fi

rm -rf build/classes build/tests
mkdir -p build/classes build/tests dist
"${compiler[@]}" -encoding UTF-8 -cp "$LIB" -d build/classes src/programs/*.java
"${packer[@]}" --create --file dist/obf.jar -C build/classes .
"${compiler[@]}" -encoding UTF-8 -cp "$LIB:dist/obf.jar" -d build/tests tests/AlgorithmsTest.java
java -cp "$LIB:dist/obf.jar:build/tests" AlgorithmsTest
echo "Built: dist/obf.jar"
