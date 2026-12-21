#!/usr/bin/env bash
# Runs tools/Check.java against the layout package (src/.../world/layout/): plain Java, no Minecraft.
# Needs a JDK 25: $JAVA_HOME, else the newest in ~/.local/share/jdks, else java on the PATH.
set -euo pipefail
here=$(cd "$(dirname "$0")/.." && pwd)
if [[ -z ${JAVA_HOME:-} ]]; then
  jdk=$(ls -d "$HOME"/.local/share/jdks/jdk-* 2>/dev/null | sort -V | tail -1 || true)
  [[ -n $jdk ]] && export JAVA_HOME=$jdk
fi
bin=${JAVA_HOME:+$JAVA_HOME/bin/}
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
"${bin}javac" -d "$out" "$here"/src/dev/chickensplash/bookrooms/world/layout/*.java "$here/tools/Check.java"
"${bin}java" -Xss64m -Xmx4g -cp "$out" dev.chickensplash.bookrooms.world.layout.Check
