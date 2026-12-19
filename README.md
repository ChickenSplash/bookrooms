<p align="center"><img src="showcase/logo-512.png" width="128" height="128" alt="Bookrooms logo: a lantern in front of the paper portal swirl"></p>

# Bookrooms

A mod for Minecraft 26.4, for Fabric, NeoForge and Forge, that adds the Bookrooms: an endless, dark library maze of bookshelves, five levels deep, lit by the odd hanging lantern.

**Vanilla plus.** Install it on the server and on every player's client. Apart from the portal block, everything is built from vanilla blocks, so a world stays vanilla if the mod is removed.

[![Watch the trailer: the Archivist rearing up among flying books, with the words "Don't break the shelves"](showcase/trailer.webp)](https://www.youtube.com/watch?v=v54zYLFuDqY)

**[Watch the trailer on YouTube](https://www.youtube.com/watch?v=v54zYLFuDqY)** · **[See the website and screenshots](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/)** · **[Read the wiki](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/)**

![A lectern in a long corridor](showcase/shots/lectern.webp)

## Getting in

1. Build a frame of **bookshelves** round an opening 1 to 3 blocks wide and 2 to 3 high (corners optional), like a nether portal.
2. Place a **lantern** in the opening (plain, soul or copper). It is used up and the opening fills with a portal.
3. Go through it as you would a nether portal.

Portals link by coordinates at **1:1**: a portal at x 1200, z -340 in the overworld leads to x 1200, z -340 in the Bookrooms (always level 3), and back. If there is no portal on the other side within 16 blocks, a matching one is built, as the nether does. Portals only work between the overworld and the Bookrooms.

Break a frame bookshelf or the portal itself to close it.

## Inside

- **Five levels** of bookshelf corridors in five zones, from the tight, dark Narrows to The Webs, hung with cobwebs and cave spider spawners. Stairs, spiral towers and big openings link the levels. The only light is the odd lantern: bring torches.
- **Things to find:** chests of books, lecterns, chiseled bookshelves and rare enchanting rooms. See [Loot](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/library-chests.html).
- **Flying books** nest in bookshelves and leave you alone, like bees, until you break a shelf near them. Claim them with a **book staff** and they follow you, guard your base or stay home. See [Flying book](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/flying-book.html).
- **The Archivist** comes out of the shelves when you break them, and hunts everything it sees. See [Archivist](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/archivist.html).
- **Living lanterns:** some lanterns are monsters asleep. The **Chainwarden** drops from an iron one and drags you back on its chain; the **Marionette** hangs from a copper one, and hauls you up to the ceiling to throw you down; the **Soulwick** slips out of a soul lantern by itself and roams, through the bookshelves, unseen until it is close. See [Living lanterns](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/living-lanterns.html).
- **Four enchantments** found only in the library: Withering, Venom, Frostbite and Awakening. See [Enchantments](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/enchantments.html).
- **`/bookrooms`** tells you the level and zone you're in.

Everything else, with the figures, is on the **[wiki](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/)**.

## Install

Each release has three jars: pick the one for your loader and put it in the `mods/` folder of the server and of every client.

- **Fabric:** `bookrooms-fabric-<version>.jar`, next to [Fabric API](https://modrinth.com/mod/fabric-api). Fabric Loader 0.16 or later.
- **NeoForge:** `bookrooms-neoforge-<version>.jar`. Nothing else needed.
- **Forge:** `bookrooms-forge-<version>.jar`. Nothing else needed. Forge 67 or later.

Needs Minecraft 26.4 and Java 25.

## Removing it

Stop the server and delete the jar. The world loads as plain vanilla: the Bookrooms dimension is skipped, and lit portals turn to air, leaving empty bookshelf frames. Players who were inside are moved to the overworld. Book nests turn to air (about 1 bookshelf in 375 in the Bookrooms, and any you placed), and flying books in the air are dropped with a "Skipping Entity" line in the log. Book staffs disappear from inventories.

## More

- [The wiki](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/): enchantments, mobs and loot, for players.
- [How it works](docs/how-it-works.md): how everything is built, in technical detail.
- [Development](docs/development.md): building, the test server and the offline checker.

## Licence

GPL-3.0-or-later. See [LICENSE](LICENSE).

The Minecraft textures in `showcase/textures/` (blocks, items, effects and block-breaking stages) belong to Mojang and are not covered by this licence.
