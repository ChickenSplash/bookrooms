#!/usr/bin/env bash
# Builds the mod for Fabric, NeoForge and Forge with plain javac in Docker, against the test servers'
# own jars (Minecraft 26.x ships unobfuscated, so no Gradle, Loom or ModDevGradle, and the same
# classes work under either loader). Both test servers must have started once so their jars exist.
#   ./build.sh [Fabric server data folder]
#     →  build/jar/fabric/bookrooms-fabric-<version>.jar
#        build/jar/neoforge/bookrooms-neoforge-<version>.jar
#        build/jar/forge/bookrooms-forge-<version>.jar
#
# - src/ is the whole mod, compiled against the plain game (with Mixin, for its mixins); fabric/,
#   neoforge/ and forge/ are each loader's entry point; client/ is the client-only part (renderers,
#   screens and client mixins), compiled against Prism Launcher's client jar and libraries. Each jar is
#   src/ + client/ + data/ + assets/ + its loader's entry point and metadata.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
data=$(cd "${1:-$here/test/data}" && pwd)
neo=$here/test-neoforge/data
mc=$(ls "$data/versions" | sort -V | tail -1)
prism=$HOME/.local/share/PrismLauncher
client=$prism/libraries/com/mojang/minecraft/$mc/minecraft-$mc-client.jar
[[ -f $client ]] || { echo "No $mc client jar: launch a $mc instance in Prism once" >&2; exit 1; }
meta=$here/fabric/fabric.mod.json
version=$(grep -oP '"version":\s*"\K[^"]+' "$meta")
description=$(grep -oP '"description":\s*"\K[^"]+' "$meta")
# Fabric's "~26.4" is NeoForge's "[26.4,26.5)".
range=$(grep -oP '"minecraft":\s*"~\K[0-9.]+' "$meta")
neo_range="[$range,${range%.*}.$(( ${range##*.} + 1 )))"
api=$(ls "$data"/mods/fabric-api-*.jar | head -1)

[[ -f $(ls "$neo"/libraries/net/neoforged/neoforge/*/neoforge-*-universal.jar 2>/dev/null | head -1) ]] || {
  echo "No NeoForge to build against: start the NeoForge test server once (cd test-neoforge && docker compose up -d)" >&2
  exit 1
}

forge=$here/test-forge/data
[[ -f $(ls "$forge"/libraries/net/minecraftforge/forge/*/forge-*-universal.jar 2>/dev/null | head -1) ]] || {
  echo "No Forge to build against: start the Forge test server once (cd test-forge && docker compose up -d)" >&2
  exit 1
}

b=$here/build
# Only the build's own folders: build/ also holds the portal preview (tools/portal.mjs).
rm -rf "$b/jar" "$b/api" "$b/lib" "$b/out" "$b/pack"
mkdir -p "$b/api" "$b/lib" "$b/out/client" "$b/out/common" "$b/out/fabric" "$b/out/neoforge" "$b/out/forge" "$b/jar/fabric" "$b/jar/neoforge" "$b/jar/forge"
unzip -qq -j "$api" 'META-INF/jars/fabric-api-base-*.jar' 'META-INF/jars/fabric-lifecycle-events-v1-*.jar' \
  'META-INF/jars/fabric-command-api-v2-*.jar' 'META-INF/jars/fabric-events-interaction-v0-*.jar' -d "$b/api"

# Docker Desktop only shares some folders, so the client's jars go through the build folder.
cp "$client" "$b/lib/client.jar"
find "$prism/libraries" -name '*.jar' -not -path '*/com/mojang/minecraft/*' -not -path '*/sponge-mixin/*' \
  -not -path '*/net/neoforged/*' -not -path '*/net/fabricmc/*' -exec cp -t "$b/lib" {} +

