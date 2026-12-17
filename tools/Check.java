package dev.chickensplash.bookrooms;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Offline check of Layout: a top-down map round 0, 0, every level reachable from an open spot near 0, 0
 * point, lantern spacing and headroom, and how often ceilings are lowered. Run with tools/check.sh.
 */
public class Check {
    static long seed = 12345L;
    static final int N = 480, O = 240;
    static byte[][][] cols = new byte[N][N][];

    static byte[] col(int x, int z) {
        int i = x + O, k = z + O;
        if (cols[i][k] == null) cols[i][k] = Layout.column(seed, x, z);
        return cols[i][k];
    }

    /** Can a player stand here (2 clear blocks, or climb a 1-block sill through a window, or on a stair)? */
    static boolean open(int level, int x, int z) {
        byte[] c = col(x, z);
        int f = Layout.floorY(level);
        if (c[f] == 0) return false; // over a big opening: nothing to stand on
        if (Layout.isStair(c[f + 1]) || Layout.isSlab(c[f + 1])) return true;
        // Cobwebs are walked through.
        return (Layout.isClear(c[f + 1]) && Layout.isClear(c[f + 2]))
            || (c[f + 1] == Layout.WALL && Layout.isClear(c[f + 2]) && Layout.isClear(c[f + 3]));
    }

    static long key(int gx, int gz) {
        return ((long) gx << 32) | (gz & 0xffffffffL);
    }

    public static void main(String[] args) {
        // Level 1 round 0, 0: # wall, s stair, * lantern, 1/2 ceiling lowered, o oak ceiling.
        for (int z = -8; z <= 10; z++) {
            StringBuilder sb = new StringBuilder();
            for (int x = -10; x <= 40; x++) {
                byte[] c = col(x, z);
                sb.append(Layout.isStair(c[2]) ? 's' : Layout.isLantern(c[5]) || Layout.isLantern(c[4]) ? '*' : c[2] != 0 ? '#' : c[4] != 0 ? '2'
                    : c[5] != 0 ? '1' : c[6] == Layout.OAK_CEILING ? 'o' : '.');
            }
            System.out.println(sb);
        }

        boolean[][][] seen = new boolean[Layout.LEVELS][N][N];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        int badLinks = 0;
        int sx = 0, sz = 0;
        search:
        for (sx = 0; sx < 20; sx++) for (sz = 0; sz < 20; sz++) if (open(0, sx, sz)) break search;
        queue.add(new int[] {0, sx, sz});
        seen[0][sx + O][sz + O] = true;
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            int level = p[0], x = p[1], z = p[2];
            for (int[] s : steps) {
                int nx = x + s[0], nz = z + s[1];
                if (Math.abs(nx) >= O - 1 || Math.abs(nz) >= O - 1) continue;
                if (!seen[level][nx + O][nz + O] && open(level, nx, nz)) {
                    seen[level][nx + O][nz + O] = true;
                    queue.add(new int[] {level, nx, nz});
                }
            }
            // Between levels only by the stairs themselves: the foot of each flight to its top, a spiral's way in to its way out.
            for (Layout.Stair s : Layout.stairs(seed, Math.floorDiv(x, 60), Math.floorDiv(z, 60))) {
                if (!s.contains(x, z)) continue;
                int[] to = null;
                if (s.kind() == Layout.SPIRAL) {
                    int[] e = Layout.spiralEnds(s);
                    if (level == s.gap() && x == e[0] && z == e[1]) to = new int[] {s.gap() + 1, e[2], e[3]};
                    if (level == s.gap() + 1 && x == e[2] && z == e[3]) to = new int[] {s.gap(), e[0], e[1]};
                } else {
                    int u = s.u(x, z), v = s.v(x, z);
                    int[][] step = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                    int dx = step[s.dir()][0], dz = step[s.dir()][1];
                    if (v >= 0 && v < s.width() && level == s.gap() && u == -1) to = new int[] {s.gap() + 1, x + 6 * dx, z + 6 * dz};
                    if (v >= 0 && v < s.width() && level == s.gap() + 1 && u == 5) to = new int[] {s.gap(), x - 6 * dx, z - 6 * dz};
                }
                if (to == null) continue;
                if (!open(to[0], to[1], to[2])) {
                    badLinks++;
                    continue;
                }
                if (!seen[to[0]][to[1] + O][to[2] + O]) {
                    seen[to[0]][to[1] + O][to[2] + O] = true;
                    queue.add(to);
                }
            }
        }
        System.out.println("stair ends that lead nowhere: " + badLinks);
        for (int level = 0; level < Layout.LEVELS; level++) {
            int open = 0, unreachable = 0;
            for (int x = -180; x < 180; x++) {
                for (int z = -180; z < 180; z++) {
                    if (!open(level, x, z)) continue;
                    open++;
                    if (!seen[level][x + O][z + O]) unreachable++;
                }
            }
            System.out.println("level " + (level + 1) + ": open " + open + ", unreachable " + unreachable);
        }

