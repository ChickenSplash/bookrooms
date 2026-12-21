#!/usr/bin/env bash
# Builds the mod and puts the Fabric jar on the dev server (localhost:25596) and in the Prism
# instance used to join it, then restarts the server.
#   ./dev/deploy.sh [--fresh] [--no-build]
#     --fresh     also delete the Bookrooms dimension, so it generates again with the new jar
#                 (overworld portals stay and build a new other side when next used)
#     --no-build  deploy the 26.4 Fabric jar already in build/jar
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
repo=$(dirname "$here")
instance="$HOME/.local/share/PrismLauncher/instances/26.4 Bookrooms/minecraft/mods"
fresh=false build=true
for arg in "$@"; do
  case $arg in
    --fresh) fresh=true ;;
    --no-build) build=false ;;
    *) echo "Unknown option: $arg" >&2; exit 1 ;;
  esac
done

$build && "$repo/build.sh"
jar=$(ls "$repo"/build/jar/bookrooms-*+26.4-fabric.jar)

# Stopped first: a running server must never have its jar replaced under it.
docker compose -f "$here/compose.yaml" stop
mkdir -p "$here/data/mods"
ls "$here"/data/mods/fabric-api-*.jar >/dev/null 2>&1 || cp "$repo"/test/26.4-fabric/data/mods/fabric-api-*.jar "$here/data/mods/"
rm -f "$here"/data/mods/bookrooms-*.jar
cp "$jar" "$here/data/mods/"

if $fresh && [[ -d $here/data/world ]]; then
  rm -rf "$here/data/world/dimensions/bookrooms"
  [[ -f $here/data/world/bookrooms-portals.txt ]] && sed -i '/^bookrooms:bookrooms /d' "$here/data/world/bookrooms-portals.txt"
  echo "Bookrooms dimension deleted: it generates again"
fi

docker compose -f "$here/compose.yaml" up -d --wait

# The game may be open, so the new jar is moved into place, never written over the old one.
if [[ -d $instance ]]; then
  cp "$jar" "$instance/.bookrooms.new"
  rm -f "$instance"/bookrooms-*.jar
  mv "$instance/.bookrooms.new" "$instance/$(basename "$jar")"
  pgrep -f 'instances/26.4 Bookrooms' >/dev/null && echo "The game is open: reconnect for server-side changes; restart it if client code, assets or registrations changed"
fi
echo "Deployed $(basename "$jar"): join localhost:25596"
