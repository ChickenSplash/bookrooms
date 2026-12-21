package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Codes.ENCHANTING_TABLE;
import static dev.chickensplash.bookrooms.world.layout.Galleries.GALLERY_CLEAR;
import dev.chickensplash.bookrooms.world.layout.Galleries.Gallery;
import dev.chickensplash.bookrooms.world.layout.Seeded.Key;
import static dev.chickensplash.bookrooms.world.layout.Codes.LANTERN;
import static dev.chickensplash.bookrooms.world.layout.Layout.LEVELS;
import dev.chickensplash.bookrooms.world.layout.Openings.Opening;
import static dev.chickensplash.bookrooms.world.layout.Layout.REGION;
import dev.chickensplash.bookrooms.world.layout.Stairs.Stair;
import static dev.chickensplash.bookrooms.world.layout.Codes.WALL;
import static dev.chickensplash.bookrooms.world.layout.Maze.clear;
import static dev.chickensplash.bookrooms.world.layout.Layout.floorY;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleries;
import static dev.chickensplash.bookrooms.world.layout.Openings.openings;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;
import static dev.chickensplash.bookrooms.world.layout.Stairs.stairs;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/** Enchanting rooms. */
public final class Libraries {
    private Libraries() {}

    /** Enchanting rooms: each region has this chance per level of one. */
    static final int LIBRARY_ONE_IN = 3;

    /** An enchanting room on one level: a table at (x0, z0) in a ring of bookshelves 2 blocks out, with two openings. */
    public record Library(int level, int x0, int z0, boolean alongX) {
        boolean contains(int x, int z) {
            return Math.abs(x - x0) <= 3 && Math.abs(z - z0) <= 3;
        }
    }

    static void libraryBlocks(byte[] c, Library l, int x, int z) {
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

    public static List<Library> libraries(long seed, int rx, int rz) {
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
                            if ((s.gap() == level || s.gap() + 1 == level) && s.contains(x, z)) clear = false;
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
}
