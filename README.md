<p align="center"><img src="showcase/logo-512.png" width="128" height="128" alt="Bookrooms logo: a lantern in front of the paper portal swirl"></p>

# Bookrooms

A mod for Minecraft 26.4, for Fabric, NeoForge and Forge, that adds the Bookrooms: an endless, dark library maze of bookshelves, five levels deep, lit by the odd hanging lantern.

**Vanilla plus.** Install it on the server and on every player's client. Apart from the portal block, everything is built from vanilla blocks, so a world stays vanilla if the mod is removed.

[![Watch the trailer: the Archivist rearing up among flying books, with the words "Don't break the shelves"](showcase/trailer.webp)](https://www.youtube.com/watch?v=v54zYLFuDqY)

**[Watch the trailer on YouTube](https://www.youtube.com/watch?v=v54zYLFuDqY)** · **[See the website and screenshots](https://minecraft-mods.chickensplash.dpdns.org/bookrooms/)**

![A lectern in a long corridor](showcase/shots/lectern.webp)

## Getting in

1. Build a frame of **bookshelves** round an opening 1 to 3 blocks wide and 2 to 3 high (corners optional), like a nether portal.
2. Place a **lantern** in the opening (plain, soul or copper). It is used up and the opening fills with a portal.
3. Go through it as you would a nether portal.

Portals link by coordinates at **1:1**: a portal at x 1200, z -340 in the overworld leads to x 1200, z -340 in the Bookrooms (always level 3), and back. If there is no portal on the other side within 16 blocks, a matching one is built, as the nether does. Portals only work between the overworld and the Bookrooms.

Break a frame bookshelf or the portal itself to close it.

## Inside

- **Five levels**, stacked, with stairs and openings between them.
- **Five zones:** The Stacks, The Narrows (tight and dark), The Halls (wide and pillared), The Reading Rooms (many rooms, well lit) and The Webs (low, dark and hung with cobwebs, with cave spider spawners buried in them, like an abandoned mineshaft). Corridors run 1 to 4 wide.
- **Floors** of sandstone, with whole areas of stone bricks. Ceilings sometimes drop by a block or two.
- **Light** only from hanging lanterns, soul lanterns and copper lanterns. Bring torches.
- **Things to find:** chests of books, enchanted books, paper and written books of nonsense (and, rarely, a book with one of the library's own enchantments, below), lecterns holding books of nonsense, chiseled bookshelves with (sometimes enchanted) books, and rare enchanting rooms ringed with bookshelves.
- **Stairs** of three kinds: mostly stairs that carry a corridor of any width up to the next level, spiral staircases 2 or 3 wide in their own bookshelf towers, and the odd stairwell. Beds explode, as in the Nether and the End.
- **Big openings** in the floor, 10 to 20 blocks across with a wall railing and a slanted ceiling edge, dropping through 1 to 4 floors.
- **Flying books** live in **book nests**: bookshelves that look like any other, each holding up to 6 books. They are neutral, as bees are. Now and then one comes out, wanders nearby and flies back in, or moves into another bookshelf, which becomes a nest. Break a bookshelf within 8 blocks of a nest or a flying book, or hit a book, and every book and nest in range comes after you (never in creative), until you get 24 blocks away or out of their reach. Break a nest with Silk Touch to take it with its books. They drop paper, and sometimes a book.
- **The Archivist** guards the shelves: a tall, hunched figure in a robe of pages with a closed book for a face. Each of the library's own bookshelves broken, by anyone and by any means, has a chance of bringing one out of another shelf a few blocks away, on your side of the wall (shelves you placed yourself don't count). It kills everything it sees except other Archivists, flying books, endermen, creepers and bats, and it crawls through 2-block gaps after you. It goes for the nearest thing it sees, player or mob, and once it has seen you it knows where you are within 32 blocks. Now and then in a fight it calls the flying books: the bookshelves nearest its prey become nests, and every book around comes out after them. When it can't get to its prey, it walks into a shelf and comes out of the one nearest them a few seconds later. It reaches the top row of a wall, and puts out fires in the library by hand. With nothing left to do for 30 seconds it walks back into a shelf. It has 60 health, hits for 8 and drops a randomly enchanted book.
- **The library's own enchantments**, found only on books in its chests and from librarians who learnt their trade here: **Withering** (wither), **Venom** (poison) and **Frostbite** (freezes what you hit, as powder snow does: slowed, shivering and hurt by the cold). Each is made to match Fire Aspect: for swords, spears and maces (not axes), two levels, and about the same damage over a few seconds (3 at level I, 7 at level II; Frostbite 3 and 6, and it slows). A weapon takes only one of the three, and not with Fire Aspect.
- **Awakening**, a fourth, found the same way: it cannot be put on anything. Use the enchanted book itself on a block, as you would a spawn egg, and it comes to life as a flying book (the book is used up).
- **Librarians:** a villager that becomes a librarian, or gains a level, while inside the Bookrooms offers the library's enchantments in place of the usual enchanted books. Its other trades, prices and everything else are as ever, and trades it already has never change.
- **Bats** flutter about in the dark, as they do in caves, and **endermen** turn up now and then. Nothing else spawns.
- **Sounds:** a deep rumble all the time, the odd page turning and cave noises.
- **`/bookrooms`** tells you the level, zone, corridor width and floor where you stand. Operators can use **`/bookrooms find opening`** (or `stairs`, `corridor`, `spiral`, `enchanting`, `spawner`) for a clickable teleport to the nearest one, and **`/bookrooms find nest`** for the nearest book nest.

## Install

Each release has three jars: pick the one for your loader and put it in the `mods/` folder of the server and of every client.

- **Fabric:** `bookrooms-fabric-<version>.jar`, next to [Fabric API](https://modrinth.com/mod/fabric-api). Fabric Loader 0.16 or later.
- **NeoForge:** `bookrooms-neoforge-<version>.jar`. Nothing else needed.
- **Forge:** `bookrooms-forge-<version>.jar`. Nothing else needed. Forge 67 or later.

Needs Minecraft 26.4 and Java 25.

## Removing it

Stop the server and delete the jar. The world loads as plain vanilla: the Bookrooms dimension is skipped, and lit portals turn to air, leaving empty bookshelf frames. Players who were inside are moved to the overworld. Book nests turn to air (about 1 bookshelf in 450 in the Bookrooms, and any you placed), and flying books in the air are dropped with a "Skipping Entity" line in the log.

## More

- [How it works](docs/how-it-works.md): generation, zones, loot rates and portal rules in detail.
- [Development](docs/development.md): building, the test server and the offline checker.

## Licence

GPL-3.0-or-later. See [LICENSE](LICENSE).

The Minecraft textures in `showcase/textures/` (bookshelf, lantern, block-breaking stages) belong to Mojang and are not covered by this licence.
