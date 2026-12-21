package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Stairs.CORRIDOR;
import dev.chickensplash.bookrooms.world.layout.Galleries.Gallery;
import dev.chickensplash.bookrooms.world.layout.Seeded.Key;
import static dev.chickensplash.bookrooms.world.layout.Layout.REGION;
import dev.chickensplash.bookrooms.world.layout.Stairs.Stair;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleries;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleryCell;
import static dev.chickensplash.bookrooms.world.layout.Zones.period;
import static dev.chickensplash.bookrooms.world.layout.Seeded.pick;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;
import static dev.chickensplash.bookrooms.world.layout.Stairs.stairs;
import static dev.chickensplash.bookrooms.world.layout.Zones.zone;

import java.util.ArrayDeque;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/** Each region's maze on each level: its walls, rooms, loops, border gaps and ceilings. */
final class Maze {
    private Maze() {}

    // Wall segment shapes and which of the 4 wall rows (bit 0 = bottom) stay solid.
    static final byte CLOSED = 0, FULL = 1, WINDOW = 2;
    private static final int[] SHAPE_MASK = {0b1111, 0b0000, 0b1001};

    enum Room { PLAIN, HALL, RING, CROSS, ELL }

    /** One region of one level. Cells are indexed [cx][cz]; each owns its west and north wall and its north-west pillar. */
    record Plan(Zone zone, int period, int cells, byte[][] west, byte[][] north, boolean[][] pillarOpen,
            boolean[][] solid, boolean[] westGap, boolean[] northGap, byte[][] lower, boolean[][] oak, boolean[][] room) {}

    /** What a block column on one level looks like: solid wall rows, how far the ceiling is lowered, and its material. */
    record Spot(int mask, int lower, boolean oak) {
        static final Spot OPEN = new Spot(0, 0, false);
        static final Spot SOLID = new Spot(0b1111, 0, false);
    }

    /** The grid period if (x, z) is open floor inside a maze cell (a room or a corridor, not in a wall line), else 0. */
    static int cellFloor(long seed, int x, int z, int level) {
        int lx = Math.floorMod(x, REGION), lz = Math.floorMod(z, REGION);
        Plan p = plan(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION), level);
        int cx = lx / p.period, cz = lz / p.period;
        return lx % p.period != 0 && lz % p.period != 0 && !p.solid[cx][cz] ? p.period : 0;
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

    static final ConcurrentHashMap<Key, Plan> PLANS = new ConcurrentHashMap<>();

    static Plan plan(long seed, int rx, int rz, int level) {
        if (PLANS.size() > 4096) PLANS.clear();
        return PLANS.computeIfAbsent(new Key(seed, rx, rz, level), k -> buildPlan(seed, rx, rz, level));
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
            if (st.kind() != CORRIDOR || (st.gap() != level && st.gap() + 1 != level)) continue;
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

    static void clear(byte[][] west, byte[][] north, boolean[][] pillarOpen, boolean[][] room, int ox, int oz,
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
}
