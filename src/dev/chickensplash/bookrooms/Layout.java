package dev.chickensplash.bookrooms;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The whole Bookrooms layout as plain Java (no Minecraft classes), so it can be checked offline.
 * Everything is worked out from the world seed, the same way every time.
 *
 * Height 32: bedrock at y 0 and 31, and five levels of 6 blocks each (floor, 4 rows of wall,
 * ceiling). Level L's floor is at y 1 + 6L.
 *
 * Each level is cut into square regions of {@link #REGION} blocks. A region has a zone (which
 * sets its character; The Webs also has cobwebs and cave spider spawners) and a corridor width of 1 to 4, i.e. a grid period of 2 to 5 (60 divides
 * by all of them, so the region borders are always wall lines). Each region is a perfect maze,
 * plus loops, rooms of several shapes, wall openings of several shapes, and gaps in its west and
 * north borders, so each level is one connected maze. Stairwells join the levels.
 */
final class Layout {
    static final int REGION = 60;
    static final int LEVELS = 5;
    static final int HEIGHT = 32;
    static final int TOP = HEIGHT - 1;

    // Block codes in a column. Stair codes are a base plus a direction (0 N, 1 E, 2 S, 3 W).
    static final byte AIR = 0, BEDROCK = 1, FLOOR = 2, WALL = 3, CEILING = 4, OAK_CEILING = 5,
        LANTERN = 11, SOUL_LANTERN = 12, COPPER_LANTERN = 13, EXPOSED_COPPER_LANTERN = 14,
        WEATHERED_COPPER_LANTERN = 15, OXIDIZED_COPPER_LANTERN = 16,
        OAK_STAIR = 20, BIRCH_STAIR = 24, SANDSTONE_STAIR = 28, BIRCH_STAIR_TOP = 32, SANDSTONE_STAIR_TOP = 36, CHISELED = 40,
        ENCHANTING_TABLE = 44, CHEST = 45, LECTERN = 49, STONE_FLOOR = 53, STONE_BRICK_STAIR = 54,
        STONE_BRICK_STAIR_TOP = 58, SANDSTONE_RAIL = 62, STONE_BRICK_RAIL = 63, OAK_STAIR_TOP = 64,
        BIRCH_SLAB = 68, BIRCH_SLAB_TOP = 69, COBWEB = 70, SPAWNER = 71, OAK_FENCE = 72, CHAIN = 73,
        // The living lanterns: the Chainwarden's, the Marionette's as a base plus how weathered its copper is (0 to 3), and the Soulwick's.
        CHAINWARDEN_LANTERN = 74, MARIONETTE_LANTERN = 75, SOULWICK_LANTERN = 79;
    static final int CODES = 80;

    /** Nothing in the way of walking: air, or a cobweb to push through. */
    static boolean isClear(byte b) {
        return b == AIR || b == COBWEB;
    }

    /** The Webs: at most one cave spider spawner per SPAWNER_GRID square per level, in its middle part, with this chance. */
    static final int SPAWNER_GRID = 16, SPAWNER_MARGIN = 3;
    static final double SPAWNER_CHANCE = 0.35;
    /** Cobwebs fill the blocks touching a spawner, and this share of the air out to WEB_REACH blocks from it. */
    static final int WEB_REACH = 3;
    static final double WEB_NEAR = 0.35;
    /** Scattered cobwebs in The Webs: the chance per air block touching two or more solid faces (walls or ceiling), or just one. */
    static final double WEB_CORNER = 0.08, WEB_EDGE = 0.015;

    /** Stone brick floor, stairs and railings (some of which the generator wears). */
    static boolean isStoneBrick(byte b) {
        return b == STONE_FLOOR || b == STONE_BRICK_RAIL || b >= STONE_BRICK_STAIR && b < STONE_BRICK_STAIR + 4
            || b >= STONE_BRICK_STAIR_TOP && b < STONE_BRICK_STAIR_TOP + 4;
    }

        static boolean isSlab(byte b) {
        return b == BIRCH_SLAB || b == BIRCH_SLAB_TOP;
    }

    static boolean isTopStair(byte b) {
        return b >= BIRCH_STAIR_TOP && b < BIRCH_STAIR_TOP + 8 || b >= STONE_BRICK_STAIR_TOP && b < STONE_BRICK_STAIR_TOP + 4
            || b >= OAK_STAIR_TOP && b < OAK_STAIR_TOP + 4;
    }

    static boolean isRail(byte b) {
        return b == SANDSTONE_RAIL || b == STONE_BRICK_RAIL;
    }

    /** Stone brick floor areas: each floor area (Voronoi over 4 x 4 regions) has a 1 in this chance per level. */
    static final int STONE_FLOOR_ONE_IN = 5;

    /** Enchanting rooms: each region has this chance per level of one. */
    static final int LIBRARY_ONE_IN = 3;
    /** Big openings: each region has this chance of one, through 1 to 4 floors, OPENING_MIN to OPENING_MAX across (railing included). */
    static final int OPENING_ONE_IN = 3, OPENING_MIN = 10, OPENING_MAX = 20;
    /**
     * Galleries: each region has this chance of one, 1 to 5 levels high, GALLERY_MIN to GALLERY_MAX
     * across inside its bookshelf wall (each side on its own), kept GALLERY_EDGE blocks inside the region
     * and placed before stairs and big openings, which keep GALLERY_CLEAR blocks away or are left out.
     */
    static final int GALLERY_ONE_IN = 4, GALLERY_MIN = 21, GALLERY_MAX = 45, GALLERY_EDGE = 6, GALLERY_CLEAR = 6;
    /** Clear floor round an opening's railing on both its levels, so the maze always leads to it. */
    static final int OPENING_WALK = 2;
    /** Chests and lecterns: a 2 in this chance per floor block in a corner (or dead end), or along one wall. */
    static final int CORNER_ONE_IN = 300, EDGE_ONE_IN = 1500;

    static boolean isLectern(byte b) {
        return b >= LECTERN && b < LECTERN + 4;
    }

    static boolean isChest(byte b) {
        return b >= CHEST && b < CHEST + 4;
    }

    /** Chiseled bookshelves: a wall column gets one (on a reachable row, facing a corridor) with this chance per level. */
    static final int CHISELED_ONE_IN = 120;

    static boolean isChiseled(byte b) {
        return b >= CHISELED && b < CHISELED + 4;
    }

    static boolean isLantern(byte b) {
        return b >= LANTERN && b <= OXIDIZED_COPPER_LANTERN || isLivingLantern(b);
    }

    /**
     * Living lanterns: 1 in this many iron lanterns is a Chainwarden asleep and 1 in this many copper ones a
     * Marionette, from the seed and the lantern's position.
     */
    static final int LIVING_LANTERN_ONE_IN = 10;
    /** And 1 in this many soul lanterns is a Soulwick: soul lanterns are rare (1 lantern in 10), and it is the one that roams. */
    static final int SOULWICK_ONE_IN = 4;

    static boolean isLivingLantern(byte b) {
        return b >= CHAINWARDEN_LANTERN && b <= SOULWICK_LANTERN;
    }

    /** The lantern that hangs at (x, y, z): the kind given, or the living lantern that looks the same. */
    private static byte living(long seed, int x, int y, int z, int kind) {
        int odds = kind == SOUL_LANTERN ? SOULWICK_ONE_IN : LIVING_LANTERN_ONE_IN;
        if (random(seed, x, z, y, 31).nextInt(odds) != 0) return (byte) kind;
        return (byte) (kind == LANTERN ? CHAINWARDEN_LANTERN : kind == SOUL_LANTERN ? SOULWICK_LANTERN : MARIONETTE_LANTERN + kind - COPPER_LANTERN);
    }

    static boolean isStair(byte b) {
        return (b >= OAK_STAIR && b < BIRCH_STAIR_TOP) || (b >= STONE_BRICK_STAIR && b < STONE_BRICK_STAIR + 4);
    }

    // Wall segment shapes and which of the 4 wall rows (bit 0 = bottom) stay solid.
    static final byte CLOSED = 0, FULL = 1, WINDOW = 2;
    private static final int[] SHAPE_MASK = {0b1111, 0b0000, 0b1001};

    /** Lanterns: at most one per LANTERN_GRID square, placed in its middle part so two are never closer than 5 blocks. */
    static final int LANTERN_GRID = 8, LANTERN_MARGIN = 2;


    enum Room { PLAIN, HALL, RING, CROSS, ELL }

    enum Zone {
        //            id                   title                width 1,2,3,4            loops rooms  plain,hall,ring,cross,ell        lower  oak   lantern
        STACKS("the_stacks", "The Stacks", new int[] {5, 45, 40, 10}, 0.06, 1, 3, new int[] {40, 15, 15, 15, 15}, 0.10, 0.12, 0.45),
        NARROWS("the_narrows", "The Narrows", new int[] {45, 40, 15, 0}, 0.02, 0, 1, new int[] {60, 0, 20, 10, 10}, 0.20, 0.12, 0.35),
        HALLS("the_halls", "The Halls", new int[] {0, 15, 40, 45}, 0.12, 2, 4, new int[] {20, 60, 10, 10, 0}, 0.05, 0.12, 0.60),
        READING_ROOMS("the_reading_rooms", "The Reading Rooms", new int[] {0, 40, 45, 15}, 0.08, 3, 6, new int[] {30, 10, 20, 20, 20}, 0.08, 0.20, 0.90),
        /** Like a mineshaft: tight, low and dark, hung with cobwebs round cave spider spawners. */
        WEBS("the_webs", "The Webs", new int[] {25, 50, 25, 0}, 0.10, 0, 1, new int[] {60, 0, 20, 10, 10}, 0.25, 0.45, 0.15);

        /** The Webs isn't rolled with the others: it comes in blobs laid over them (see {@link Layout#inWebs}). */
        static final int[] WEIGHTS = {40, 20, 20, 20};

        final String id, title;
        final int[] widths, rooms;
        final double loops, lower, oak, lantern;
        final int minRooms, maxRooms;

