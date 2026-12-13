#!/usr/bin/env bash
# Runs tools/Check.java against src/.../Layout.java in Docker (no Minecraft needed).
set -euo pipefail
here=$(cd "$(dirname "$0")/.." && pwd)
docker run --rm -v "$here:/m" eclipse-temurin:25-jdk sh -euc '
  out=$(mktemp -d)
  javac -d "$out" /m/src/dev/chickensplash/bookrooms/Layout.java /m/tools/Check.java
  java -Xss64m -Xmx4g -cp "$out" dev.chickensplash.bookrooms.Check'
