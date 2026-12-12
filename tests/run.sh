#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
javac -d "$TMP" app/src/main/java/com/armis/music/{Track,Catalog}.java tests/CoreTest.java
java -cp "$TMP" CoreTest