        int total = 0, close = 0, badHead = 0, narrow = 0, low1 = 0, low2 = 0, oakNormal = 0, floor = 0;
        for (int level = 0; level < Layout.LEVELS; level++) {
            int f = Layout.floorY(level);
            List<int[]> lanterns = new ArrayList<>();
            for (int x = -180; x < 180; x++) {
                for (int z = -180; z < 180; z++) {
                    byte[] c = col(x, z);
                    for (int y = f + 1; y <= f + 4; y++) {
                        if (!Layout.isLantern(c[y])) continue;
                        if (c[y + 1] == Layout.CHAIN) continue; // a gallery's lantern on a chain, out over the well
                        lanterns.add(new int[] {x, z});
                        total++;
                        if (y - f - 1 < 2) badHead++;
                        for (int k = f + 1; k < y; k++) if (!Layout.isClear(c[k]) && c[k] != Layout.SPAWNER && c[k] != Layout.ENCHANTING_TABLE && !Layout.isChest(c[k]) && !Layout.isLectern(c[k])) badHead++;
                        if (Layout.period(seed, Math.floorDiv(x, 60), Math.floorDiv(z, 60), level) == 2) narrow++;
                    }
                    if (!Layout.isClear(c[f + 1])) continue;
                    floor++;
                    if (c[f + 3] == Layout.OAK_CEILING) low2++;
                    else if (c[f + 4] == Layout.OAK_CEILING) low1++;
                    else if (c[f + 5] == Layout.OAK_CEILING) oakNormal++;
                }
            }
            Map<Long, List<int[]>> grid = new HashMap<>();
            for (int[] l : lanterns) grid.computeIfAbsent(key(l[0] >> 3, l[1] >> 3), k -> new ArrayList<>()).add(l);
            for (int[] l : lanterns) {
                for (int gx = -1; gx <= 1; gx++) {
                    for (int gz = -1; gz <= 1; gz++) {
                        for (int[] m : grid.getOrDefault(key((l[0] >> 3) + gx, (l[1] >> 3) + gz), List.of())) {
                            int dx = m[0] - l[0], dz = m[1] - l[1];
                            if (m != l && dx * dx + dz * dz < 25) close++;
                        }
                    }
                }
            }
        }
        int shelves = 0, chests = 0, lecterns = 0, tables = 0, weakTables = 0;
        for (int level = 0; level < Layout.LEVELS; level++) {
            int f = Layout.floorY(level);
            for (int x = -180; x < 180; x++) {
                for (int z = -180; z < 180; z++) {
                    byte[] c = col(x, z);
                    for (int y = f + 1; y <= f + 4; y++) if (Layout.isChiseled(c[y])) shelves++;
                    if (Layout.isLectern(c[f + 1])) lecterns++;
                    if (Layout.isChest(c[f + 1])) {
                        chests++;
                        if (!seen[level][x + O][z + O] && !open(level, x + 1, z) && !open(level, x - 1, z)
                            && !open(level, x, z + 1) && !open(level, x, z - 1)) System.out.println("chest not reachable at " + x + " " + z);
                    }
                    if (c[f + 1] == Layout.ENCHANTING_TABLE) {
                        tables++;
                        int power = 0;
                        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != 2) continue;
                            for (int dy = 0; dy <= 1; dy++) if (col(x + dx, z + dz)[f + 1 + dy] == Layout.WALL) power++;
                        }
                        if (power < 15) weakTables++;
                    }
                }
            }
        }
        System.out.println("chiseled shelves " + shelves + ", chests " + chests + ", lecterns " + lecterns + ", enchanting rooms " + tables
            + " (under 15 bookshelves: " + weakTables + ")");
        System.out.println("lanterns " + total + ", pairs closer than 5: " + close + ", bad headroom: " + badHead
            + ", in 1-wide regions: " + narrow);
        int stoneFloor = 0, stoneStairs = 0, columns = 0;
        for (int x = -180; x < 180; x++) {
            for (int z = -180; z < 180; z++) {
                byte[] c = col(x, z);
                for (int level = 0; level < Layout.LEVELS; level++) {
                    columns++;
                    if (c[Layout.floorY(level)] == Layout.STONE_FLOOR) stoneFloor++;
                }
                for (byte b : c) if (b >= Layout.STONE_BRICK_STAIR && b < Layout.STONE_BRICK_STAIR_TOP + 4) stoneStairs++;
            }
        }
        System.out.printf("stone brick floor %.1f%%, stone brick stair blocks %d%n", 100.0 * stoneFloor / columns, stoneStairs);
        System.out.printf("floor blocks: ceiling lowered 1 %.1f%%, lowered 2 %.1f%%, oak at normal height %.1f%%%n",
            100.0 * low1 / floor, 100.0 * low2 / floor, 100.0 * oakNormal / floor);
        // A lowered ceiling never shows its oak side: wherever it meets open air beside it, it is bookshelf.
        int exposedOak = 0;
        for (int x = -180; x < 180; x++) {
            for (int z = -180; z < 180; z++) {
                byte[] c = col(x, z);
                for (int level = 0; level < Layout.LEVELS; level++) {
                    int f = Layout.floorY(level);
                    for (int y = f + 3; y <= f + 4; y++) {
                        if (c[y] != Layout.OAK_CEILING) continue;
                        if (Layout.isClear(col(x + 1, z)[y]) || Layout.isClear(col(x - 1, z)[y])
                            || Layout.isClear(col(x, z + 1)[y]) || Layout.isClear(col(x, z - 1)[y])) {
                            if (exposedOak++ < 5) System.out.println("exposed oak at " + x + " " + y + " " + z);
                        }
                    }
                }
            }
        }
        System.out.println("lowered oak blocks with an open side: " + exposedOak);

        // Big openings: each hole open from the lower floor to the upper ceiling, a complete railing,
        // and walkable floor all round the railing on the upper level.
        int openings = 0, badOpenings = 0;
        for (int rx = -3; rx < 3; rx++) {
            for (int rz = -3; rz < 3; rz++) {
                for (Layout.Opening o : Layout.openings(seed, rx, rz)) {
                    openings++;
                    int lo = Layout.floorY(o.gap()), top = Layout.floorY(o.top());
                    boolean ok = true;
                    for (int x = o.x0() - 1; x <= o.x0() + o.size(); x++) {
                        for (int z = o.z0() - 1; z <= o.z0() + o.size(); z++) {
                            byte[] c = col(x, z);
                            if (o.hole(x, z)) {
                                for (int y = lo + 1; y < top + 5; y++) if (c[y] != 0 && !Layout.isLantern(c[y])) ok = false;
                                if (c[lo] == 0 || c[top + 5] == 0) ok = false;
                            }
                            for (int level = o.gap() + 1; level <= o.top(); level++) {
                                int f = Layout.floorY(level);
                                if (o.rail(x, z)) {
                                    if (!Layout.isRail(c[f + 1]) || c[f + 2] != 0 || !Layout.isTopStair(c[f]) || c[f - 1] != 0) ok = false;
                                } else if (o.edge(x, z)) {
                                    if (!open(level, x, z) || !Layout.isTopStair(c[f - 1])) ok = false;
                                }
                                // Every slant stair faces away from the hole: its own side, or west/east at a corner.
                                if (o.rail(x, z) || o.edge(x, z)) {
                                    int y = o.rail(x, z) ? f : f - 1, ring = o.rail(x, z) ? 0 : 1, b = c[y];
                                    int d = b - (b >= Layout.OAK_STAIR_TOP ? Layout.OAK_STAIR_TOP : b >= Layout.STONE_BRICK_STAIR_TOP ? Layout.STONE_BRICK_STAIR_TOP
                                        : b >= Layout.SANDSTONE_STAIR_TOP ? Layout.SANDSTONE_STAIR_TOP : Layout.BIRCH_STAIR_TOP);
                                    int want = x == o.x0() - ring ? 3 : x == o.x0() + o.size() - 1 + ring ? 1 : z == o.z0() - ring ? 0 : 2;
                                    if (Layout.isTopStair(c[y]) && d != want) ok = false;
                                }
                            }
                        }
                    }
                    if (!ok) badOpenings++;
                    System.out.println("opening: levels " + (o.top() + 1) + " to " + (o.gap() + 1) + ", " + o.size() + " across at "
                        + o.x0() + ", " + o.z0() + (ok ? "" : "  BAD"));
                }
            }
        }
        System.out.println("big openings in 36 regions: " + openings + ", bad " + badOpenings);

        // Galleries: the well open from the bottom floor to the ceiling (but for its chains and lanterns), the wall
        // whole but for doorways, every balcony one layer of oak with stairs and a fence along its edge, and on each
        // level at least one doorway and every spot inside reached from the maze.
        int galleries = 0, badGalleries = 0;
        for (int rx = -3; rx < 3; rx++) {
            for (int rz = -3; rz < 3; rz++) {
                Layout.GalleryParts parts = Layout.galleryParts(seed, rx, rz);
                for (Layout.Gallery g : Layout.galleries(seed, rx, rz)) {
                    galleries++;
                    List<String> why = new ArrayList<>();
                    int lo = Layout.floorY(g.gap()), top = Layout.floorY(g.top());
                    for (int x = g.x0(); x < g.x0() + g.w(); x++) {
                        for (int z = g.z0(); z < g.z0() + g.d(); z++) {
                            byte[] c = col(x, z);
                            if (!g.inside(x, z)) {
                                for (int y = lo + 1; y <= top + 4; y++) {
                                    boolean door = false;
                                    for (Layout.Door d : parts.doors()) door |= d.contains(x, z) && Layout.levelOf(y) == d.level();
                                    if (!door && c[y] != Layout.WALL && !(Layout.isChiseled(c[y]))) why.add("wall gap at " + x + " " + y + " " + z);
                                }
                                continue;
                            }
                            if (c[lo] == 0 || c[top + 5] == 0) why.add("no floor or ceiling at " + x + " " + z);
                            for (int level = g.gap(); level <= g.top(); level++) {
                                int f = Layout.floorY(level);
                                if (level > g.gap()) {
                                    if (g.well(x, z)) {
                                        if (c[f] != 0 && c[f] != Layout.CHAIN && !Layout.isLantern(c[f])) why.add("well blocked at " + x + " " + f + " " + z);
                                        if (c[f - 1] != 0 && c[f - 1] != Layout.CHAIN && !Layout.isLantern(c[f - 1])) why.add("well blocked at " + x + " " + (f - 1) + " " + z);
                                    } else if (g.edge(x, z)) {
                                        if (c[f] != Layout.OAK_STAIR_TOP + g.out(x, z) || c[f + 1] != Layout.OAK_FENCE || c[f - 1] != 0) why.add("bad edge at " + x + " " + f + " " + z);
                                    } else if (c[f] != Layout.OAK_CEILING || c[f - 1] != 0) why.add("bad balcony at " + x + " " + f + " " + z);
                                }
                                if (open(level, x, z) && !seen[level][x + O][z + O]) why.add("unreached on level " + (level + 1) + " at " + x + " " + z);
                            }
                        }
                    }
                    for (int level = g.gap(); level <= g.top(); level++) {
                        int doors = 0;
                        for (Layout.Door d : parts.doors()) if (d.level() == level) doors++;
                        if (doors == 0) why.add("no doorway on level " + (level + 1));
                    }
                    if (!why.isEmpty()) badGalleries++;
                    System.out.println("gallery: levels " + (g.gap() + 1) + " to " + (g.top() + 1) + ", " + (g.w() - 2) + " x " + (g.d() - 2)
                        + ", balcony " + g.balcony() + ", doors " + parts.doors().size() + ", chains " + parts.chains().size() + " at " + g.x0() + ", " + g.z0()
                        + (why.isEmpty() ? "" : "  BAD " + why.size() + ": " + String.join("; ", why.subList(0, Math.min(4, why.size())))));
                }
            }
        }
        System.out.println("galleries in 36 regions: " + galleries + ", bad " + badGalleries);

        // The Webs: how much of the map it is, and every spawner on open floor, webbed all round and not in the way.
        int[] zones = new int[Layout.Zone.values().length];
        for (int rx = -40; rx < 40; rx++) for (int rz = -40; rz < 40; rz++) for (int level = 0; level < Layout.LEVELS; level++) {
            zones[Layout.zone(seed, rx, rz, level).ordinal()]++;
        }
        StringBuilder share = new StringBuilder("zones over 6400 regions x 5 levels:");
        for (Layout.Zone zone : Layout.Zone.values()) share.append(String.format(" %s %.1f%%", zone.title, zones[zone.ordinal()] / 320.0));
        System.out.println(share);
        // A few blobs, level by level (rows are levels 1 to 5, # a Webs region), 16 regions across.
        for (int level = 0; level < Layout.LEVELS; level++) {
            StringBuilder row = new StringBuilder();
            for (int part = 0; part < 4; part++) {
                for (int rx = 0; rx < 16; rx++) {
                    boolean any = false;
                    for (int rz = part * 16; rz < part * 16 + 16; rz++) any |= Layout.inWebs(seed, rx, rz, level);
                    row.append(any ? '#' : '.');
                }
                row.append("  ");
            }
            System.out.println("webs side view, level " + (level + 1) + ": " + row);
        }
        for (int rz = 0; rz < 16; rz++) {
            StringBuilder row = new StringBuilder();
            for (int level = 0; level < Layout.LEVELS; level++) {
                for (int rx = 0; rx < 16; rx++) row.append(Layout.inWebs(seed, rx, rz, level) ? '#' : '.');
                row.append("  ");
            }
            System.out.println("webs plan, levels 1 to 5: " + row);
        }
        int spawners = 0, badSpawners = 0, webs = 0, webRegions = 0;
        for (int rx = -3; rx < 3; rx++) {
            for (int rz = -3; rz < 3; rz++) {
                for (int level = 0; level < Layout.LEVELS; level++) if (Layout.zone(seed, rx, rz, level) == Layout.Zone.WEBS) webRegions++;
                for (int[] s : Layout.spawners(seed, rx, rz)) {
                    spawners++;
                    int f = Layout.floorY(s[0]);
                    boolean ok = col(s[1], s[2])[f + 1] == Layout.SPAWNER && Layout.zone(seed, rx, rz, s[0]) == Layout.Zone.WEBS;
                    int ways = 0;
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                        byte[] c = col(s[1] + dx, s[2] + dz);
                        for (int y = f + 1; y <= f + 2; y++) if (c[y] == 0) ok = false;
                        if (Math.abs(dx) + Math.abs(dz) == 1 && open(s[0], s[1] + dx, s[2] + dz)) ways++;
                    }
                    if (ways == 0) ok = false;
                    if (!ok) {
                        badSpawners++;
                        System.out.println("spawner BAD: level " + (s[0] + 1) + " at " + s[1] + ", " + s[2]);
                    }
                }
            }
        }
        for (int x = -180; x < 180; x++) for (int z = -180; z < 180; z++) for (byte b : col(x, z)) if (b == Layout.COBWEB) webs++;
        System.out.println("The Webs in 36 regions x 5 levels: " + webRegions + " regions, spawners " + spawners + " (bad " + badSpawners + "), cobwebs " + webs);

        int[] kinds = new int[3];
        for (int rx = -3; rx < 3; rx++) for (int rz = -3; rz < 3; rz++) for (Layout.Stair st : Layout.stairs(seed, rx, rz)) {
            kinds[st.kind()]++;
            if (st.kind() == Layout.CORRIDOR) System.out.println("corridor stairs " + st.width() + " wide, levels " + (st.gap() + 1) + " to " + (st.gap() + 2) + " at " + st.x0() + ", " + st.z0() + " dir " + st.dir());
        }
        System.out.println("stairs in 36 regions: stairwells " + kinds[0] + ", corridor " + kinds[1] + ", spiral " + kinds[2]);
    }
}
