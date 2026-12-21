#!/usr/bin/env bash
# Builds the mod's jars for every Minecraft version and loader with Gradle (Stonecutter; see
# settings.gradle.kts), then the showcase's models and the wiki, which read the same files.
#   ./build.sh [Gradle arguments]
#     →  build/jar/bookrooms-<version>+<Minecraft version>-<loader>.jar, one per version and loader
#        (bookrooms-0.19.0+26.4-fabric.jar, bookrooms-0.19.0+1.21.1-neoforge.jar and so on)
# Gradle downloads Minecraft, the loaders and any JDK a version needs by itself; it only needs a JDK
# (21 or newer) to start: $JAVA_HOME, else the newest in ~/.local/share/jdks, else java on the PATH.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
if [[ -z ${JAVA_HOME:-} ]]; then
  jdk=$(ls -d "$HOME"/.local/share/jdks/jdk-* 2>/dev/null | sort -V | tail -1 || true)
  [[ -n $jdk ]] && export JAVA_HOME=$jdk
fi

rm -rf "$here/build/jar"
(cd "$here" && nice ./gradlew jars --console=plain -q "$@")
for jar in "$here"/build/jar/*.jar; do echo "Built $jar"; done

# The showcase page draws the mobs from the same model files as the jar.
python3 "$here/tools/models.py"
# And the wiki reads its figures from the same files (tools/wiki/ holds its pages).
python3 "$here/tools/wiki.py"
