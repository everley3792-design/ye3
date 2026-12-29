#!/usr/bin/env bash
# Runs pure compiled Kotlin/Java tests. Does not exercise Android UI or Room on device.
set -euo pipefail
cd "$(dirname "$0")/.."
CLASSES=app/build/intermediates/built_in_kotlinc/release/compileReleaseKotlin/classes
test -d "$CLASSES" || { echo "Compile release Kotlin first."; exit 1; }
CACHE="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1"
K=$(find -L "$CACHE/org.jetbrains.kotlin/kotlin-stdlib/2.4.10" -name '*.jar' -print -quit)
S=$(find -L "$CACHE/org.jetbrains.kotlinx/kotlinx-serialization-core-jvm" -name '*.jar' -print -quit)
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"; JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
"$JAVAC" -d "$TMP" -cp "$CLASSES:$K:$S" scripts/smoke/*.java
for file in scripts/smoke/*.java; do
    cls="$(basename "$file" .java)"
    "$JAVA" -cp "$TMP:$CLASSES:$K:$S" "$cls"
done
python3 scripts/audit_registry.py
