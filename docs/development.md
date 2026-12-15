# Development

- `./build.sh` → `build/jar/fabric/bookrooms-fabric-<version>.jar` and `build/jar/neoforge/bookrooms-neoforge-<version>.jar` (plain javac in Docker against the two test servers' jars; start both once first).
- Layout: `src/` is the whole mod and uses no loader API; `fabric/` and `neoforge/` each hold one entry point (registering the generator and biome source codecs and the portal block, and passing on level load, server tick, command registration and block use) plus that loader's metadata. `data/` and `assets/` go in both jars. `client/` holds the mixins and `bookrooms.mixins.json`: client ones (the portal overlay and the flying book's renderer) and two that run on both sides (`ServerLevelMixin`, which passes game events to the book nests, and `DefaultAttributesMixin`, the book's attributes), plus the book renderer. It is compiled against Prism's client jar and libraries, so a 26.4 instance must have been launched once, and goes in both jars. The book's entity type is registered by each loader's entry point, like the portal block. Block render layers come from the textures in 26.x, so the portal block itself needs no client code.
- Dev server (play-testing by hand): `dev/compose.yaml` (`bookrooms-dev`, online mode, `localhost:25596`, a normal world in creative that is kept between runs). `./dev/deploy.sh` builds, stops the server, swaps the Fabric jar there and in the `26.4 Bookrooms` Prism instance, and starts it again; `--fresh` also deletes the Bookrooms dimension so it generates again, `--no-build` deploys the jar already built. The test servers below are for automated checks and stay throwaway.
- Test server: `test/compose.yaml` (offline, `localhost:25595`, flat, Fabric API + Carpet). `docker compose up -d --wait`, copy the jar into `test/data/mods`, drive a Carpet fake player over RCON (`docker exec bookrooms-test rcon-cli "player bot spawn ..."`). Stop it afterwards.
- NeoForge test server: `test-neoforge/compose.yaml` (offline, `localhost:25594`, flat, no Carpet, so no fake player: check it starts and that `setblock ~ ~ ~ bookrooms:portal` works). Copy the NeoForge jar into `test-neoforge/data/mods`.
- After a Minecraft update: bump `VERSION` in both test `compose.yaml` files (and `NEOFORGE_VERSION`) and in `dev/compose.yaml` and `minecraft` in `fabric/fabric.mod.json`, start both test servers once, rebuild.
- `tools/check.sh` runs the offline checker (`tools/Check.java`) against `Layout`: a map round 0, 0, reachability of all 5 levels, lantern spacing and headroom, feature counts and ceiling stats. `tools/Find.java` prints the nearest lectern, chest and enchanting table to 0, 0 for seed 12345.
- Minecraft 26.4 ships unobfuscated, so the mod compiles with plain `javac` against the server jars, Fabric API's and NeoForge's, with no Gradle.
- Code: `Layout.java` (all generation, plain Java), `MazeChunkGenerator.java` (codes to block states and block entities), `ZoneBiomeSource.java`, `Portals.java` (lighting, linking, building the other side), `PortalBlock.java` (the nether-portal subclass that fills a lit frame), the `mob/` package (`BookNestBlock`, `BookNestBlockEntity` and `BookNestItem`: the book nest; `BookEntity`: the flying book; `Nests`: what they share, the alarm and which shelves a book can move into; `ArchivistEntity` and `Archivists`: the Archivist and when it comes), `Bookrooms.java` (the loader-free hub: endermen, `/bookrooms`, events from the entry points), `Gibberish.java` (lectern books).

## Releasing

1. Bump `version` in `fabric/fabric.mod.json`, build, try both jars on their test servers.
2. `gh release create v<version> build/jar/fabric/*.jar build/jar/neoforge/*.jar`.
3. `scripts/modrinth.py version <version>`: one Modrinth version per loader (`<version>+fabric`, `<version>+neoforge`), changelog from the GitHub release. `scripts/modrinth.py page` refreshes the page from `docs/modrinth.md`. CurseForge has no API for its description: paste the same file there (Markdown mode). Its pictures load from `raw.githubusercontent.com/.../main/showcase/shots/*.webp`, so renaming or deleting a shot breaks both pages until they're updated. Needs `MODRINTH_TOKEN` in the environment or an uncommitted `.env`.
4. The showcase (`showcase/`) is served at https://minecraft-mods.chickensplash.dpdns.org/bookrooms/ by the homelab's `minecraft-mods` container from a clone of this repo: publishing the GitHub release updates it by itself (`.github/workflows/deploy-showcase.yml`, run by the homelab's own runner in `~/homelab/github-runner`, fast-forwards that clone to the release's tag). To put the tip of `main` there between releases, run the workflow by hand with no tag (`gh workflow run deploy-showcase.yml`).

## Portal texture

- `node tools/portal.mjs` draws the animated portal swirl (original, generated with maths like the pre-1.5 game did) into `assets/bookrooms/textures/block/portal.png` and its `.mcmeta`: a 16 × 512 strip of 32 frames, translucent through its alpha channel. `PICK` at the top chooses the palette and style (paper · calm since 0.10.0).
- `node tools/portal.mjs preview` writes `build/portal-preview/index.html`: every palette and style animated side by side, with vanilla's swirl copied from the Prism client jar to compare (in `build/`, never committed).

## Logo

- The logo is original 16 × 16 pixel art in `tools/logo.mjs`: the lantern in front of a frozen frame of the portal swirl, drawn with the same maths as `tools/portal.mjs` (variant `paper rounded`). `node tools/logo.mjs preview` shows every variant at every size in `build/logo-preview/index.html`. `node tools/logo.mjs` writes `showcase/logo.svg`; the PNGs (`assets/bookrooms/icon.png` 128 px for the jar, `showcase/logo-512.png`, `showcase/favicon.png`) are that SVG scaled with nearest-neighbour: `magick -background none -density 2000 showcase/logo.svg -filter point -resize 16x16 logo16.png`, then `magick logo16.png -filter point -resize 128x128 assets/bookrooms/icon.png` (and 512, 64).
- `design/logo-ideas.html` has the first logo ideas, before the swirl.

## Adding a mob

Every mob the mod adds gets, in the same change:

- **A spawn egg**, `bookrooms:<mob>_spawn_egg`: an id and a `createSpawnEgg` registration in both loaders' entry points (after the entity types), `assets/bookrooms/items/` and `models/item/` JSON, a name in `lang/en_us.json`, and a 16 × 16 picture painted by `tools/eggs.py` in the manner of the game's own eggs (the game's egg outline and lighting, in the mob's colours, carrying a feature of the mob; big mobs get the larger outline with something standing clear of it, as the warden's has). The showcase page shows it in the corner of the mob's 3D view. The eggs are not in the creative inventory: `/give @s bookrooms:<mob>_spawn_egg`.
- **A model file and texture** (`assets/bookrooms/entity_models/<mob>.json`, `textures/entity/<mob>.png`), read by `client/ModelFile`, so the showcase page can draw it too (see how-it-works, "Mob models").
- **A slide on the showcase page** (`showcase/index.html`, with its movement in `showcase/mobs.js`).