docker run --rm \
  -v "$here:/mod" -v "$data/versions/$mc:/mc/versions/$mc:ro" -v "$data/libraries:/mc/libraries:ro" \
  eclipse-temurin:25-jdk sh -euc '
    javac() { command javac --release 25 -Xlint:all,-classfile,-processing -Werror -proc:none "$@"; }
    # The plain game and its libraries, no loader, so src/ can only use what both loaders have.
    game=$(find /mc/versions /mc/libraries -name "*.jar" -not -path "*/net/fabricmc/*" -not -path "*/net/neoforged/*" \
      -not -path "*/sponge-mixin/*" -not -path "*/net/minecraft/server/*" | tr "\n" ":")
    # Mixin too, for the mixins that run on both sides (src/.../mixin/; the client ones are in client/).
    mixin=$(find /mc/libraries -path "*/sponge-mixin/*" -name "*.jar" | sort | tail -1)
    javac -cp "$game$mixin" -d /mod/build/out/common $(find /mod/src -name "*.java")

    # The client part sees only the client, its libraries and Mixin (its annotations last, after the game).
    lib=$(find /mod/build/lib -name "*.jar" | tr "\n" ":")
    javac -cp "$lib/mod/build/out/common:$mixin" -d /mod/build/out/client $(find /mod/client -name "*.java")

    fabric=$(find /mc/libraries -path "*/net/fabricmc/*" -name "*.jar" | tr "\n" ":")
    api=$(find /mod/build/api -name "*.jar" | tr "\n" ":")
    javac -cp "$game$fabric$api/mod/build/out/common" -d /mod/build/out/fabric $(find /mod/fabric/src -name "*.java")

    # NeoForge: its patched game and libraries, from the NeoForge test server.
    neo=$(find /mod/test-neoforge/data/libraries -name "*.jar" -not -path "*/installertools/*" \
      -not -path "*/net/minecraft/server/*" | tr "\n" ":")
    javac -cp "$neo/mod/build/out/common" -d /mod/build/out/neoforge $(find /mod/neoforge/src -name "*.java")

    # Forge: the same, from the Forge test server.
    forge=$(find /mod/test-forge/data/libraries -name "*.jar" -not -path "*/installertools/*" -not -name "*-shim.jar" \
      -not -path "*/net/minecraft/server/*" | tr "\n" ":")
    javac -cp "$forge/mod/build/out/common" -d /mod/build/out/forge $(find /mod/forge/src -name "*.java")
  '

for loader in fabric neoforge forge; do
  dir=$b/pack/$loader
  mkdir -p "$dir"
  cp -r "$b/out/common/." "$b/out/client/." "$b/out/$loader/." "$here/data" "$here/assets" "$here/src/bookrooms.mixins.json" "$dir/"
done
# Each jar carries its loader in its version (0.13.4+fabric, 0.13.4+neoforge), as the Modrinth versions
# do, so CurseForge's duplicate check doesn't take the NeoForge jar for a copy of the Fabric one.
sed "s/\"version\": \"$version\"/\"version\": \"$version+fabric\"/" "$meta" > "$b/pack/fabric/fabric.mod.json"
mkdir -p "$b/pack/neoforge/META-INF"
sed -e "s/\${version}/$version+neoforge/" -e "s/\${minecraft}/$neo_range/" -e "s|\${description}|$description|" \
  "$here/neoforge/neoforge.mods.toml" > "$b/pack/neoforge/META-INF/neoforge.mods.toml"
# Forge finds the mixins through the jar's manifest.
mkdir -p "$b/pack/forge/META-INF"
sed -e "s/\${version}/$version+forge/" -e "s/\${minecraft}/$neo_range/" -e "s|\${description}|$description|" \
  "$here/forge/mods.toml" > "$b/pack/forge/META-INF/mods.toml"
printf 'Manifest-Version: 1.0\nMixinConfigs: bookrooms.mixins.json\n' > "$b/pack/forge/META-INF/MANIFEST.MF"
# Forge wants a pack.mcmeta in the jar (the other two make their own), or it loads neither data/ nor assets/.
# One file serves both, so it spans the game's resource and data pack formats.
unzip -p "$data/versions/$mc/server-$mc.jar" version.json | python3 -c '
import json, sys
v = json.load(sys.stdin)["pack_version"]
json.dump({"pack": {"description": "Bookrooms", "min_format": min(v["resource_major"], v["data_major"]),
                    "max_format": max(v["resource_major"], v["data_major"])}}, sys.stdout, indent=2)' > "$b/pack/forge/pack.mcmeta"
# Forge's Mixin (0.8.7) knows no Java level above 21, and refuses a config that names one.
sed -i 's/"JAVA_25"/"JAVA_21"/' "$b/pack/forge/bookrooms.mixins.json"

for loader in fabric neoforge forge; do
  out=$b/jar/$loader/bookrooms-$loader-$version.jar
  (cd "$b/pack/$loader" && zip -qr -X "$out" .)
  echo "Built $out"
done
rm -rf "$b/api" "$b/lib" "$b/out" "$b/pack"

# The showcase page draws the mobs from the same model files as the jar.
python3 "$here/tools/models.py"
# And the wiki reads its figures from the same files (tools/wiki/ holds its pages).
python3 "$here/tools/wiki.py"