        /**
         * @param lower chance a patch of corridor has its ceiling 1 or 2 lower (doubled for 1-wide corridors)
         * @param oak chance a patch at normal height has an oak ceiling (lowered ones always do)
         * @param lantern chance each lantern square has a lantern
         */
        Zone(String id, String title, int[] widths, double loops, int minRooms, int maxRooms, int[] rooms,
                double lower, double oak, double lantern) {
            this.id = id;
            this.title = title;
            this.widths = widths;
            this.loops = loops;
            this.minRooms = minRooms;
            this.maxRooms = maxRooms;
            this.rooms = rooms;
            this.lower = lower;
            this.oak = oak;
            this.lantern = lantern;
        }
    }

    /** One region of one level. Cells are indexed [cx][cz]; each owns its west and north wall and its north-west pillar. */
    record Plan(Zone zone, int period, int cells, byte[][] west, byte[][] north, boolean[][] pillarOpen,
            boolean[][] solid, boolean[] westGap, boolean[] northGap, byte[][] lower, boolean[][] oak, boolean[][] room) {}

    /** What a block column on one level looks like: solid wall rows, how far the ceiling is lowered, and its material. */
    record Spot(int mask, int lower, boolean oak) {
        static final Spot OPEN = new Spot(0, 0, false);
        static final Spot SOLID = new Spot(0b1111, 0, false);
    }

    /** Kinds of stairs between levels. */
    static final int STAIRWELL = 0, CORRIDOR = 1, SPIRAL = 2;

    /**
     * Stairs from level {@code gap} up to {@code gap + 1}.
     * <ul>
     * <li>STAIRWELL: a 2-wide flight in its own open well, climbing from (x0, z0) towards {@code dir}
     *     (0 N, 1 E, 2 S, 3 W); {@code width} is 2.
     * <li>CORRIDOR: the same climb, filling a corridor of the lower level {@code width} wide (x0, z0 its
     *     first block across), and carrying on along the same line through the level above, whose
     *     corridors may be another width: {@code upper} is that level's cell size.
     * <li>SPIRAL: a square tower round a bookshelf pillar at (x0, z0), walled in bookshelves, with flights
     *     2 or 3 wide. {@code dir} turns it (the way the first flight climbs) and {@code width} is the
     *     flights' width, negative for one that winds the other way (see {@link #spiralBlocks}).
     * </ul>
     */
    record Stair(int gap, int x0, int z0, int dir, int kind, int width, int upper) {
        int u(int x, int z) {
            return switch (dir) { case 1 -> x - x0; case 3 -> x0 - x; case 2 -> z - z0; default -> z0 - z; };
        }
        int v(int x, int z) {
            return dir == 1 || dir == 3 ? z - z0 : x - x0;
        }
        /** A spiral's flights' width, and how far its bookshelf wall is from its pillar. */
        int flight() {
            return Math.abs(width);
        }
        int wall() {
            return flight() + 1;
        }
        /** Every column it touches, on either level. */
        boolean contains(int x, int z) {
            if (kind == SPIRAL) return Math.abs(x - x0) <= wall() + SPIRAL_WALK && Math.abs(z - z0) <= wall() + SPIRAL_WALK;
            int u = u(x, z), v = v(x, z);
            if (kind == CORRIDOR) return u >= -Math.max(width + 1, upper) - 1 && u <= Math.max(width + 1, upper) + 5 && v >= -1 && v <= width;
            return u >= -2 && u <= 7 && v >= -1 && v <= width;
        }

        /**
         * The columns cleared of maze walls on one level. A corridor flight keeps the corridor's own
         * walls and clears only its lane, far enough each way to pass the next cell wall into a cell the
         * maze still reaches (see {@link #blocks}).
         */
        boolean carves(int level, int x, int z) {
            if (kind != CORRIDOR) return contains(x, z);
            int u = u(x, z), v = v(x, z);
            if (v < 0 || v >= width) return false;
            return level == gap ? u >= -width - 2 && u <= 5 : u >= -upper && u <= upper + 5;
        }

        /**
         * For a corridor flight: whether the block at (x, z) on a level is one the maze must route round,
         * under the steps on the lower level (u 0 to 5) or, on the upper, over the hole and its rail (u 1
         * to 4, and a block either side, which is a cell wall when both levels have the same corridors).
         */
        boolean blocks(int level, int x, int z) {
            if (kind != CORRIDOR || (level != gap && level != gap + 1)) return false;
            int u = u(x, z), v = v(x, z);
            return level == gap ? v >= 0 && v < width && u >= 0 && u <= 5 : v >= -1 && v <= width && u >= 1 && u <= 4;
        }

        /** For a spiral: the column at an offset from the pillar in the tower's own terms (see {@link #spiralBlocks}), as a world x and z. */
        int[] spiralAt(int lx, int lz) {
            if (width < 0) lx = -lx;
            for (int i = 0; i < dir; i++) {
                int t = lx;
                lx = -lz;
                lz = t;
            }
            return new int[] {x0 + lx, z0 + lz};
        }

        /** For a spiral: a direction in the tower's own terms (0 N, 1 E, 2 S, 3 W) as a world direction. */
        int spiralDir(int d) {
            if (width < 0 && (d == 1 || d == 3)) d = 4 - d;
            return (d + dir) % 4;
        }
    }

    /** A spiral's tower stands in a clearing this wide all round it, on both levels. */
    static final int SPIRAL_WALK = 2;

    /** An enchanting room on one level: a table at (x0, z0) in a ring of bookshelves 2 blocks out, with two openings. */
    record Library(int level, int x0, int z0, boolean alongX) {
        boolean contains(int x, int z) {
            return Math.abs(x - x0) <= 3 && Math.abs(z - z0) <= 3;
        }
    }

    /**
     * A big opening from level {@code gap + span} down through {@code span} floors (1 to 4) into level
     * {@code gap}: a square {@code size} across from (x0, z0), whose outer ring is a wall railing on
     * every level above the bottom one and whose inside is open. Every level it spans is cleared
     * OPENING_WALK blocks round it.
     */
    record Opening(int gap, int span, int x0, int z0, int size) {
        int top() {
            return gap + span;
        }

        boolean spans(int level) {
            return level >= gap && level <= gap + span;
        }

        boolean contains(int x, int z) {
            return x >= x0 - OPENING_WALK && x < x0 + size + OPENING_WALK && z >= z0 - OPENING_WALK && z < z0 + size + OPENING_WALK;
        }

        boolean hole(int x, int z) {
            return x > x0 && x < x0 + size - 1 && z > z0 && z < z0 + size - 1;
        }

        boolean rail(int x, int z) {
            return x >= x0 && x < x0 + size && z >= z0 && z < z0 + size && !hole(x, z);
        }

        /** The ring one block outside the railing, where the ceiling below starts to slant up to the hole. */
        boolean edge(int x, int z) {
            return x >= x0 - 1 && x <= x0 + size && z >= z0 - 1 && z <= z0 + size && !rail(x, z) && !hole(x, z);
        }

        /**
         * Away from the hole (0 N, 1 E, 2 S, 3 W), for the railing or the ring outside it, judged against
         * that ring's own edges (corners face west or east; openingCorner turns them).
         */
        int out(int x, int z) {
            int ring = rail(x, z) ? 0 : 1;
            if (x == x0 - ring) return 3;
            if (x == x0 + size - 1 + ring) return 1;
            return z == z0 - ring ? 0 : 2;
        }
    }

    /**
     * A gallery: a room from level {@code gap} up through {@code span} more levels (0 to 4), its bookshelf
     * wall the outer ring of a {@code w} x {@code d} rectangle from (x0, z0), unbroken from its floor to
     * its ceiling. On every level above the bottom a balcony {@code balcony} blocks wide runs round
     * the inside: one layer of oak planks where the floor would be, edged with upside-down oak stairs
     * under an oak fence. The maze on each level routes round it, and a few of its corridors carry on
     * through a doorway in the wall ({@link Door}).
     */
    record Gallery(int gap, int span, int x0, int z0, int w, int d, int balcony) {
        int top() {
            return gap + span;
        }

        boolean spans(int level) {
            return level >= gap && level <= gap + span;
        }

        boolean contains(int x, int z) {
            return near(x, z, 0);
        }

        boolean near(int x, int z, int margin) {
            return x >= x0 - margin && x < x0 + w + margin && z >= z0 - margin && z < z0 + d + margin;
        }

        boolean inside(int x, int z) {
            return x > x0 && x < x0 + w - 1 && z > z0 && z < z0 + d - 1;
        }

        /** The middle, open from the bottom floor to the ceiling: the inside less the balconies. */
        boolean well(int x, int z) {
            return x > x0 + balcony && x < x0 + w - 1 - balcony && z > z0 + balcony && z < z0 + d - 1 - balcony;
        }

        /** A balcony's inner edge, next to the well: upside-down stairs under the fence. */
        boolean edge(int x, int z) {
            return !well(x, z) && x >= x0 + balcony && x <= x0 + w - 1 - balcony && z >= z0 + balcony && z <= z0 + d - 1 - balcony;
        }

        /** Away from the well (0 N, 1 E, 2 S, 3 W), for an edge block (corners face west or east; openingCorner turns them). */
        int out(int x, int z) {
            if (x == x0 + balcony) return 3;
            if (x == x0 + w - 1 - balcony) return 1;
            return z == z0 + balcony ? 0 : 2;
        }
    }

    /** A doorway on one level: the columns from x0, z0 to x1, z1 (inclusive), carved from a maze corridor through the gallery's wall. */
    record Door(int level, int x0, int z0, int x1, int z1) {
        boolean contains(int x, int z) {
            return x >= Math.min(x0, x1) && x <= Math.max(x0, x1) && z >= Math.min(z0, z1) && z <= Math.max(z0, z1);
        }
    }

    /** A gallery's doorways, and its lanterns on chains: each {x, z, y of the lantern}. */
    record GalleryParts(List<Door> doors, List<int[]> chains) {
        static final GalleryParts NONE = new GalleryParts(List.of(), List.of());
    }

