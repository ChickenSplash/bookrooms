package dev.chickensplash.bookrooms.world.layout;

import dev.chickensplash.bookrooms.world.layout.Galleries.Gallery;
import dev.chickensplash.bookrooms.world.layout.Seeded.Key;
import static dev.chickensplash.bookrooms.world.layout.Layout.LEVELS;
import static dev.chickensplash.bookrooms.world.layout.Layout.REGION;
import dev.chickensplash.bookrooms.world.layout.Stairs.Stair;
import static dev.chickensplash.bookrooms.world.layout.Maze.clear;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleries;
import static dev.chickensplash.bookrooms.world.layout.Galleries.nearGallery;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;
import static dev.chickensplash.bookrooms.world.layout.Stairs.stairs;

import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/** Big openings down through the floors. */
public final class Openings {
    private Openings() {}

    /** Big openings: each region has this chance of one, through 1 to 4 floors, OPENING_MIN to OPENING_MAX across (railing included). */
    static final int OPENING_ONE_IN = 3, OPENING_MIN = 10, OPENING_MAX = 20;

    /** Clear floor round an opening's railing on both its levels, so the maze always leads to it. */
    static final int OPENING_WALK = 2;

    /**
     * A big opening from level {@code gap + span} down through {@code span} floors (1 to 4) into level
     * {@code gap}: a square {@code size} across from (x0, z0), whose outer ring is a wall railing on
     * every level above the bottom one and whose inside is open. Every level it spans is cleared
     * OPENING_WALK blocks round it.
     */
    public record Opening(int gap, int span, int x0, int z0, int size) {
        public int top() {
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

    // ---- Big openings ----

    static final ConcurrentHashMap<Key, List<Opening>> OPENINGS = new ConcurrentHashMap<>();

    public static List<Opening> openings(long seed, int rx, int rz) {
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
                        if (s.gap() >= gap - 1 && s.gap() <= gap + span && s.contains(x, z)) clear = false;
                    }
                }
            }
            if (clear && !nearGallery(galleries, o.gap, o.top(), o::contains)) return List.of(o);
        }
        return List.of();
    }
}
