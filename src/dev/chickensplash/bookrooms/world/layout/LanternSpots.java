package dev.chickensplash.bookrooms.world.layout;

import static dev.chickensplash.bookrooms.world.layout.Codes.AIR;
import static dev.chickensplash.bookrooms.world.layout.Codes.CEILING;
import static dev.chickensplash.bookrooms.world.layout.Codes.CHAINWARDEN_LANTERN;
import static dev.chickensplash.bookrooms.world.layout.Codes.COPPER_LANTERN;
import dev.chickensplash.bookrooms.world.layout.Seeded.Key;
import static dev.chickensplash.bookrooms.world.layout.Codes.LANTERN;
import dev.chickensplash.bookrooms.world.layout.Libraries.Library;
import static dev.chickensplash.bookrooms.world.layout.Codes.MARIONETTE_LANTERN;
import static dev.chickensplash.bookrooms.world.layout.Codes.OAK_CEILING;
import static dev.chickensplash.bookrooms.world.layout.Layout.REGION;
import static dev.chickensplash.bookrooms.world.layout.Codes.SOULWICK_LANTERN;
import static dev.chickensplash.bookrooms.world.layout.Codes.SOUL_LANTERN;
import static dev.chickensplash.bookrooms.world.layout.Layout.baseColumn;
import static dev.chickensplash.bookrooms.world.layout.Layout.floorY;
import static dev.chickensplash.bookrooms.world.layout.Stairs.inAnyStair;
import static dev.chickensplash.bookrooms.world.layout.Codes.isLivingLantern;
import static dev.chickensplash.bookrooms.world.layout.Libraries.libraries;
import static dev.chickensplash.bookrooms.world.layout.Seeded.random;
import static dev.chickensplash.bookrooms.world.layout.Stairs.stairs;
import static dev.chickensplash.bookrooms.world.layout.Zones.zone;

import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/** Where lanterns hang, which kind each is, and which of them are living lanterns. */
final class LanternSpots {
    private LanternSpots() {}

    /**
     * Living lanterns: 1 in this many iron lanterns is a Chainwarden asleep and 1 in this many copper ones a
     * Marionette, from the seed and the lantern's position.
     */
    static final int LIVING_LANTERN_ONE_IN = 10;
    /** And 1 in this many soul lanterns is a Soulwick: fewer lanterns are soul ones than iron (2 in 10 against 6), and it is the one that roams. */
    static final int SOULWICK_ONE_IN = 4;

    static boolean isLivingLantern(byte b) {
        return b >= CHAINWARDEN_LANTERN && b <= SOULWICK_LANTERN;
    }

    /** The lantern that hangs at (x, y, z): the kind given, or the living lantern that looks the same. */
    static byte living(long seed, int x, int y, int z, int kind) {
        int odds = kind == SOUL_LANTERN ? SOULWICK_ONE_IN : LIVING_LANTERN_ONE_IN;
        if (random(seed, x, z, y, 31).nextInt(odds) != 0) return (byte) kind;
        return (byte) (kind == LANTERN ? CHAINWARDEN_LANTERN : kind == SOUL_LANTERN ? SOULWICK_LANTERN : MARIONETTE_LANTERN + kind - COPPER_LANTERN);
    }

    /** Lanterns: at most one per LANTERN_GRID square, placed in its middle part so two are never closer than 5 blocks. */
    static final int LANTERN_GRID = 8, LANTERN_MARGIN = 2;

    /** Where a lantern would hang in this column on this level, or -1: under a ceiling, with at least 2 clear blocks below it. */
    static int lanternY(byte[] c, int level) {
        int f = floorY(level), air = 0;
        while (air < 4 && c[f + 1 + air] == AIR) air++;
        byte above = c[f + 1 + air];
        if (air < 3 || (above != CEILING && above != OAK_CEILING)) return -1;
        return f + air;
    }

    static final int NONE = -1;
    private static final ConcurrentHashMap<Key, Integer> LANTERNS = new ConcurrentHashMap<>();

    /** The lantern in one grid square on one level, packed (x, z, kind), or NONE. */
    static int lanternAt(long seed, int gx, int gz, int level) {
        if (LANTERNS.size() > 65536) LANTERNS.clear();
        return LANTERNS.computeIfAbsent(new Key(seed, gx, gz, level), k -> {
            SplittableRandom r = random(seed, gx, gz, level, 7);
            int x0 = gx * LANTERN_GRID, z0 = gz * LANTERN_GRID;
            Zone zone = zone(seed, Math.floorDiv(x0, REGION), Math.floorDiv(z0, REGION), level);
            if (r.nextDouble() >= zone.lantern) return NONE;
            // Plain 6 in 10, soul 2 in 10, copper 2 in 10.
            int roll = r.nextInt(10);
            int kind = roll < 6 ? LANTERN : roll < 8 ? SOUL_LANTERN : COPPER_LANTERN + r.nextInt(4);
            // Try the middle part of the square from a random start, so narrow corridors get one too.
            int side = LANTERN_GRID - 2 * LANTERN_MARGIN, start = r.nextInt(side * side);
            for (int i = 0; i < side * side; i++) {
                int j = (start + i) % (side * side);
                int x = x0 + LANTERN_MARGIN + j % side, z = z0 + LANTERN_MARGIN + j / side;
                if (noLantern(seed, x, z) || nearLibrary(seed, x, z)) continue;
                if (lanternY(baseColumn(seed, x, z), level) >= 0) return pack(x, z, kind);
            }
            return NONE;
        });
    }

    private static int pack(int x, int z, int kind) {
        // Only the low 12 bits of x and z: enough to tell positions apart within one grid square.
        return ((x & 0xFFF) << 20) | ((z & 0xFFF) << 8) | kind;
    }

    static int unpackX(int packed) {
        return packed >>> 20;
    }

    static int unpackZ(int packed) {
        return packed >>> 8 & 0xFFF;
    }

    static int unpackKind(int packed) {
        return packed & 0xFF;
    }

    /** In a stairwell or an enchanting room: no random lanterns either (big openings keep theirs: they are rooms). */
    static boolean noLantern(long seed, int x, int z) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        if (inAnyStair(stairs(seed, rx, rz), x, z)) return true;
        for (Library l : libraries(seed, rx, rz)) if (l.contains(x, z)) return true;
        return false;
    }

    /** Within 4 blocks (each way) of an enchanting room's centre, where its own lantern hangs. */
    private static boolean nearLibrary(long seed, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (Library l : libraries(seed, Math.floorDiv(x, REGION) + dx, Math.floorDiv(z, REGION) + dz)) {
                    if (Math.abs(x - l.x0()) <= 4 && Math.abs(z - l.z0()) <= 4) return true;
                }
            }
        }
        return false;
    }
}