    private Layout() {}

    static int floorY(int level) {
        return 1 + 6 * level;
    }

    static int levelOf(int y) {
        return Math.max(0, Math.min(LEVELS - 1, Math.floorDiv(y - 1, 6)));
    }

    // ---- Columns ----

    /** Block codes from y 0 to 31 at (x, z). */
    static byte[] column(long seed, int x, int z) {
        byte[] c = baseColumn(seed, x, z);
        for (int level = 0; level < LEVELS; level++) {
            int at = lanternAt(seed, Math.floorDiv(x, LANTERN_GRID), Math.floorDiv(z, LANTERN_GRID), level);
            if (at == NONE || unpackX(at) != (x & 0xFFF) || unpackZ(at) != (z & 0xFFF)) continue;
            int y = lanternY(c, level);
            c[y] = living(seed, x, y, z, unpackKind(at));
        }
        if (inFeature(seed, x, z)) return c;
        int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int level = 0; level < LEVELS; level++) {
            int[] s = spawnerAt(seed, Math.floorDiv(x, SPAWNER_GRID), Math.floorDiv(z, SPAWNER_GRID), level);
            if (s.length != 0 && s[0] == x && s[1] == z) c[floorY(level) + 1] = SPAWNER;
        }
        // Chests and lecterns (as rare as each other), tucked into corners or against a wall, in rooms
        // or corridors, facing the open side. Never where they'd block a 1-wide corridor: there only at dead ends.
        for (int level = 0; level < LEVELS; level++) {
            int y = floorY(level) + 1;
            int period = cellFloor(seed, x, z, level);
            if (period == 0 || c[y] != AIR || c[y + 1] != AIR) continue;
            boolean[] wall = new boolean[4];
            int walls = 0;
            for (int d = 0; d < 4; d++) {
                byte b = baseColumn(seed, x + sides[d][0], z + sides[d][1])[y];
                wall[d] = b != AIR;
                if (wall[d]) walls++;
            }
            if (walls == 0 || walls == 4 || (period == 2 && walls < 3)) continue;
            SplittableRandom r = random(seed, x, z, level, 12);
            int roll = r.nextInt(walls >= 2 ? CORNER_ONE_IN : EDGE_ONE_IN);
            if (roll > 1) continue;
            byte kind = roll == 0 ? CHEST : LECTERN;
            int start = r.nextInt(4);
            for (int i = 0; i < 4; i++) {
                int d = (start + i) % 4;
                if (!wall[d] && wall[(d + 2) % 4]) {
                    c[y] = (byte) (kind + d);
                    break;
                }
            }
        }
        for (int level = 0; level < LEVELS; level++) {
            SplittableRandom r = random(seed, x, z, level, 9);
            if (r.nextInt(CHISELED_ONE_IN) != 0) continue;
            int y = floorY(level) + 1 + r.nextInt(3);
            if (c[y] != WALL) continue;
            int start = r.nextInt(4);
            for (int i = 0; i < 4; i++) {
                int d = (start + i) % 4, nx = x + sides[d][0], nz = z + sides[d][1];
                if (inFeature(seed, nx, nz)) continue;
                if (baseColumn(seed, nx, nz)[y] == AIR) {
                    c[y] = (byte) (CHISELED + d);
                    break;
                }
            }
        }
        webs(seed, x, z, c, sides);
        return c;
    }

    /**
     * The Webs' cobwebs, into whatever air is left in the column: every block touching a spawner, a
     * good share of those a little further out, and a scattering elsewhere that favours corners and
     * ceilings (never out in the open).
     */
    private static void webs(long seed, int x, int z, byte[] c, int[][] sides) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        for (int level = 0; level < LEVELS; level++) {
            if (plan(seed, rx, rz, level).zone != Zone.WEBS) continue;
            int f = floorY(level);
            int[] s = spawnerNear(seed, x, z, level);
            int reach = s == null ? Integer.MAX_VALUE : Math.max(Math.abs(s[0] - x), Math.abs(s[1] - z));
            byte[][] beside = null;
            for (int y = f + 1; y <= f + 4; y++) {
                if (c[y] != AIR) continue;
                SplittableRandom r = random(seed, x, z, y, 21);
                double roll = r.nextDouble();
                if (reach <= 1 && y <= f + 2 || reach <= WEB_REACH && y <= f + 3 && roll < WEB_NEAR) {
                    c[y] = COBWEB;
                    continue;
                }
                if (roll >= WEB_CORNER) continue;
                if (beside == null) {
                    beside = new byte[4][];
                    for (int d = 0; d < 4; d++) beside[d] = baseColumn(seed, x + sides[d][0], z + sides[d][1]);
                }
                int touching = c[y + 1] != AIR && !isLantern(c[y + 1]) ? 1 : 0;
                for (byte[] b : beside) if (b[y] != AIR) touching++;
                if (touching >= 2 || touching == 1 && roll < WEB_EDGE) c[y] = COBWEB;
            }
        }
    }

    // ---- Spawners ----

    private static final int[] NO_SPAWNER = {};
    private static final ConcurrentHashMap<Key, int[]> SPAWNERS = new ConcurrentHashMap<>();

    /**
     * The cave spider spawner in one grid square on one level, as {x, z}, or an empty array. Only in
     * The Webs, on open floor with 3 clear blocks above it, outside stairs, enchanting rooms and big
     * openings, and never where it would block the way: in a 1-wide corridor only at a dead end.
     */
    private static int[] spawnerAt(long seed, int gx, int gz, int level) {
        if (SPAWNERS.size() > 65536) SPAWNERS.clear();
        return SPAWNERS.computeIfAbsent(new Key(seed, gx, gz, level), k -> {
            SplittableRandom r = random(seed, gx, gz, level, 20);
            if (r.nextDouble() >= SPAWNER_CHANCE) return NO_SPAWNER;
            int f = floorY(level), side = SPAWNER_GRID - 2 * SPAWNER_MARGIN, start = r.nextInt(side * side);
            for (int i = 0; i < side * side; i++) {
                int j = (start + i) % (side * side);
                int x = gx * SPAWNER_GRID + SPAWNER_MARGIN + j % side, z = gz * SPAWNER_GRID + SPAWNER_MARGIN + j / side;
                int period = cellFloor(seed, x, z, level);
                if (period == 0 || !webbed(seed, x, z, level)) continue;
                byte[] c = baseColumn(seed, x, z);
                if (c[f + 1] != AIR || c[f + 2] != AIR || c[f + 3] != AIR) continue;
                if (period == 2) {
                    int walls = 0;
                    for (int[] d : new int[][] {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) {
                        if (baseColumn(seed, x + d[0], z + d[1])[f + 1] != AIR) walls++;
                    }
                    if (walls < 3) continue;
                }
                return new int[] {x, z};
            }
            return NO_SPAWNER;
        });
    }

    /** Whether every column touching (x, z) takes cobwebs: in The Webs, and outside stairs, enchanting rooms and big openings. */
    private static boolean webbed(long seed, int x, int z, int level) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (inFeature(seed, x + dx, z + dz)) return false;
                if (plan(seed, Math.floorDiv(x + dx, REGION), Math.floorDiv(z + dz, REGION), level).zone != Zone.WEBS) return false;
            }
        }
        return true;
    }

    /** The spawner on this level within WEB_REACH blocks (each way) of (x, z), as {x, z}, or null. */
    private static int[] spawnerNear(long seed, int x, int z, int level) {
        for (int gx = Math.floorDiv(x - WEB_REACH, SPAWNER_GRID); gx <= Math.floorDiv(x + WEB_REACH, SPAWNER_GRID); gx++) {
            for (int gz = Math.floorDiv(z - WEB_REACH, SPAWNER_GRID); gz <= Math.floorDiv(z + WEB_REACH, SPAWNER_GRID); gz++) {
                int[] s = spawnerAt(seed, gx, gz, level);
                if (s.length != 0 && Math.abs(s[0] - x) <= WEB_REACH && Math.abs(s[1] - z) <= WEB_REACH) return s;
            }
        }
        return null;
    }

    /** A region's spawners, each as {level, x, z}. */
    static List<int[]> spawners(long seed, int rx, int rz) {
        List<int[]> out = new ArrayList<>();
        int g0 = Math.floorDiv(rx * REGION, SPAWNER_GRID), g1 = Math.floorDiv(rx * REGION + REGION - 1, SPAWNER_GRID);
        int h0 = Math.floorDiv(rz * REGION, SPAWNER_GRID), h1 = Math.floorDiv(rz * REGION + REGION - 1, SPAWNER_GRID);
        for (int level = 0; level < LEVELS; level++) {
            for (int gx = g0; gx <= g1; gx++) {
                for (int gz = h0; gz <= h1; gz++) {
                    int[] s = spawnerAt(seed, gx, gz, level);
                    if (s.length != 0 && Math.floorDiv(s[0], REGION) == rx && Math.floorDiv(s[1], REGION) == rz) out.add(new int[] {level, s[0], s[1]});
                }
            }
        }
        return out;
    }

    /** Everything but the random lanterns. */
    static byte[] baseColumn(long seed, int x, int z) {
        byte[] c = new byte[HEIGHT];
        c[0] = BEDROCK;
        c[TOP] = BEDROCK;
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        List<Stair> stairs = stairs(seed, rx, rz);
        List<Library> libraries = libraries(seed, rx, rz);
        List<Opening> openings = openings(seed, rx, rz);
        List<Gallery> galleries = galleries(seed, rx, rz);
        GalleryParts parts = galleryParts(seed, rx, rz);
        for (int level = 0; level < LEVELS; level++) {
            int f = floorY(level);
            Spot spot = carved(stairs, libraries, openings, galleries, parts, level, x, z) ? Spot.OPEN : spot(seed, x, z, level);
            c[f] = stoneFloor(seed, rx, rz, level) ? STONE_FLOOR : FLOOR;
            c[f + 5] = spot.oak ? OAK_CEILING : CEILING;
            // A lowered ceiling is oak, except where its side shows: there it is bookshelf, whatever is
            // beside it (a higher ceiling, or anything carved out of the maze: stairs, rooms, openings).
            int exposed = 0;
            if (spot.lower > 0) for (int[] d : SIDES) exposed |= openRows(seed, x + d[0], z + d[1], level);
            for (int r = 0; r < 4; r++) {
                byte b = (spot.mask >> r & 1) != 0 ? WALL : AIR;
                if (b == AIR && r >= 4 - spot.lower) b = (exposed >> r & 1) != 0 ? WALL : OAK_CEILING;
                c[f + 1 + r] = b;
            }
        }
        for (Stair s : stairs) {
            if (s.contains(x, z)) {
                if (s.kind == SPIRAL) spiralBlocks(c, s, x, z);
                else stairBlocks(c, s, x, z);
            }
        }
        for (Library l : libraries) {
            if (l.contains(x, z)) libraryBlocks(c, l, x, z);
        }
        for (Opening o : openings) {
            for (int level = o.gap + 1; level <= o.top(); level++) {
                int f = floorY(level);
                if (o.hole(x, z)) {
                    c[f - 1] = AIR;
                    c[f] = AIR;
                } else if (o.rail(x, z)) {
                    // The railing stands on an upside-down stair of the floor's own stone, with no ceiling under it.
                    boolean stone = c[f] == STONE_FLOOR;
                    c[f + 1] = stone ? STONE_BRICK_RAIL : SANDSTONE_RAIL;
                    c[f] = (byte) ((stone ? STONE_BRICK_STAIR_TOP : SANDSTONE_STAIR_TOP) + o.out(x, z));
                    c[f - 1] = AIR;
                } else if (o.edge(x, z)) {
                    // One block further out, the ceiling below ends in an upside-down stair of its own wood:
                    // together they slant the ceiling up to the hole in half steps.
                    c[f - 1] = (byte) ((c[f - 1] == OAK_CEILING ? OAK_STAIR_TOP : BIRCH_STAIR_TOP) + o.out(x, z));
                }
            }
        }
        for (Gallery g : galleries) {
            if (g.contains(x, z)) galleryBlocks(c, g, parts, seed, rx, rz, x, z);
        }
        return c;
    }

    private static void galleryBlocks(byte[] c, Gallery g, GalleryParts parts, long seed, int rx, int rz, int x, int z) {
        int bottom = floorY(g.gap), top = floorY(g.top());
        if (!g.inside(x, z)) {
            // The wall, through the floors between its levels too, so it shows no seams.
            for (int y = bottom + 1; y <= top + 4; y++) c[y] = WALL;
            for (Door d : parts.doors) {
                if (!d.contains(x, z)) continue;
                int f = floorY(d.level);
                for (int y = f + 1; y <= f + 4; y++) c[y] = AIR;
                c[f] = stoneFloor(seed, rx, rz, d.level) ? STONE_FLOOR : FLOOR;
            }
            return;
        }
        for (int y = bottom + 1; y <= top + 4; y++) c[y] = AIR;
        if (!g.well(x, z)) {
            for (int level = g.gap + 1; level <= g.top(); level++) {
                int f = floorY(level);
                if (g.edge(x, z)) {
                    c[f] = (byte) (OAK_STAIR_TOP + g.out(x, z));
                    c[f + 1] = OAK_FENCE;
                } else {
                    c[f] = OAK_CEILING;
                }
            }
        }
        for (int[] ch : parts.chains) {
            if (ch[0] != x || ch[1] != z) continue;
            c[ch[2]] = living(seed, x, ch[2], z, LANTERN);
            for (int y = ch[2] + 1; y <= top + 4; y++) c[y] = CHAIN;
        }
    }

    private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    /** The wall rows (bit 0 = bottom) left open at (x, z) on a level once the maze is carved, before anything is built in it. */
    private static int openRows(long seed, int x, int z, int level) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        if (carved(stairs(seed, rx, rz), libraries(seed, rx, rz), openings(seed, rx, rz), galleries(seed, rx, rz), galleryParts(seed, rx, rz),
                level, x, z)) return 0b1111;
        Spot s = spot(seed, x, z, level);
        return ~s.mask & ((1 << (4 - s.lower)) - 1);
    }

    /** Where a lantern would hang in this column on this level, or -1: under a ceiling, with at least 2 clear blocks below it. */
    static int lanternY(byte[] c, int level) {
        int f = floorY(level), air = 0;
        while (air < 4 && c[f + 1 + air] == AIR) air++;
        byte above = c[f + 1 + air];
        if (air < 3 || (above != CEILING && above != OAK_CEILING)) return -1;
        return f + air;
    }

    private static final int NONE = -1;
    private static final ConcurrentHashMap<Key, Integer> LANTERNS = new ConcurrentHashMap<>();

    /** The lantern in one grid square on one level, packed (x, z, kind), or NONE. */
    private static int lanternAt(long seed, int gx, int gz, int level) {
        if (LANTERNS.size() > 65536) LANTERNS.clear();
        return LANTERNS.computeIfAbsent(new Key(seed, gx, gz, level), k -> {
            SplittableRandom r = random(seed, gx, gz, level, 7);
            int x0 = gx * LANTERN_GRID, z0 = gz * LANTERN_GRID;
            Zone zone = zone(seed, Math.floorDiv(x0, REGION), Math.floorDiv(z0, REGION), level);
            if (r.nextDouble() >= zone.lantern) return NONE;
            // Plain 6 in 10, soul 2 in 10, copper 2 in 10.
            int roll = r.nextInt(10);
            int kind = roll < 6 ? LANTERN : roll < 8 ? SOUL_LANTERN : COPPER_LANTERN + r.nextInt(4);
            // Try the middle part of the square from a random start, so narrow corridors get one too.
            int side = LANTERN_GRID - 2 * LANTERN_MARGIN, start = r.nextInt(side * side);
            for (int i = 0; i < side * side; i++) {
                int j = (start + i) % (side * side);
                int x = x0 + LANTERN_MARGIN + j % side, z = z0 + LANTERN_MARGIN + j / side;
                if (noLantern(seed, x, z) || nearLibrary(seed, x, z)) continue;
                if (lanternY(baseColumn(seed, x, z), level) >= 0) return pack(x, z, kind);
            }
            return NONE;
        });
    }

    private static int pack(int x, int z, int kind) {
        // Only the low 12 bits of x and z: enough to tell positions apart within one grid square.
        return ((x & 0xFFF) << 20) | ((z & 0xFFF) << 8) | kind;
    }

    private static int unpackX(int packed) {
        return packed >>> 20;
    }

    private static int unpackZ(int packed) {
        return packed >>> 8 & 0xFFF;
    }

    private static int unpackKind(int packed) {
        return packed & 0xFF;
    }

    private static boolean carved(List<Stair> stairs, List<Library> libraries, List<Opening> openings, List<Gallery> galleries,
            GalleryParts parts, int level, int x, int z) {
        for (Gallery g : galleries) {
            if (g.spans(level) && g.contains(x, z)) return true;
        }
        for (Door d : parts.doors) {
            if (d.level == level && d.contains(x, z)) return true;
        }
        for (Library l : libraries) {
            if (l.level == level && l.contains(x, z)) return true;
        }
        for (Opening o : openings) {
            if (o.spans(level) && o.contains(x, z)) return true;
        }
        for (Stair s : stairs) {
            if ((level == s.gap || level == s.gap + 1) && s.carves(level, x, z)) return true;
        }
        return false;
    }

    /**
     * At a corner of a big opening's railing or of the ring outside it, or of a gallery's balcony edge: 1 for an inner-left stair,
     * 2 for inner-right, so only the quarter towards the hole is open; 0 anywhere else.
     */
    static int openingCorner(long seed, int x, int z) {
        for (Opening o : openings(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) {
            for (int ring = 0; ring <= 1; ring++) {
                int lo0 = o.x0 - ring, hi0 = o.x0 + o.size - 1 + ring, lo1 = o.z0 - ring, hi1 = o.z0 + o.size - 1 + ring;
                if ((x == lo0 || x == hi0) && (z == lo1 || z == hi1)) return (x == lo0) == (z == lo1) ? 2 : 1;
            }
        }
        for (Gallery g : galleries(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) {
            int lo0 = g.x0 + g.balcony, hi0 = g.x0 + g.w - 1 - g.balcony, lo1 = g.z0 + g.balcony, hi1 = g.z0 + g.d - 1 - g.balcony;
            if ((x == lo0 || x == hi0) && (z == lo1 || z == hi1)) return (x == lo0) == (z == lo1) ? 2 : 1;
        }
        return 0;
    }

    /** In a stairwell, an enchanting room, round a big opening or in a gallery (on any level): no random shelves or chests. */
    static boolean inFeature(long seed, int x, int z) {
        if (noLantern(seed, x, z)) return true;
        for (Opening o : openings(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) if (o.contains(x, z)) return true;
        for (Gallery g : galleries(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) if (g.contains(x, z)) return true;
        return false;
    }

    /** In a stairwell or an enchanting room: no random lanterns either (big openings keep theirs: they are rooms). */
    private static boolean noLantern(long seed, int x, int z) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        if (inAnyStair(stairs(seed, rx, rz), x, z)) return true;
        for (Library l : libraries(seed, rx, rz)) if (l.contains(x, z)) return true;
        return false;
    }

    /** Within 4 blocks (each way) of an enchanting room's centre, where its own lantern hangs. */
    private static boolean nearLibrary(long seed, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (Library l : libraries(seed, Math.floorDiv(x, REGION) + dx, Math.floorDiv(z, REGION) + dz)) {
                    if (Math.abs(x - l.x0) <= 4 && Math.abs(z - l.z0) <= 4) return true;
                }
            }
        }
        return false;
    }

    /** The grid period if (x, z) is open floor inside a maze cell (a room or a corridor, not in a wall line), else 0. */
    static int cellFloor(long seed, int x, int z, int level) {
        int lx = Math.floorMod(x, REGION), lz = Math.floorMod(z, REGION);
        Plan p = plan(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION), level);
        int cx = lx / p.period, cz = lz / p.period;
        return lx % p.period != 0 && lz % p.period != 0 && !p.solid[cx][cz] ? p.period : 0;
    }

    private static void libraryBlocks(byte[] c, Library l, int x, int z) {
        int dx = x - l.x0, dz = z - l.z0, f = floorY(l.level);
        boolean ring = Math.max(Math.abs(dx), Math.abs(dz)) == 2;
        boolean door = l.alongX ? (dz == 0 && Math.abs(dx) == 2) : (dx == 0 && Math.abs(dz) == 2);
        if (ring && !door) for (int y = f + 1; y <= f + 4; y++) c[y] = WALL;
        if (dx == 0 && dz == 0) {
            c[f + 1] = ENCHANTING_TABLE;
            c[f + 4] = LANTERN;
        }
    }

    private static final ConcurrentHashMap<Key, List<Library>> LIBRARIES = new ConcurrentHashMap<>();

    static List<Library> libraries(long seed, int rx, int rz) {
        if (LIBRARIES.size() > 4096) LIBRARIES.clear();
        return LIBRARIES.computeIfAbsent(new Key(seed, rx, rz, -2), k -> buildLibraries(seed, rx, rz));
    }

    /** Rare: a region has a 1 in LIBRARY_ONE_IN chance per level, placed clear of that level's stairs, big openings and galleries. */
    private static List<Library> buildLibraries(long seed, int rx, int rz) {
        List<Library> out = new ArrayList<>();
        List<Stair> stairs = stairs(seed, rx, rz);
        List<Opening> openings = openings(seed, rx, rz);
        List<Gallery> galleries = galleries(seed, rx, rz);
        for (int level = 0; level < LEVELS; level++) {
            SplittableRandom r = random(seed, rx, rz, level, 11);
            if (r.nextInt(LIBRARY_ONE_IN) != 0) continue;
            boolean alongX = r.nextBoolean();
            for (int attempt = 0; attempt < 4; attempt++) {
                int q = r.nextInt(4);
                int x0 = rx * REGION + q % 2 * 30 + 6 + r.nextInt(18), z0 = rz * REGION + q / 2 * 30 + 6 + r.nextInt(18);
                boolean clear = true;
                for (int x = x0 - 4; x <= x0 + 4 && clear; x++) {
                    for (int z = z0 - 4; z <= z0 + 4 && clear; z++) {
                        for (Stair s : stairs) {
                            if ((s.gap == level || s.gap + 1 == level) && s.contains(x, z)) clear = false;
                        }
                        for (Opening o : openings) {
                            if (o.spans(level) && o.contains(x, z)) clear = false;
                        }
                        for (Gallery g : galleries) {
                            if (g.spans(level) && g.near(x, z, GALLERY_CLEAR)) clear = false;
                        }
                    }
                }
                if (clear) {
                    out.add(new Library(level, x0, z0, alongX));
                    break;
                }
            }
        }
        return out;
    }

    private static boolean inAnyStair(List<Stair> stairs, int x, int z) {
        for (Stair s : stairs) if (s.contains(x, z)) return true;
        return false;
    }

    private static void stairBlocks(byte[] c, Stair s, int x, int z) {
        int u = s.u(x, z), v = s.v(x, z);
        int f = floorY(s.gap);
        boolean run = v >= 0 && v < s.width;
        // Six stairs climb the 6 blocks from one floor to the next; the last one sits in the upper floor.
        // Oak in the open, birch where the stairs pass the ceiling, and in the floor above whatever that floor is.
        boolean stone = c[f + 6] == STONE_FLOOR;
        if (run && u >= 0 && u <= 5) {
            for (int y = f + 1; y < f + 1 + u; y++) c[y] = WALL;
            int base = u == 5 ? (stone ? STONE_BRICK_STAIR : SANDSTONE_STAIR) : u == 4 ? BIRCH_STAIR : OAK_STAIR;
            c[f + 1 + u] = (byte) (base + s.dir);
        }
        // The ceiling ends over the stairs in an upside-down birch stair.
        // (over the first step, where it is clear of your head on the way up).
        if (run && u == 0) c[f + 5] = (byte) (BIRCH_STAIR_TOP + (s.dir + 2) % 4);
        if (run && u >= 1 && u <= 3) c[f + 5] = AIR;
        if (run && u >= 2 && u <= 4) c[f + 6] = AIR;
        // And the floor above ends in an upside-down stair of its own material, at the tip over the climb.
        if (run && u == 1) c[f + 6] = (byte) ((stone ? STONE_BRICK_STAIR_TOP : SANDSTONE_STAIR_TOP) + (s.dir + 2) % 4);
        // A one-block bookshelf rail round the hole on the level above.
        boolean rail = (u >= 1 && u <= 4 && (v == -1 || v == s.width)) || (u == 1 && run);
        if (rail && c[f + 7] == AIR) c[f + 7] = WALL;
    }

    /**
     * A spiral, in its own terms (north is the way the first flight climbs; {@link Stair#spiralAt} turns
     * and mirrors it into the world): a bookshelf pillar, a ring of flights and landings W wide round
     * it (W is 2 or 3), and a bookshelf wall round that, all from the lower floor to the upper ceiling.
     * <pre>
     *   # # # # # # #      S the way in, on the lower level (a doorway in the south wall)
     *   # b b 1 c c >      0 to 3 the flights: one stair up each, then a landing of bookshelves
     *   # b b 1 c c >      a (after flight 0, and again a turn higher), b, c, d
     *   # 0 0 # 2 2 #      flight 0 comes round again as the 5th step, through the ceiling, and flight 1
     *   # a a 3 d d #      as the 6th, in the upper floor, which lands on c: the upper floor, and
     *   # a a 3 d d #      > the way out, a doorway in the east wall
     *   # S S # # # #      (drawn for W = 2, with a the landing the way in opens on)
     * </pre>
     * So each turn climbs 4 blocks and leaves 3 of headroom, which every landing needs: a player stepping
     * up onto the next flight is half a block higher before they are out from under the landing's ceiling.
     * Under flight 1 to landing d is filled with bookshelves; flight 2 is closed in above on the upper
     * level, so the way out there is walled off from the stairwell's drop.
     */
    private static void spiralBlocks(byte[] c, Stair s, int x, int z) {
        int f = floorY(s.gap), w = s.flight(), wall = s.wall();
        // The world offset back into the tower's own terms.
        int lx = x - s.x0, lz = z - s.z0;
        for (int i = 0; i < s.dir; i++) {
            int t = lx;
            lx = lz;
            lz = -t;
        }
        if (s.width < 0) lx = -lx;
        int ring = Math.max(Math.abs(lx), Math.abs(lz));
        if (ring > wall) return;
        boolean stone = c[f + 6] == STONE_FLOOR;
        if (ring == 0 || ring == wall) {
            for (int y = f + 1; y <= f + 10; y++) c[y] = WALL;
            // The ways in and out: 3 high, as wide as the flights.
            if (lz == wall && lx <= -1 && lx >= -w) for (int y = f + 1; y <= f + 3; y++) c[y] = AIR;
            if (lx == wall && lz <= -1 && lz >= -w) {
                for (int y = f + 7; y <= f + 9; y++) c[y] = AIR;
                c[f + 6] = stone ? STONE_FLOOR : FLOOR;
            }
            return;
        }
        for (int y = f + 1; y <= f + 10; y++) c[y] = AIR;
        if (lz == 0 && lx < 0) {
            // Flight 0, and the 5th step above it (oak, as every step of the spiral).
            c[f + 1] = (byte) (OAK_STAIR + s.spiralDir(0));
            c[f + 5] = (byte) (OAK_STAIR + s.spiralDir(0));
        } else if (lx < 0 && lz < 0) {
            // Landing b, twice.
            c[f + 1] = WALL;
            c[f + 5] = WALL;
            if (lx == -1 && lz == -1) c[f + 10] = LANTERN;
        } else if (lx == 0 && lz < 0) {
            // Flight 1, and the 6th step above it, in the upper floor.
            c[f + 1] = WALL;
            c[f + 2] = (byte) (OAK_STAIR + s.spiralDir(1));
            c[f + 6] = (byte) ((stone ? STONE_BRICK_STAIR : SANDSTONE_STAIR) + s.spiralDir(1));
        } else if (lx > 0 && lz < 0) {
            // Landing c, and over it the upper floor, where the stairs come out.
            c[f + 1] = WALL;
            // (No ceiling under that floor: stepping up onto flight 2 from here takes 3 blocks of headroom, not 2.)
            c[f + 2] = WALL;
            c[f + 6] = stone ? STONE_FLOOR : FLOOR;
        } else if (lx > 0) {
            // Flight 2, closed in above, and landing d, open above (flight 3 climbs off it).
            c[f + 1] = WALL;
            c[f + 2] = WALL;
            c[f + 3] = lz == 0 ? (byte) (OAK_STAIR + s.spiralDir(2)) : WALL;
            if (lz == 0) for (int y = f + 6; y <= f + 10; y++) c[y] = WALL;
        } else if (lx == 0) {
            // Flight 3.
            c[f + 4] = (byte) (OAK_STAIR + s.spiralDir(3));
        } else {
            // Landing a, over the way in.
            c[f + 4] = WALL;
        }
    }

    /** Where a spiral is walked into on its lower level and out of on its upper: x, z, x, z (just inside each doorway). */
    static int[] spiralEnds(Stair s) {
        int[] in = s.spiralAt(-1, s.flight()), out = s.spiralAt(s.flight(), -1);
        return new int[] {in[0], in[1], out[0], out[1]};
    }

    // ---- Maze walls ----

    /** The wall rows and ceiling at (x, z) on a level. */
    static Spot spot(long seed, int x, int z, int level) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        int lx = Math.floorMod(x, REGION), lz = Math.floorMod(z, REGION);
        Plan p = plan(seed, rx, rz, level);
        int mx = lx % p.period, mz = lz % p.period, cx = lx / p.period, cz = lz / p.period;
        int mask;
        if (mx != 0 && mz != 0) {
            if (p.solid[cx][cz]) return Spot.SOLID;
            return new Spot(0, p.lower[cx][cz], p.oak[cx][cz]);
        }
        if (mx == 0 && mz != 0) mask = cx == 0 ? (p.westGap[lz] ? 0 : 0b1111) : SHAPE_MASK[p.west[cx][cz]];
        else if (mx != 0) mask = cz == 0 ? (p.northGap[lx] ? 0 : 0b1111) : SHAPE_MASK[p.north[cx][cz]];
        else mask = cx == 0 || cz == 0 || !p.pillarOpen[cx][cz] ? 0b1111 : 0;
        if (mask == 0b1111) return Spot.SOLID;
        // An opening takes the lower of the ceilings either side (where they differ, baseColumn makes the drop bookshelf).
        int[][] around = mx == 0 && mz == 0 ? new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}
            : mx == 0 ? new int[][] {{-1, 0}, {1, 0}} : new int[][] {{0, -1}, {0, 1}};
        int hi = 0;
        boolean oak = false;
        for (int[] d : around) {
            int ax = x + d[0], az = z + d[1];
            Plan q = plan(seed, Math.floorDiv(ax, REGION), Math.floorDiv(az, REGION), level);
            int qx = Math.floorMod(ax, REGION) / q.period, qz = Math.floorMod(az, REGION) / q.period;
            hi = Math.max(hi, q.lower[qx][qz]);
            oak |= q.oak[qx][qz];
        }
        return new Spot(mask, hi, oak);
    }

    private record Key(long seed, int a, int b, int c) {}

    private static final ConcurrentHashMap<Key, Plan> PLANS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Key, List<Stair>> STAIRS = new ConcurrentHashMap<>();

    static Plan plan(long seed, int rx, int rz, int level) {
        if (PLANS.size() > 4096) PLANS.clear();
        return PLANS.computeIfAbsent(new Key(seed, rx, rz, level), k -> buildPlan(seed, rx, rz, level));
    }

    /** Whether a region's floor on a level is stone bricks: areas a few hundred blocks across, independent of zones. */
    static boolean stoneFloor(long seed, int rx, int rz, int level) {
        int sx = Math.floorDiv(rx, 4), sz = Math.floorDiv(rz, 4);
        double best = Double.MAX_VALUE;
        boolean stone = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                SplittableRandom r = random(seed, sx + dx, sz + dz, level, 16);
                double px = (sx + dx) * 4 + r.nextDouble() * 4, pz = (sz + dz) * 4 + r.nextDouble() * 4;
                double d = sq(rx + 0.5 - px) + sq(rz + 0.5 - pz);
                if (d < best) {
                    best = d;
                    stone = r.nextInt(STONE_FLOOR_ONE_IN) == 0;
                }
            }
        }
        return stone;
    }

    /**
     * The Webs comes in irregular lumps through the levels. Each 4 x 4 block of regions has a 1 in
     * WEB_BLOB_ONE_IN chance of one: WEB_MIN_LOBES to WEB_MAX_LOBES overlapping rounded lobes, the
     * first anywhere in the block and on any level, each next one a step sideways (up to WEB_STEP
     * regions) and up or down (up to WEB_STEP_LEVELS levels) from the one before. A lobe is
     * WEB_MIN to WEB_MAX regions in radius and WEB_MIN_LEVELS to WEB_MAX_LEVELS levels tall each way,
     * so a lump may cover two floors or all five, and never the same patch on each.
     */
    static final int WEB_BLOB_ONE_IN = 2, WEB_MIN_LOBES = 2, WEB_MAX_LOBES = 4;
    static final double WEB_MIN = 0.75, WEB_MAX = 1.15, WEB_MIN_LEVELS = 0.7, WEB_MAX_LEVELS = 1.5, WEB_STEP = 1.0, WEB_STEP_LEVELS = 1.3;

    private static final double[][] NO_BLOB = {};
    private static final ConcurrentHashMap<Key, double[][]> BLOBS = new ConcurrentHashMap<>();

    /** The lobes of the lump in one 4 x 4 block of regions, each {x, z (in regions), level, radius, half height}, or none. */
    private static double[][] blob(long seed, int sx, int sz) {
        if (BLOBS.size() > 4096) BLOBS.clear();
        return BLOBS.computeIfAbsent(new Key(seed, sx, sz, -4), k -> {
            SplittableRandom r = random(seed, sx, sz, 0, 23);
            if (r.nextInt(WEB_BLOB_ONE_IN) != 0) return NO_BLOB;
            double[][] lobes = new double[WEB_MIN_LOBES + r.nextInt(WEB_MAX_LOBES - WEB_MIN_LOBES + 1)][];
            double x = sx * 4 + r.nextDouble() * 4, z = sz * 4 + r.nextDouble() * 4, y = r.nextDouble() * LEVELS;
            for (int i = 0; i < lobes.length; i++) {
                if (i > 0) {
                    x += (r.nextDouble() * 2 - 1) * WEB_STEP;
                    z += (r.nextDouble() * 2 - 1) * WEB_STEP;
                    // Stepping back inside the levels, so a lobe is never wasted above the top or below the bottom.
                    y = Math.max(0.5, Math.min(LEVELS - 0.5, y + (r.nextDouble() * 2 - 1) * WEB_STEP_LEVELS));
                }
                lobes[i] = new double[] {x, z, y, WEB_MIN + r.nextDouble() * (WEB_MAX - WEB_MIN),
                    WEB_MIN_LEVELS + r.nextDouble() * (WEB_MAX_LEVELS - WEB_MIN_LEVELS)};
            }
            return lobes;
        });
    }

    static boolean inWebs(long seed, int rx, int rz, int level) {
        int sx = Math.floorDiv(rx, 4), sz = Math.floorDiv(rz, 4);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (double[] l : blob(seed, sx + dx, sz + dz)) {
                    if ((sq(rx + 0.5 - l[0]) + sq(rz + 0.5 - l[1])) / sq(l[3]) + sq(level + 0.5 - l[2]) / sq(l[4]) < 1) return true;
                }
            }
        }
        return false;
    }

    static Zone zone(long seed, int rx, int rz, int level) {
        if (inWebs(seed, rx, rz, level)) return Zone.WEBS;
        // Voronoi over super-cells of 4 x 4 regions, so zones are a few hundred blocks across
        // and their edges always fall on region borders.
        int sx = Math.floorDiv(rx, 4), sz = Math.floorDiv(rz, 4);
        double best = Double.MAX_VALUE;
        Zone zone = Zone.STACKS;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                SplittableRandom r = random(seed, sx + dx, sz + dz, level, 1);
                double px = (sx + dx) * 4 + r.nextDouble() * 4, pz = (sz + dz) * 4 + r.nextDouble() * 4;
                double d = sq(rx + 0.5 - px) + sq(rz + 0.5 - pz);
                if (d < best) {
                    best = d;
                    zone = Zone.values()[pick(r, Zone.WEIGHTS)];
                }
            }
        }
        return zone;
    }

    static int period(long seed, int rx, int rz, int level) {
        return 2 + pick(random(seed, rx, rz, level, 2), zone(seed, rx, rz, level).widths);
    }

    private static Plan buildPlan(long seed, int rx, int rz, int level) {
        Zone zone = zone(seed, rx, rz, level);
        int period = period(seed, rx, rz, level);
        int n = REGION / period;
        SplittableRandom r = random(seed, rx, rz, level, 3);
        byte[][] west = new byte[n][n], north = new byte[n][n];
        boolean[][] pillarOpen = new boolean[n][n], solid = new boolean[n][n], room = new boolean[n][n];

        // Cells a corridor flight fills or hangs over: solid, and the maze is built round them.
        boolean[][] blocked = new boolean[n][n];
        boolean anyBlocked = false;
        for (Stair st : stairs(seed, rx, rz)) {
            if (st.kind != CORRIDOR || (st.gap != level && st.gap + 1 != level)) continue;
            for (int x = 0; x < n; x++) {
                for (int z = 0; z < n; z++) {
                    for (int i = 1; i < period && !blocked[x][z]; i++) {
                        for (int k = 1; k < period && !blocked[x][z]; k++) {
                            if (st.blocks(level, rx * REGION + x * period + i, rz * REGION + z * period + k)) blocked[x][z] = anyBlocked = true;
                        }
                    }
                }
            }
        }

        // Cells a gallery stands in: solid too, its doorways are carved through them afterwards.
        for (Gallery g : galleries(seed, rx, rz)) {
            if (!g.spans(level)) continue;
            for (int x = 0; x < n; x++) {
                for (int z = 0; z < n; z++) {
                    if (galleryCell(g, rx, rz, period, x, z)) blocked[x][z] = anyBlocked = true;
                }
            }
        }

        // Depth-first spanning tree: every cell reachable.
        boolean[][] seen = new boolean[n][n];
        for (int x = 0; x < n; x++) seen[x] = blocked[x].clone();
        ArrayDeque<int[]> stack = new ArrayDeque<>();
        int sx = r.nextInt(n), sz = r.nextInt(n);
        while (blocked[sx][sz]) {
            sx = r.nextInt(n);
            sz = r.nextInt(n);
        }
        seen[sx][sz] = true;
        stack.push(new int[] {sx, sz});
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int[] options = new int[4];
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            int k = 0;
            for (int i = 0; i < 4; i++) {
                int nx = c[0] + steps[i][0], nz = c[1] + steps[i][1];
                if (nx >= 0 && nz >= 0 && nx < n && nz < n && !seen[nx][nz]) options[k++] = i;
            }
            if (k == 0) {
                stack.pop();
                continue;
            }
            int i = options[r.nextInt(k)];
            int nx = c[0] + steps[i][0], nz = c[1] + steps[i][1];
            byte shape = FULL;
            if (nx != c[0]) west[Math.max(nx, c[0])][nz] = shape;
            else north[nx][Math.max(nz, c[1])] = shape;
            seen[nx][nz] = true;
            stack.push(new int[] {nx, nz});
        }

        // Loops: a few more openings, some of them windows you climb through.
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                if (x > 0 && west[x][z] == CLOSED && r.nextDouble() < zone.loops) west[x][z] = loopOpening(r);
                if (z > 0 && north[x][z] == CLOSED && r.nextDouble() < zone.loops) north[x][z] = loopOpening(r);
            }
        }

        // Rooms, kept off the region's edge cells so the border gaps always lead somewhere.
        int rooms = zone.minRooms + r.nextInt(zone.maxRooms - zone.minRooms + 1);
        for (int k = 0; k < rooms; k++) {
            Room kind = Room.values()[pick(r, zone.rooms)];
            int w = cellsFor(6 + r.nextInt(10), period, n), h = cellsFor(6 + r.nextInt(10), period, n);
            if (kind != Room.PLAIN && (w < 3 || h < 3)) kind = Room.PLAIN;
            int ox = 1 + r.nextInt(Math.max(1, n - 1 - w)), oz = 1 + r.nextInt(Math.max(1, n - 1 - h));
            if (ox + w > n - 1 || oz + h > n - 1) continue;
            switch (kind) {
                case PLAIN -> clear(west, north, pillarOpen, room, ox, oz, w, h, false);
                case HALL -> clear(west, north, pillarOpen, room, ox, oz, w, h, true);
                case RING -> {
                    clear(west, north, pillarOpen, room, ox, oz, w, h, false);
                    for (int x = ox + 1; x < ox + w - 1; x++) {
                        for (int z = oz + 1; z < oz + h - 1; z++) {
                            solid[x][z] = true;
                            if (x > ox + 1) west[x][z] = CLOSED;
                            if (z > oz + 1) north[x][z] = CLOSED;
                            if (x > ox + 1 && z > oz + 1) pillarOpen[x][z] = false;
                        }
                    }
                }
                case CROSS -> {
                    int t = Math.max(1, Math.min(w, h) / 3);
                    clear(west, north, pillarOpen, room, ox, oz + (h - t) / 2, w, t, false);
                    clear(west, north, pillarOpen, room, ox + (w - t) / 2, oz, t, h, false);
                }
                case ELL -> {
                    int t = Math.max(1, Math.min(w, h) / 2);
                    clear(west, north, pillarOpen, room, ox, oz, w, t, false);
                    clear(west, north, pillarOpen, room, ox, oz, t, h, false);
                }
            }
        }

        if (anyBlocked) {
            // Loops and rooms may have opened walls round them: close those again.
            for (int x = 0; x < n; x++) {
                for (int z = 0; z < n; z++) {
                    if (!blocked[x][z]) continue;
                    solid[x][z] = true;
                    room[x][z] = false;
                    west[x][z] = north[x][z] = CLOSED;
                    if (x + 1 < n) west[x + 1][z] = CLOSED;
                    if (z + 1 < n) north[x][z + 1] = CLOSED;
                    pillarOpen[x][z] = false;
                    if (x + 1 < n) pillarOpen[x + 1][z] = false;
                    if (z + 1 < n) pillarOpen[x][z + 1] = false;
                    if (x + 1 < n && z + 1 < n) pillarOpen[x + 1][z + 1] = false;
                }
            }
        }

        boolean[] westGap = gaps(seed, rx, rz, level, period, period(seed, rx - 1, rz, level), 4);
        boolean[] northGap = gaps(seed, rx, rz, level, period, period(seed, rx, rz - 1, level), 5);
        // Ceilings, by patches about 6 blocks across: sometimes lowered by 1 or 2 (always oak), sometimes oak.
        byte[][] lower = new byte[n][n];
        boolean[][] oak = new boolean[n][n];
        int patch = Math.max(1, Math.round(6f / period));
        double lowerChance = zone.lower * (period == 2 ? 2 : 1);
        for (int px = 0; px * patch < n; px++) {
            for (int pz = 0; pz * patch < n; pz++) {
                SplittableRandom pr = random(seed, rx * 64 + px, rz * 64 + pz, level, 8);
                byte d = pr.nextDouble() < lowerChance ? (byte) (pr.nextInt(10) < 6 ? 1 : 2) : 0;
                boolean o = d > 0 || pr.nextDouble() < zone.oak;
                for (int x = px * patch; x < Math.min(n, (px + 1) * patch); x++) {
                    for (int z = pz * patch; z < Math.min(n, (pz + 1) * patch); z++) {
                        lower[x][z] = d;
                        oak[x][z] = o;
                    }
                }
            }
        }
        return new Plan(zone, period, n, west, north, pillarOpen, solid, westGap, northGap, lower, oak, room);
    }

    private static int cellsFor(int blocks, int period, int n) {
        return Math.max(2, Math.min(n - 3, Math.round(blocks / (float) period)));
    }

    private static void clear(byte[][] west, byte[][] north, boolean[][] pillarOpen, boolean[][] room, int ox, int oz,
            int w, int h, boolean keepPillars) {
        for (int x = ox; x < ox + w; x++) {
            for (int z = oz; z < oz + h; z++) {
                room[x][z] = true;
                if (x > ox) west[x][z] = FULL;
                if (z > oz) north[x][z] = FULL;
                if (x > ox && z > oz && !keepPillars) pillarOpen[x][z] = true;
            }
        }
    }

    private static byte loopOpening(SplittableRandom r) {
        return r.nextInt(4) == 0 ? WINDOW : FULL;
    }

    /**
     * Two gaps in the border line at local 0 (west or north), each the overlap of a path cell on
     * this side's grid and one on the neighbour's, so both sides walk straight through.
     */
    private static boolean[] gaps(long seed, int rx, int rz, int level, int p, int q, int salt) {
        boolean[] open = new boolean[REGION];
        SplittableRandom r = random(seed, rx, rz, level, salt);
        for (int k = 0; k < 2; k++) {
            int at = 1;
            for (int tries = 0; tries < 30; tries++) {
                int t = 1 + r.nextInt(REGION - 2);
                if (t % p != 0 && t % q != 0) {
                    at = t;
                    break;
                }
            }
            int a0 = at / p * p + 1, a1 = at / p * p + p - 1;
            int b0 = at / q * q + 1, b1 = at / q * q + q - 1;
            for (int i = Math.max(a0, b0); i <= Math.min(a1, b1); i++) open[i] = true;
        }
        return open;
    }

    // ---- Stairwells ----

    /** The region's stairs (see {@link #buildStairs}). */
    static List<Stair> stairs(long seed, int rx, int rz) {
        if (STAIRS.size() > 4096) STAIRS.clear();
        return STAIRS.computeIfAbsent(new Key(seed, rx, rz, -1), k -> buildStairs(seed, rx, rz));
    }

    /**
     * Each gap between levels has stairs 2 times in 3, in its own quarter of the region: of 10, 2 are a
     * spiral, 7 a corridor flight and 1 a stairwell. None near a gallery on their levels.
     */
    private static List<Stair> buildStairs(long seed, int rx, int rz) {
        SplittableRandom r = random(seed, rx, rz, 0, 6);
        int[] quarter = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int j = r.nextInt(i + 1), t = quarter[i];
            quarter[i] = quarter[j];
            quarter[j] = t;
        }
        List<Stair> out = new ArrayList<>();
        for (int gap = 0; gap < LEVELS - 1; gap++) {
            boolean present = r.nextInt(3) != 0;
            int roll = r.nextInt(10), dir = r.nextInt(4);
            int qx = rx * REGION + quarter[gap] % 2 * 30, qz = rz * REGION + quarter[gap] / 2 * 30;
            if (!present) continue;
            if (roll < 2) {
                // Spiral: flights 2 or 3 wide, winding either way, its clearing inside the quarter.
                int w = 2 + r.nextInt(2), half = w + 1 + SPIRAL_WALK, room = 30 - 2 * half - 1;
                out.add(new Stair(gap, qx + half + 1 + r.nextInt(room), qz + half + 1 + r.nextInt(room), dir, SPIRAL, r.nextBoolean() ? w : -w, 0));
                continue;
            }
            if (roll < 9) {
                // Corridor flight: along a lane of the lower level's cells (open blocks 1 to p - 1 of a cell
                // across), its climb inside the quarter.
                int p = period(seed, rx, rz, gap), upper = period(seed, rx, rz, gap + 1);
                boolean alongX = dir == 1 || dir == 3;
                int across = alongX ? qz : qx, along = alongX ? qx : qz;
                int lo = Math.floorDiv(across + 1 + p - 1, p), hi = Math.floorDiv(across + 28 - (p - 1), p);
                int lane = lo + r.nextInt(Math.max(1, hi - lo + 1));
                boolean up = dir == 1 || dir == 2;
                int start = up ? along + 3 + r.nextInt(19) : along + 8 + r.nextInt(19);
                int laneStart = lane * p + 1;
                out.add(alongX ? new Stair(gap, start, laneStart, dir, CORRIDOR, p - 1, upper)
                    : new Stair(gap, laneStart, start, dir, CORRIDOR, p - 1, upper));
                continue;
            }
            boolean alongX = dir == 1 || dir == 3;
            int wx = alongX ? 10 : 4, wz = alongX ? 4 : 10;
            int bx = qx + 2 + r.nextInt(30 - 4 - wx + 1);
            int bz = qz + 2 + r.nextInt(30 - 4 - wz + 1);
            int x0, z0;
            switch (dir) {
                case 1 -> { x0 = bx + 2; z0 = bz + 1; }
                case 3 -> { x0 = bx + 7; z0 = bz + 1; }
                case 2 -> { x0 = bx + 1; z0 = bz + 2; }
                default -> { x0 = bx + 1; z0 = bz + 7; }
            }
            out.add(new Stair(gap, x0, z0, dir, STAIRWELL, 2, 0));
        }
        // A gallery comes first: stairs that would come within GALLERY_CLEAR of one on its levels are left out.
        List<Gallery> galleries = galleries(seed, rx, rz);
        out.removeIf(st -> nearGallery(galleries, st.gap, st.gap + 1, st::contains));
        return out;
    }

    /** Whether anything on levels lo to hi that {@code at} says covers a column comes within GALLERY_CLEAR of a gallery on those levels. */
    private static boolean nearGallery(List<Gallery> galleries, int lo, int hi, java.util.function.BiPredicate<Integer, Integer> at) {
        for (Gallery g : galleries) {
            if (g.gap > hi || g.top() < lo) continue;
            for (int x = g.x0 - GALLERY_CLEAR; x < g.x0 + g.w + GALLERY_CLEAR; x++) {
                for (int z = g.z0 - GALLERY_CLEAR; z < g.z0 + g.d + GALLERY_CLEAR; z++) {
                    if (at.test(x, z)) return true;
                }
            }
        }
        return false;
    }

    // ---- Big openings ----

    private static final ConcurrentHashMap<Key, List<Opening>> OPENINGS = new ConcurrentHashMap<>();

    static List<Opening> openings(long seed, int rx, int rz) {
        if (OPENINGS.size() > 4096) OPENINGS.clear();
        return OPENINGS.computeIfAbsent(new Key(seed, rx, rz, -3), k -> buildOpenings(seed, rx, rz));
    }

    /**
     * A region has a 1 in OPENING_ONE_IN chance of one big opening, through 1 to 4 floors (as likely
     * as each other), kept inside the region (clear of its border wall) and clear of the stairs and
     * galleries on the levels it spans.
     */
    private static List<Opening> buildOpenings(long seed, int rx, int rz) {
        SplittableRandom r = random(seed, rx, rz, 0, 17);
        if (r.nextInt(OPENING_ONE_IN) != 0) return List.of();
        int span = 1 + r.nextInt(LEVELS - 1), gap = r.nextInt(LEVELS - span);
        int size = OPENING_MIN + r.nextInt(OPENING_MAX - OPENING_MIN + 1);
        int edge = 1 + OPENING_WALK, room = REGION - 2 * edge - size + 1;
        List<Stair> stairs = stairs(seed, rx, rz);
        List<Gallery> galleries = galleries(seed, rx, rz);
        for (int attempt = 0; attempt < 8; attempt++) {
            Opening o = new Opening(gap, span, rx * REGION + edge + r.nextInt(room), rz * REGION + edge + r.nextInt(room), size);
            boolean clear = true;
            for (int x = o.x0 - OPENING_WALK - 1; x <= o.x0 + size + OPENING_WALK && clear; x++) {
                for (int z = o.z0 - OPENING_WALK - 1; z <= o.z0 + size + OPENING_WALK && clear; z++) {
                    for (Stair s : stairs) {
                        if (s.gap >= gap - 1 && s.gap <= gap + span && s.contains(x, z)) clear = false;
                    }
                }
            }
            if (clear && !nearGallery(galleries, o.gap, o.top(), o::contains)) return List.of(o);
        }
        return List.of();
    }

    // ---- Galleries ----

    private static final ConcurrentHashMap<Key, List<Gallery>> GALLERIES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Key, GalleryParts> GALLERY_PARTS = new ConcurrentHashMap<>();

    static List<Gallery> galleries(long seed, int rx, int rz) {
        if (GALLERIES.size() > 4096) GALLERIES.clear();
        return GALLERIES.computeIfAbsent(new Key(seed, rx, rz, -5), k -> buildGalleries(seed, rx, rz));
    }

    /** Whether a maze cell's open blocks (1 to period - 1 of it each way) touch a gallery's footprint. */
    private static boolean galleryCell(Gallery g, int rx, int rz, int period, int cx, int cz) {
        int x = rx * REGION + cx * period, z = rz * REGION + cz * period;
        return x + period - 1 >= g.x0 && x + 1 < g.x0 + g.w && z + period - 1 >= g.z0 && z + 1 < g.z0 + g.d;
    }

    /**
     * A region has a 1 in GALLERY_ONE_IN chance of a gallery, 1 to 5 levels high (as likely as each
     * other), kept inside the region. It is placed first: stairs and big openings on its levels keep
     * GALLERY_CLEAR blocks away from it, or are left out.
     */
    private static List<Gallery> buildGalleries(long seed, int rx, int rz) {
        SplittableRandom r = random(seed, rx, rz, 0, 24);
        if (r.nextInt(GALLERY_ONE_IN) != 0) return List.of();
        int span = r.nextInt(LEVELS), gap = r.nextInt(LEVELS - span);
        int iw = GALLERY_MIN + r.nextInt(GALLERY_MAX - GALLERY_MIN + 1), id = GALLERY_MIN + r.nextInt(GALLERY_MAX - GALLERY_MIN + 1);
        // Balconies 2 or 3 wide, leaving a well at least 3 across.
        int balcony = Math.min(iw, id) >= 9 && r.nextBoolean() ? 3 : 2;
        int w = iw + 2, d = id + 2;
        return List.of(new Gallery(gap, span, rx * REGION + GALLERY_EDGE + r.nextInt(REGION - 2 * GALLERY_EDGE - w + 1),
            rz * REGION + GALLERY_EDGE + r.nextInt(REGION - 2 * GALLERY_EDGE - d + 1), w, d, balcony));
    }

    static GalleryParts galleryParts(long seed, int rx, int rz) {
        if (GALLERY_PARTS.size() > 4096) GALLERY_PARTS.clear();
        return GALLERY_PARTS.computeIfAbsent(new Key(seed, rx, rz, -6), k -> {
            List<Gallery> gs = galleries(seed, rx, rz);
            return gs.isEmpty() ? GalleryParts.NONE : buildGalleryParts(seed, rx, rz, gs.get(0));
        });
    }

    /**
     * A gallery's doorways: on each of its levels, 2 to 4 of the maze's corridors that run into the
     * cells it stands in carry straight on, as wide as they are, through its wall (on different sides
     * where it can). And over the well of one more than a level high, a lantern or a few on chains from
     * the ceiling, hanging a little above a balcony.
     */
    private static GalleryParts buildGalleryParts(long seed, int rx, int rz, Gallery g) {
        List<Door> doors = new ArrayList<>();
        int[][] steps = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int level = g.gap; level <= g.top(); level++) {
            Plan p = plan(seed, rx, rz, level);
            int period = p.period, n = p.cells;
            List<Door> found = new ArrayList<>();
            List<Integer> sides = new ArrayList<>();
            for (int cx = 0; cx < n; cx++) {
                for (int cz = 0; cz < n; cz++) {
                    if (p.solid[cx][cz]) continue;
                    int x = rx * REGION + cx * period, z = rz * REGION + cz * period;
                    for (int dir = 0; dir < 4; dir++) {
                        int nx = cx + steps[dir][0], nz = cz + steps[dir][1];
                        if (nx < 0 || nz < 0 || nx >= n || nz >= n || !galleryCell(g, rx, rz, period, nx, nz)) continue;
                        // The corridor's open blocks across must meet the inside of the wall, not a corner.
                        Door door;
                        if (dir == 1 || dir == 3) {
                            if (z + 1 <= g.z0 || z + period - 1 >= g.z0 + g.d - 1) continue;
                            door = dir == 1 ? new Door(level, x + period, z + 1, g.x0, z + period - 1)
                                : new Door(level, x, z + 1, g.x0 + g.w - 1, z + period - 1);
                        } else {
                            if (x + 1 <= g.x0 || x + period - 1 >= g.x0 + g.w - 1) continue;
                            door = dir == 2 ? new Door(level, x + 1, z + period, x + period - 1, g.z0)
                                : new Door(level, x + 1, z, x + period - 1, g.z0 + g.d - 1);
                        }
                        found.add(door);
                        sides.add(dir);
                    }
                }
            }
            SplittableRandom r = random(seed, rx, rz, level, 25);
            for (int i = found.size() - 1; i > 0; i--) {
                int j = r.nextInt(i + 1);
                found.set(i, found.set(j, found.get(i)));
                sides.set(i, sides.set(j, sides.get(i)));
            }
            int want = 2 + r.nextInt(3), taken = 0;
            boolean[] used = new boolean[found.size()], side = new boolean[4];
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < found.size() && taken < want; i++) {
                    if (used[i] || pass == 0 && side[sides.get(i)]) continue;
                    used[i] = side[sides.get(i)] = true;
                    doors.add(found.get(i));
                    taken++;
                }
            }
        }
        List<int[]> chains = new ArrayList<>();
        if (g.span > 0) {
            SplittableRandom r = random(seed, rx, rz, 0, 26);
            int b = g.balcony, ww = g.w - 2 - 2 * b, wd = g.d - 2 - 2 * b;
            int count = Math.min(4, 1 + ww * wd / 100);
            for (int tries = 0; tries < 40 && chains.size() < count; tries++) {
                int x = g.x0 + 1 + b + r.nextInt(ww), z = g.z0 + 1 + b + r.nextInt(wd);
                boolean far = true;
                for (int[] ch : chains) if (sq(ch[0] - x) + sq(ch[1] - z) < 25) far = false;
                if (!far) continue;
                int level = g.gap + 1 + r.nextInt(g.span);
                chains.add(new int[] {x, z, floorY(level) + 2 + r.nextInt(2)});
            }
        }
        return new GalleryParts(doors, chains);
    }


    // ---- Randomness ----

    static SplittableRandom random(long seed, int a, int b, int c, int salt) {
        long h = seed;
        h = mix(h ^ (a * 0x9E3779B97F4A7C15L));
        h = mix(h ^ (b * 0xC2B2AE3D27D4EB4FL));
        h = mix(h ^ (c * 0x165667B19E3779F9L));
        h = mix(h ^ (salt * 0xD6E8FEB86659FD93L));
        return new SplittableRandom(h);
    }

    private static int pick(SplittableRandom r, int[] weights) {
        int total = 0;
        for (int w : weights) total += w;
        int roll = r.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    private static double sq(double d) {
        return d * d;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
