# Development

- `./build.sh` → `build/jar/backrooms-<version>.jar` (plain javac in Docker against `test/data`'s jars).
- Test server: `test/compose.yaml` (offline, `localhost:25595`, flat, Fabric API + Carpet). `docker compose up -d --wait`, copy the jar into `test/data/mods`, drive a Carpet fake player over RCON (`docker exec backrooms-test rcon-cli "player bot spawn ..."`). Stop it afterwards.
- After a Minecraft update: bump `VERSION` in `test/compose.yaml` and `minecraft` in `fabric.mod.json`, start the test server once, rebuild.
- `tools/check.sh` runs the offline checker (`tools/Check.java`) against `Layout`: a map round 0, 0, reachability of all 5 levels, lantern spacing and headroom, feature counts and ceiling stats. `tools/Find.java` prints the nearest lectern, chest and enchanting table to 0, 0 for seed 12345.
- Minecraft 26.4 ships unobfuscated, so the mod compiles with plain `javac` against the server jar and Fabric API's jars, with no Gradle.
- Code: `Layout.java` (all generation, plain Java), `MazeChunkGenerator.java` (codes to block states and block entities), `ZoneBiomeSource.java`, `Portals.java` (lighting, linking, travel), `Backrooms.java` (registration, endermen, `/backrooms`), `Gibberish.java` (lectern books).

## Releasing

1. Bump `version` in `fabric.mod.json`, build, try it on the test server.
2. `gh release create v<version> build/jar/backrooms-<version>.jar`.
3. Point the showcase's Download button (`showcase/index.html`) at the new jar.

## Logo

- The lantern logo is original 16 × 16 pixel art in `tools/logo.mjs`. `node tools/logo.mjs` writes `showcase/logo.svg`; the PNGs (`assets/backrooms/icon.png` 128 px for the jar, `showcase/logo-512.png`, `showcase/favicon.png`) are that SVG scaled with nearest-neighbour: `magick -background none -density 2000 showcase/logo.svg -filter point -resize 16x16 logo16.png`, then `magick logo16.png -filter point -resize 128x128 assets/backrooms/icon.png` (and 512, 64).
- `design/logo-ideas.html` has the other ideas it was picked from.
