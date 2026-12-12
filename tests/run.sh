#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
JAR=$(mktemp --suffix=.jar)
trap 'rm -f "$JAR"' EXIT
kotlinc app/src/main/java/com/gt6/flip/Gearbox.kt tests/Verify.kt -include-runtime -d "$JAR"
java -jar "$JAR" tests/vectors.tsv
