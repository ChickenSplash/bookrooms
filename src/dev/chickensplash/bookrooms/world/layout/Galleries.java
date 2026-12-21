package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Codes.AIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.CHAIN;
import static dev.chickensplash.bookrooms.world.layout.Codes.FLOOR;
import dev.chickensplash.bookrooms.world.layout.Seeded.Key;
import static dev.chickensplash.bookrooms.world.layout.Codes.LANTERN;
import static dev.chickensplash.bookrooms.world.layout.Layout.LEVELS;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.NONE;
import static dev.chickensplash.bookrooms.world.layout.Codes.OAK_CEILING;
import static dev.chickensplash.bookrooms.world.layout.Codes.OAK_FENCE;
import static dev.chickensplash.bookrooms.world.layout.Codes.OAK_STAIR_TOP;
import dev.chickensplash.bookrooms.world.layout.Maze.Plan;
import static dev.chickensplash.bookrooms.world.layout.Layout.REGION;
import static dev.chickensplash.bookrooms.world.layout.Codes.STONE_FLOOR;
import static dev.chickensplash.bookrooms.world.layout.Codes.WALL;
import static dev.chickensplash.bookrooms.world.layout.Layout.floorY;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.living;
import static dev.chickensplash.bookrooms.world.layout.Zones.period;
import static dev.chickensplash.bookrooms.world.layout.Maze.plan;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;
import static dev.chickensplash.bookrooms.world.layout.Seeded.sq;
import static dev.chickensplash.bookrooms.world.layout.Zones.stoneFloor;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/** Galleries: rooms several levels high with balconies, and their doorways and lanterns on chains. */
public final class Galleries {
    private Galleries() {}

    /**
     * Galleries: each region has this chance of one, 1 to 5 levels high, GALLERY_MIN to GALLERY_MAX
     * across inside its bookshelf wall (each side on its own), kept GALLERY_EDGE blocks inside the region
     * and placed before stairs and big openings, which keep GALLERY_CLEAR blocks away or are left out.
     */
    static final int GALLERY_ONE_IN = 4, GALLERY_MIN = 21, GALLERY_MAX = 45, GALLERY_EDGE = 6, GALLERY_CLEAR = 6;

    /**
     * A gallery: a room from level {@code gap} up through {@code span} more levels (0 to 4), its bookshelf
     * wall the outer ring of a {@code w} x {@code d} rectangle from (x0, z0), unbroken from its floor to
     * its ceiling. On every level above the bottom a balcony {@code balcony} blocks wide runs round
     * the inside: one layer of oak planks where the floor would be, edged with upside-down oak stairs
     * under an oak fence. The maze on each level routes round it, and a few of its corridors carry on
     * through a doorway in the wall ({@link Door}).
     */
    public record Gallery(int gap, int span, int x0, int z0, int w, int d, int balcony) {
        public int top() {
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

    static void galleryBlocks(byte[] c, Gallery g, GalleryParts parts, long seed, int rx, int rz, int x, int z) {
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

    /** Whether anything on levels lo to hi that {@code at} says covers a column comes within GALLERY_CLEAR of a gallery on those levels. */
    static boolean nearGallery(List<Gallery> galleries, int lo, int hi, java.util.function.BiPredicate<Integer, Integer> at) {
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

    // ---- Galleries ----

    private static final ConcurrentHashMap<Key, List<Gallery>> GALLERIES = new ConcurrentHashMap<>();
    static final ConcurrentHashMap<Key, GalleryParts> GALLERY_PARTS = new ConcurrentHashMap<>();

    public static List<Gallery> galleries(long seed, int rx, int rz) {
        if (GALLERIES.size() > 4096) GALLERIES.clear();
        return GALLERIES.computeIfAbsent(new Key(seed, rx, rz, -5), k -> buildGalleries(seed, rx, rz));
    }

    /** Whether a maze cell's open blocks (1 to period - 1 of it each way) touch a gallery's footprint. */
    static boolean galleryCell(Gallery g, int rx, int rz, int period, int cx, int cz) {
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
            int period = p.period(), n = p.cells();
            List<Door> found = new ArrayList<>();
            List<Integer> sides = new ArrayList<>();
            for (int cx = 0; cx < n; cx++) {
                for (int cz = 0; cz < n; cz++) {
                    if (p.solid()[cx][cz]) continue;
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
}
