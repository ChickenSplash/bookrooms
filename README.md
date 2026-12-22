<p align="center"><img src="showcase/logo-512.png" width="128" height="128" alt="Bookrooms logo: a lantern in front of the paper portal swirl"></p>

# Bookrooms

A mod for Minecraft 26.4, 1.21.1 and 1.20.1, for Fabric, NeoForge and Forge, that adds the Bookrooms: an endless, dark library maze of bookshelves, five levels deep, lit by the odd hanging lantern.

**Vanilla plus.** Install it on the server and on every player's client. Apart from the portal block, everything is built from vanilla blocks, so a world stays vanilla if the mod is removed.

[![Watch the video: an Archivist at the end of a corridor of bookshelves, with the words "A new dimension"](showcase/video.webp)](https://www.youtube.com/watch?v=Zq9Tc1OKExg)

**[Watch the video on YouTube](https://www.youtube.com/watch?v=Zq9Tc1OKExg)** · **[See the website and screenshots](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/)** · **[Read the wiki](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/)**

![A lectern in a long corridor](showcase/shots/lectern.webp)

## Getting in

1. Build a frame of **bookshelves** round an opening 1 to 3 blocks wide and 2 to 3 high (corners optional), like a nether portal.
2. Place a **lantern** in the opening (plain, soul or, on 26.4, copper). It is used up and the opening fills with a portal.
3. Go through it as you would a nether portal.

Portals link by coordinates at **1:1**: a portal at x 1200, z -340 in the overworld leads to x 1200, z -340 in the Bookrooms (always level 3), and back. If there is no portal on the other side within 16 blocks, a matching one is built, as the nether does. Portals only work between the overworld and the Bookrooms.

Break a frame bookshelf or the portal itself to close it.

## Inside

- **Five levels** of bookshelf corridors in five zones, from the tight, dark Narrows to The Webs, hung with cobwebs and cave spider spawners. Stairs, spiral towers and big openings link the levels. The only light is the odd lantern: bring torches.
- **Things to find:** chests of books, lecterns, chiseled bookshelves and rare enchanting rooms. See [Loot](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/library-chests.html).
- **Flying books** nest in bookshelves and leave you alone, like bees, until you break a shelf near them. Claim them with a **book staff** and they follow you or guard your base. Craft your own from a book and the staff, enchant them like a sword and dress them in armour. See [Flying book](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/flying-book.html).
- **The Archivist** comes out of the shelves when you break them, and hunts everything it sees. See [Archivist](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/archivist.html).
- **Living lanterns:** some lanterns are monsters asleep. The **Chainwarden** drops from an iron one and drags you back on its chain; the **Marionette** hangs from a copper one, and hauls you up to the ceiling to throw you down; the **Soulwick** slips out of a soul lantern by itself and roams, through the bookshelves, unseen until it is close. See [Living lanterns](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/living-lanterns.html).
- **Five enchantments** found only in the library: Withering, Venom, Frostbite and, for flying books, Thick Pages and Fresh Ink. See [Enchantments](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/enchantments.html).
- **The book bed** (26.4) is the only bed that works in there: craft it from 3 books over 3 planks and use it to set your spawn inside. Anywhere else it explodes, as ordinary beds and respawn anchors do in the Bookrooms. See [Book bed](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/book-bed.html).
- **`/bookrooms`** tells you the level and zone you're in.

Everything else, with the figures, is on the **[wiki](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/)**.

## Install

New versions are for Minecraft 26.4. On 1.21.1 and 1.20.1 the newest is [0.20.0](https://github.com/ChickenSplash/bookrooms/releases/tag/v0.20.0), without what came after it (flying books as items, book armour, the book bed). Pick the jar for your Minecraft version and loader and put it in the `mods/` folder of the server and of every client.

| Minecraft | Fabric (with [Fabric API](https://modrinth.com/mod/fabric-api), Loader 0.16+) | NeoForge | Forge |
| --- | --- | --- | --- |
| 26.4 (Java 25) | `bookrooms-<version>+26.4-fabric.jar` | `bookrooms-<version>+26.4-neoforge.jar` | `bookrooms-<version>+26.4-forge.jar` (Forge 67+) |
| 1.21.1 (Java 21) | `bookrooms-<version>+1.21.1-fabric.jar` | `bookrooms-<version>+1.21.1-neoforge.jar` | `bookrooms-<version>+1.21.1-forge.jar` (Forge 52+) |
| 1.20.1 (Java 17) | `bookrooms-<version>+1.20.1-fabric.jar` | `bookrooms-<version>+1.20.1-neoforge.jar` (NeoForge 47.1) | `bookrooms-<version>+1.20.1-forge.jar` (Forge 47+) |

On 1.21.1 and 1.20.1, which have no copper lanterns, the library hangs plain lanterns where it would hang copper ones (the Marionettes are still there), and portals are lit with a plain or soul lantern. See [On Minecraft 1.21.1 and 1.20.1](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/#on-older-minecraft).

The newer features will come to the older versions together, later on.

## Removing it

Stop the server and delete the jar. The world loads as plain vanilla: the Bookrooms dimension is skipped, and lit portals turn to air, leaving empty bookshelf frames. Players who were inside are moved to the overworld. Book nests turn to air (about 1 bookshelf in 375 in the Bookrooms, and any you placed), and flying books in the air are dropped with a "Skipping Entity" line in the log. Book beds turn to air too, and with book staffs disappear from inventories.

## More

- [The wiki](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/wiki/): enchantments, mobs and loot, for players.
- [How it works](docs/how-it-works.md): how everything is built, in technical detail.
- [Development](docs/development.md): building, the test server and the offline checker.

## Licence

GPL-3.0-or-later. See [LICENSE](LICENSE).

The Minecraft textures in `showcase/textures/` (blocks, items, effects and block-breaking stages) belong to Mojang and are not covered by this licence.
