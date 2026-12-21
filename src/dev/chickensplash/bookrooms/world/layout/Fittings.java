package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Codes.AIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.CHEST;
import static dev.chickensplash.bookrooms.world.layout.Codes.CHISELED;
import static dev.chickensplash.bookrooms.world.layout.Codes.LECTERN;
import static dev.chickensplash.bookrooms.world.layout.Layout.LEVELS;
import static dev.chickensplash.bookrooms.world.layout.Codes.WALL;
import static dev.chickensplash.bookrooms.world.layout.Layout.baseColumn;
import static dev.chickensplash.bookrooms.world.layout.Maze.cellFloor;
import static dev.chickensplash.bookrooms.world.layout.Layout.floorY;
import static dev.chickensplash.bookrooms.world.layout.Layout.inFeature;
import static dev.chickensplash.bookrooms.world.layout.Zones.period;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;

import java.util.SplittableRandom;

/** Chests, lecterns and chiseled bookshelves, added to a column once its walls are known. */
final class Fittings {
    private Fittings() {}

    /** Chests and lecterns: a 2 in this chance per floor block in a corner (or dead end), or along one wall. */
    static final int CORNER_ONE_IN = 300, EDGE_ONE_IN = 1500;

    /** Chiseled bookshelves: a wall column gets one (on a reachable row, facing a corridor) with this chance per level. */
    static final int CHISELED_ONE_IN = 120;

    /**
     * Chests and lecterns (as rare as each other), tucked into corners or against a wall, in rooms
     * or corridors, facing the open side, and chiseled bookshelves facing a corridor.
     */
    static void place(long seed, int x, int z, byte[] c, int[][] sides) {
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
    }
}
