package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Codes.AIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.BEDROCK;
import static dev.chickensplash.bookrooms.world.layout.Codes.BIRCH_STAIR_TOP;
import static dev.chickensplash.bookrooms.world.layout.Codes.CEILING;
import dev.chickensplash.bookrooms.world.layout.Galleries.Door;
import static dev.chickensplash.bookrooms.world.layout.Codes.FLOOR;
import dev.chickensplash.bookrooms.world.layout.Galleries.Gallery;
import dev.chickensplash.bookrooms.world.layout.Galleries.GalleryParts;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.LANTERN_GRID;
import dev.chickensplash.bookrooms.world.layout.Libraries.Library;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.NONE;
import static dev.chickensplash.bookrooms.world.layout.Codes.OAK_CEILING;
import static dev.chickensplash.bookrooms.world.layout.Codes.OAK_STAIR_TOP;
import dev.chickensplash.bookrooms.world.layout.Openings.Opening;
import static dev.chickensplash.bookrooms.world.layout.Codes.SANDSTONE_RAIL;
import static dev.chickensplash.bookrooms.world.layout.Codes.SANDSTONE_STAIR_TOP;
import static dev.chickensplash.bookrooms.world.layout.Codes.SPAWNER;
import static dev.chickensplash.bookrooms.world.layout.Webs.SPAWNER_GRID;
import static dev.chickensplash.bookrooms.world.layout.Stairs.SPIRAL;
import static dev.chickensplash.bookrooms.world.layout.Codes.STONE_BRICK_RAIL;
import static dev.chickensplash.bookrooms.world.layout.Codes.STONE_BRICK_STAIR_TOP;
import static dev.chickensplash.bookrooms.world.layout.Codes.STONE_FLOOR;
import dev.chickensplash.bookrooms.world.layout.Maze.Spot;
import dev.chickensplash.bookrooms.world.layout.Stairs.Stair;
import static dev.chickensplash.bookrooms.world.layout.Codes.WALL;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleries;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleryBlocks;
import static dev.chickensplash.bookrooms.world.layout.Galleries.galleryParts;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.lanternAt;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.lanternY;
import static dev.chickensplash.bookrooms.world.layout.Libraries.libraries;
import static dev.chickensplash.bookrooms.world.layout.Libraries.libraryBlocks;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.living;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.noLantern;
import static dev.chickensplash.bookrooms.world.layout.Openings.openings;
import static dev.chickensplash.bookrooms.world.layout.Webs.spawnerAt;
import static dev.chickensplash.bookrooms.world.layout.Stairs.spiralBlocks;
import static dev.chickensplash.bookrooms.world.layout.Maze.spot;
import static dev.chickensplash.bookrooms.world.layout.Stairs.stairBlocks;
import static dev.chickensplash.bookrooms.world.layout.Stairs.stairs;
import static dev.chickensplash.bookrooms.world.layout.Zones.stoneFloor;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.unpackKind;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.unpackX;
import static dev.chickensplash.bookrooms.world.layout.LanternSpots.unpackZ;
import static dev.chickensplash.bookrooms.world.layout.Webs.webs;

import java.util.List;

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
public final class Layout {
    public static final int REGION = 60;
    public static final int LEVELS = 5;
    public static final int HEIGHT = 32;
    public static final int TOP = HEIGHT - 1;

    private Layout() {}

    public static int floorY(int level) {
        return 1 + 6 * level;
    }

    public static int levelOf(int y) {
        return Math.max(0, Math.min(LEVELS - 1, Math.floorDiv(y - 1, 6)));
    }

    // ---- Columns ----

    /** Block codes from y 0 to 31 at (x, z). */
    public static byte[] column(long seed, int x, int z) {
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
        Fittings.place(seed, x, z, c, sides);
        webs(seed, x, z, c, sides);
        return c;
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
            c[f + 5] = spot.oak() ? OAK_CEILING : CEILING;
            // A lowered ceiling is oak, except where its side shows: there it is bookshelf, whatever is
            // beside it (a higher ceiling, or anything carved out of the maze: stairs, rooms, openings).
            int exposed = 0;
            if (spot.lower() > 0) for (int[] d : SIDES) exposed |= openRows(seed, x + d[0], z + d[1], level);
            for (int r = 0; r < 4; r++) {
                byte b = (spot.mask() >> r & 1) != 0 ? WALL : AIR;
                if (b == AIR && r >= 4 - spot.lower()) b = (exposed >> r & 1) != 0 ? WALL : OAK_CEILING;
                c[f + 1 + r] = b;
            }
        }
        for (Stair s : stairs) {
            if (s.contains(x, z)) {
                if (s.kind() == SPIRAL) spiralBlocks(c, s, x, z);
                else stairBlocks(c, s, x, z);
            }
        }
        for (Library l : libraries) {
            if (l.contains(x, z)) libraryBlocks(c, l, x, z);
        }
        for (Opening o : openings) {
            for (int level = o.gap() + 1; level <= o.top(); level++) {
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

    private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    /** The wall rows (bit 0 = bottom) left open at (x, z) on a level once the maze is carved, before anything is built in it. */
    private static int openRows(long seed, int x, int z, int level) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        if (carved(stairs(seed, rx, rz), libraries(seed, rx, rz), openings(seed, rx, rz), galleries(seed, rx, rz), galleryParts(seed, rx, rz),
                level, x, z)) return 0b1111;
        Spot s = spot(seed, x, z, level);
        return ~s.mask() & ((1 << (4 - s.lower())) - 1);
    }

    private static boolean carved(List<Stair> stairs, List<Library> libraries, List<Opening> openings, List<Gallery> galleries,
            GalleryParts parts, int level, int x, int z) {
        for (Gallery g : galleries) {
            if (g.spans(level) && g.contains(x, z)) return true;
        }
        for (Door d : parts.doors()) {
            if (d.level() == level && d.contains(x, z)) return true;
        }
        for (Library l : libraries) {
            if (l.level() == level && l.contains(x, z)) return true;
        }
        for (Opening o : openings) {
            if (o.spans(level) && o.contains(x, z)) return true;
        }
        for (Stair s : stairs) {
            if ((level == s.gap() || level == s.gap() + 1) && s.carves(level, x, z)) return true;
        }
        return false;
    }

    /**
     * At a corner of a big opening's railing or of the ring outside it, or of a gallery's balcony edge: 1 for an inner-left stair,
     * 2 for inner-right, so only the quarter towards the hole is open; 0 anywhere else.
     */
    public static int openingCorner(long seed, int x, int z) {
        for (Opening o : openings(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) {
            for (int ring = 0; ring <= 1; ring++) {
                int lo0 = o.x0() - ring, hi0 = o.x0() + o.size() - 1 + ring, lo1 = o.z0() - ring, hi1 = o.z0() + o.size() - 1 + ring;
                if ((x == lo0 || x == hi0) && (z == lo1 || z == hi1)) return (x == lo0) == (z == lo1) ? 2 : 1;
            }
        }
        for (Gallery g : galleries(seed, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) {
            int lo0 = g.x0() + g.balcony(), hi0 = g.x0() + g.w() - 1 - g.balcony(), lo1 = g.z0() + g.balcony(), hi1 = g.z0() + g.d() - 1 - g.balcony();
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

}