package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Webs.inWebs;
import static dev.chickensplash.bookrooms.world.layout.Seeded.pick;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;
import static dev.chickensplash.bookrooms.world.layout.Seeded.sq;

import java.util.SplittableRandom;

/** Which zone a region is in on each level, its corridor width, and the stone brick floor areas. */
public final class Zones {
    private Zones() {}

    /** Stone brick floor areas: each floor area (Voronoi over 4 x 4 regions) has a 1 in this chance per level. */
    static final int STONE_FLOOR_ONE_IN = 5;

    public static Zone zone(long seed, int rx, int rz, int level) {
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

    public static int period(long seed, int rx, int rz, int level) {
        return 2 + pick(random(seed, rx, rz, level, 2), zone(seed, rx, rz, level).widths);
    }

    /** Whether a region's floor on a level is stone bricks: areas a few hundred blocks across, independent of zones. */
    public static boolean stoneFloor(long seed, int rx, int rz, int level) {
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
}
