package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Codes.AIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.COBWEB;
import dev.chickensplash.bookrooms.world.layout.Seeded.Key;
import static dev.chickensplash.bookrooms.world.layout.Layout.LEVELS;
import static dev.chickensplash.bookrooms.world.layout.Layout.REGION;
import static dev.chickensplash.bookrooms.world.layout.Layout.baseColumn;
import static dev.chickensplash.bookrooms.world.layout.Maze.cellFloor;
import static dev.chickensplash.bookrooms.world.layout.Layout.floorY;
import static dev.chickensplash.bookrooms.world.layout.Layout.inFeature;
import static dev.chickensplash.bookrooms.world.layout.Codes.isLantern;
import static dev.chickensplash.bookrooms.world.layout.Zones.period;
import static dev.chickensplash.bookrooms.world.layout.Maze.plan;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;
import static dev.chickensplash.bookrooms.world.layout.Seeded.sq;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/** The Webs: where its lumps lie, its cave spider spawners and its cobwebs. */
public final class Webs {
    private Webs() {}

    /** The Webs: at most one cave spider spawner per SPAWNER_GRID square per level, in its middle part, with this chance. */
    static final int SPAWNER_GRID = 16, SPAWNER_MARGIN = 3;
    static final double SPAWNER_CHANCE = 0.35;
    /** Cobwebs fill the blocks touching a spawner, and this share of the air out to WEB_REACH blocks from it. */
    static final int WEB_REACH = 3;
    static final double WEB_NEAR = 0.35;
    /** Scattered cobwebs in The Webs: the chance per air block touching two or more solid faces (walls or ceiling), or just one. */
    static final double WEB_CORNER = 0.08, WEB_EDGE = 0.015;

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

    /**
     * The Webs' cobwebs, into whatever air is left in the column: every block touching a spawner, a
     * good share of those a little further out, and a scattering elsewhere that favours corners and
     * ceilings (never out in the open).
     */
    static void webs(long seed, int x, int z, byte[] c, int[][] sides) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        for (int level = 0; level < LEVELS; level++) {
            if (plan(seed, rx, rz, level).zone() != Zone.WEBS) continue;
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
    static int[] spawnerAt(long seed, int gx, int gz, int level) {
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
                if (plan(seed, Math.floorDiv(x + dx, REGION), Math.floorDiv(z + dz, REGION), level).zone() != Zone.WEBS) return false;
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
    public static List<int[]> spawners(long seed, int rx, int rz) {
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
}
