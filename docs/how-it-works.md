# How it works

The dimension is `bookrooms:bookrooms`, made by a custom chunk generator (`bookrooms:maze`) and biome source (`bookrooms:zones`). Everything it places is a vanilla block or entity, so a world loads without the mod (the dimension is then skipped as a missing data pack).

## Generation

- **Layout:** 32 high: bedrock at y 0 and 31, five levels of 6 blocks (sandstone floor at y 1 + 6L, 4 rows of bookshelf wall, birch plank ceiling). All in `Layout.java` (plain Java, no Minecraft classes, so it can be checked offline).
- **Maze:** each level is cut into 60 × 60 regions. Each region has a corridor width of 1 to 4 (2 and 3 most common) and is a perfect maze plus loops, rooms (plain, pillared hall, ring round a solid core, cross, L) and openings (full gaps, and on loops sometimes a window to climb through). Two gaps per region border line up with both sides' grids, so each level is one connected maze.
- **Zones:** groups of regions, a few hundred blocks across, chosen per level: The Stacks, The Narrows (tight, dark, few rooms), The Halls (wide, pillared), The Reading Rooms (many rooms). Each is a real biome (`bookrooms:the_stacks` etc.), so `/locate biome` and `/execute if biome` work. `/bookrooms` (any player) says level, zone and corridor width.
- **Floors:** sandstone, except stone brick areas (about 1 in 5, a few hundred blocks across, chosen per level independently of zones). Stairwells use stone brick stairs and trim where the floor above is stone brick. `/bookrooms` names the floor.
- **Ceilings:** patches about 6 blocks across are sometimes lowered by 1 or 2 (always oak planks, more often in 1-wide corridors; per-zone `lower`), with a bookshelf drop where two heights meet. Other patches sometimes get an oak ceiling at normal height (`oak`).
- **Stairwells:** each region has even odds of a stairwell for each pair of levels, in its own quarter of the region. Oak stairs, then a birch stair through the ceiling layer and a sandstone stair in the floor above; an upside-down birch stair trims the ceiling edge and an upside-down sandstone stair the floor edge above. A one-block bookshelf rail round the hole on the level above.
- **Chiseled bookshelves:** a wall column has a 1 in 120 chance per level of one, on a reachable row, facing a corridor, with 1 to 6 books in random slots. 1 in 3 is enchanted with the stronghold library roll (level 30, `#minecraft:on_random_loot`, so Mending and curses can appear), rolled at generation.
- **Chests and lecterns:** equally rare, in corners (1 in 300 per qualifying floor block each) or along a wall (1 in 1500), in rooms or corridors, facing the open side. In 1-wide corridors only at dead ends, so they never block the way. Chests use the vanilla loot table `minecraft:chests/stronghold_library` (rolled when first opened); lecterns hold a written book of made-up words (`Gibberish.java`).
- **Enchanting rooms:** each region has a 1 in 3 chance per level of one: an enchanting table under a lantern, in a ring of bookshelves 2 blocks out (28, more than the 15 for level 30), with two opposite openings.
- **Light:** none by default (`ambient_light` 0). Hanging lanterns, with occasional soul lanterns and copper lanterns (all four ageing stages). At most one per 8 × 8 square, in its middle 4 × 4, so two are never closer than 5 blocks; the chance per square is per zone (`lantern`). Never where it would leave less than 2 clear blocks below.
- **Endermen:** every 10 s, a 1 in 6 chance per player of one appearing 12 to 28 blocks away on the player's level, while fewer than 2 are within 48 blocks. Not in peaceful. No other mobs spawn.
- **Checked:** offline checker (`tools/check.sh`: map, reachability, lantern spacing and headroom, ceiling stats; all 5 levels fully reachable from an open spot near 0, 0), fake player through the portal and up and down a stairwell, in-game blocks match `Layout`, enderman spawned, world loads clean without the mod.
- **Changing the generator** changes only chunks not yet generated. For a clean result, move `world/dimensions/bookrooms/` out of the world with the server stopped (players inside then land at the same coordinates in the new layout).
- Beds and anchors don't set spawn inside.

## Portals

- **Frame:** bookshelves round an opening 1 to 3 wide and 2 to 3 high, facing either way; corners optional.
- **Lighting:** place any lantern (plain, soul or copper) in the opening, in the overworld or the Bookrooms only. The lantern is used up and the opening fills with `bookrooms:portal`, a subclass of the nether portal block: same model shape, sound, 4-second wait and screen wobble, but its own texture (an old-paper swirl drawn by `tools/portal.mjs`), paper-coloured dust instead of purple sparks, and no zombified piglins. The swirl drawn over the screen while waiting, and behind the loading screen after going through, is ours too: three small client mixins (`client/`) swap the nether portal's sprite for ours after a Bookrooms portal, and give trips to and from the Bookrooms the portal loading screen, which the game otherwise keeps for the nether.
- **Closing:** a portal block turns to air as soon as a neighbour in its plane is neither a bookshelf nor portal, so breaking a frame bookshelf or one portal block closes the whole portal through block updates.
- **Going through:** vanilla's portal handling (the `Portal` interface): exactly as a nether portal, including creative and cooldown rules. The block only supplies the destination: the middle of the other portal, keeping motion and heading.
- **Linking (1:1, like the nether at 1:8):** the other side's portal nearest the same x and z within 16 blocks, the highest one if several are equally near. If there is none, a matching portal of the same size is built:
  - **In the Bookrooms:** at the same x and z on level 3, carving out whatever maze is there.
  - **In the overworld:** the nearest spot within 16 blocks with sturdy dry ground and room, flush with the ground; otherwise at the same x and z on a small bookshelf platform.
- **Known portals** are listed in `bookrooms-portals.txt` in the world folder (one line each: dimension x y z width height axis), added when lit, built or used; entries are dropped when a portal is found broken.
- No hub since 0.8.0: the area round 0, 0 is plain maze.
- Without the mod the portal blocks load as air. Portals from before 0.10.0 (brown `block_display` panels) are not carried over: remove them with `kill @e[type=block_display,tag=bookrooms_portal]`.
- **Checks:** a placed lantern triggers one frame search (largest first) at the end of the tick. Nothing else runs on a timer: closing is block updates and travel is vanilla's.

## Sounds

- Set in the dimension type (`minecraft:audio/ambient_sounds`), so the client plays them: the basalt deltas loop as a constant rumble, a book page turn as the random addition (`tick_chance` 0.0015, about every 33 seconds) and the cave mood sound. All vanilla sound events for now.
