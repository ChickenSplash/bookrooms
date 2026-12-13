#!/usr/bin/env bash
# Builds the mod with plain javac in Docker, against a server's own jars (Minecraft 26.x ships
# unobfuscated, so no Gradle or Loom). The server must have started once so its jars exist.
#   ./build.sh [server data folder]   →   build/jar/bookrooms-<version>.jar
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
data=${1:-$here/test/data}
data=$(cd "$data" && pwd)
mc=$(ls "$data/versions" | sort -V | tail -1)
version=$(grep -oP '"version":\s*"\K[^"]+' "$here/fabric.mod.json")
api=$(ls "$data"/mods/fabric-api-*.jar | head -1)

rm -rf "$here/build"
mkdir -p "$here/build/api" "$here/build/classes" "$here/build/jar"
unzip -qq -j "$api" 'META-INF/jars/fabric-api-base-*.jar' 'META-INF/jars/fabric-lifecycle-events-v1-*.jar' 'META-INF/jars/fabric-command-api-v2-*.jar' 'META-INF/jars/fabric-events-interaction-v0-*.jar' -d "$here/build/api"

docker run --rm \
  -v "$here:/mod" -v "$data/versions/$mc:/mc/versions/$mc:ro" -v "$data/libraries:/mc/libraries:ro" \
  eclipse-temurin:25-jdk sh -euc '
    cp=$(find /mc/versions /mc/libraries /mod/build/api -name "*.jar" \
      -not -path "*/sponge-mixin/*" -not -path "*/net/neoforged/*" -not -path "*/net/minecraft/server/*" | tr "\n" ":")
    javac --release 25 -Xlint:all,-classfile,-processing -Werror -proc:none -cp "$cp" -d /mod/build/classes $(find /mod/src -name "*.java")
    cp /mod/fabric.mod.json /mod/build/classes/
    cp -r /mod/data /mod/assets /mod/build/classes/
    jar --create --file "/mod/build/jar/bookrooms-'"$version"'.jar" -C /mod/build/classes .
  '
rm -rf "$here/build/api" "$here/build/classes"
echo "Built $here/build/jar/bookrooms-$version.jar"
