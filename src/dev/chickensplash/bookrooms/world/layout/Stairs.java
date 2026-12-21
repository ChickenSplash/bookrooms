package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Codes.AIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.BIRCH_STAIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.BIRCH_STAIR_TOP;
import static dev.chickensplash.bookrooms.world.layout.Codes.FLOOR;
import dev.chickensplash.bookrooms.world.layout.Galleries.Gallery;
import dev.chickensplash.bookrooms.world.layout.Seeded.Key;
import static dev.chickensplash.bookrooms.world.layout.Codes.LANTERN;
import static dev.chickensplash.bookrooms.world.layout.Layout.LEVELS;
import static dev.chickensplash.bookrooms.world.layout.Codes.OAK_STAIR;
import static dev.chickensplash.bookrooms.world.layout.Layout.REGION;
import static dev.chickensplash.bookrooms.world.layout.Codes.SANDSTONE_STAIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.SANDSTONE_STAIR_TOP;
import static dev.chickensplash.bookrooms.world.layout.Codes.STONE_BRICK_STAIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.STONE_BRICK_STAIR_TOP;
import static dev.chickensplash.bookrooms.world.layout.Codes.STONE_FLOOR;
import static dev.chickensplash.bookrooms.world.layout.Codes.WALL;
import static dev.chickensplash.bookrooms.world.layout.Layout.floorY;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleries;
import static dev.chickensplash.bookrooms.world.layout.Galleries.nearGallery;
import static dev.chickensplash.bookrooms.world.layout.Zones.period;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/** The stairs between levels: stairwells, corridor flights and spirals. */
public final class Stairs {
    private Stairs() {}

    /** Kinds of stairs between levels. */
    public static final int STAIRWELL = 0, CORRIDOR = 1, SPIRAL = 2;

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
    public record Stair(int gap, int x0, int z0, int dir, int kind, int width, int upper) {
        int u(int x, int z) {
            return switch (dir) { case 1 -> x - x0; case 3 -> x0 - x; case 2 -> z - z0; default -> z0 - z; };
        }
        int v(int x, int z) {
            return dir == 1 || dir == 3 ? z - z0 : x - x0;
        }
        /** A spiral's flights' width, and how far its bookshelf wall is from its pillar. */
        public int flight() {
            return Math.abs(width);
        }
        public int wall() {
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
        public int[] spiralAt(int lx, int lz) {
            if (width < 0) lx = -lx;
            for (int i = 0; i < dir; i++) {
                int t = lx;
                lx = -lz;
                lz = t;
            }
            return new int[] {x0 + lx, z0 + lz};
        }

        /** For a spiral: a direction in the tower's own terms (0 N, 1 E, 2 S, 3 W) as a world direction. */
        public int spiralDir(int d) {
            if (width < 0 && (d == 1 || d == 3)) d = 4 - d;
            return (d + dir) % 4;
        }
    }

    /** A spiral's tower stands in a clearing this wide all round it, on both levels. */
    static final int SPIRAL_WALK = 2;

    static final ConcurrentHashMap<Key, List<Stair>> STAIRS = new ConcurrentHashMap<>();

    static boolean inAnyStair(List<Stair> stairs, int x, int z) {
        for (Stair s : stairs) if (s.contains(x, z)) return true;
        return false;
    }

    static void stairBlocks(byte[] c, Stair s, int x, int z) {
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
    static void spiralBlocks(byte[] c, Stair s, int x, int z) {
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

    // ---- Stairwells ----

    /** The region's stairs (see {@link #buildStairs}). */
    public static List<Stair> stairs(long seed, int rx, int rz) {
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
}
