<p align="center"><img src="showcase/logo-512.png" width="128" height="128" alt="Bookrooms logo: a lantern ringed with portal brown"></p>

# Bookrooms

A Fabric mod for Minecraft 26.4 that adds the Bookrooms: an endless, dark library maze of bookshelves, five levels deep, lit by the odd hanging lantern.

**Server-side only, vanilla blocks only.** Players join with an unmodded client, and a world stays vanilla if the mod is removed.

![A lectern in a long corridor](showcase/shots/lectern.jpg)

## Getting in

1. Build a frame of **bookshelves** round an opening 1 to 3 blocks wide and 2 to 3 high (corners optional), like a nether portal.
2. Place a **lantern** in the opening (plain, soul or copper). It is used up and the opening fills with a glowing brown panel.
3. Stand in it for **4 seconds**. Mobs, items, minecarts and boats go straight through.

Portals link by coordinates at **1:1**: a portal at x 1200, z -340 in the overworld leads to x 1200, z -340 in the Bookrooms (always level 3), and back. If there is no portal on the other side within 16 blocks, a matching one is built, as the nether does. Portals only work between the overworld and the Bookrooms.

Break a frame bookshelf to close a portal.

## Inside

- **Five levels**, joined by oak stairwells.
- **Four zones:** The Stacks, The Narrows (tight and dark), The Halls (wide and pillared) and The Reading Rooms (many rooms, well lit). Corridors run 1 to 4 wide.
- **Floors** of sandstone, with whole areas of stone bricks. Ceilings sometimes drop by a block or two.
- **Light** only from hanging lanterns, soul lanterns and copper lanterns. Bring torches.
- **Things to find:** chests with stronghold library loot, lecterns holding books of nonsense, chiseled bookshelves with (sometimes enchanted) books, and rare enchanting rooms ringed with bookshelves.
- **Endermen** turn up now and then. Nothing else spawns.
- **`/bookrooms`** tells you the level, zone, corridor width and floor where you stand.

## Install

Put `bookrooms-<version>.jar` in the server's `mods/` folder, next to [Fabric API](https://modrinth.com/mod/fabric-api). Needs Minecraft 26.4, Fabric Loader 0.16 or later and Java 25. Nothing is needed on the client.

## Removing it

Stop the server and delete the jar. The world loads as plain vanilla: the Bookrooms dimension is skipped, and lit portals stay as harmless brown panels (`/kill @e[tag=bookrooms_portal]` clears them). Players who were inside are moved to the overworld.

## More

- [How it works](docs/how-it-works.md): generation, zones, loot rates and portal rules in detail.
- [Development](docs/development.md): building, the test server and the offline checker.

## Coming from Backrooms 0.8.0

The mod was called Backrooms until 0.9.0. Its dimension is now `bookrooms:bookrooms`, so the old maze is not carried over: it is regenerated. Lit overworld portals and their panels carry over by themselves. To keep the old maze instead, stop the server and move `world/dimensions/backrooms/backrooms` to `world/dimensions/bookrooms/bookrooms` before the first start.

## Licence

GPL-3.0-or-later. See [LICENSE](LICENSE).

The Minecraft textures in `showcase/textures/` (bookshelf, lantern, brown stained glass, block-breaking stages) belong to Mojang and are not covered by this licence.
