package dev.chickensplash.bookrooms.world.layout;

/** The block codes a column is made of (see {@link Layout#column}), and what kind of block each one is. */
public final class Codes {
    private Codes() {}

    // Block codes in a column. Stair codes are a base plus a direction (0 N, 1 E, 2 S, 3 W).
    public static final byte AIR = 0, BEDROCK = 1, FLOOR = 2, WALL = 3, CEILING = 4, OAK_CEILING = 5,
        LANTERN = 11, SOUL_LANTERN = 12, COPPER_LANTERN = 13, EXPOSED_COPPER_LANTERN = 14,
        WEATHERED_COPPER_LANTERN = 15, OXIDIZED_COPPER_LANTERN = 16,
        OAK_STAIR = 20, BIRCH_STAIR = 24, SANDSTONE_STAIR = 28, BIRCH_STAIR_TOP = 32, SANDSTONE_STAIR_TOP = 36, CHISELED = 40,
        ENCHANTING_TABLE = 44, CHEST = 45, LECTERN = 49, STONE_FLOOR = 53, STONE_BRICK_STAIR = 54,
        STONE_BRICK_STAIR_TOP = 58, SANDSTONE_RAIL = 62, STONE_BRICK_RAIL = 63, OAK_STAIR_TOP = 64,
        BIRCH_SLAB = 68, BIRCH_SLAB_TOP = 69, COBWEB = 70, SPAWNER = 71, OAK_FENCE = 72, CHAIN = 73,
        // The living lanterns: the Chainwarden's, the Marionette's as a base plus how weathered its copper is (0 to 3), and the Soulwick's.
        CHAINWARDEN_LANTERN = 74, MARIONETTE_LANTERN = 75, SOULWICK_LANTERN = 79;
    public static final int CODES = 80;

    /** Nothing in the way of walking: air, or a cobweb to push through. */
    public static boolean isClear(byte b) {
        return b == AIR || b == COBWEB;
    }

    /** Stone brick floor, stairs and railings (some of which the generator wears). */
    public static boolean isStoneBrick(byte b) {
        return b == STONE_FLOOR || b == STONE_BRICK_RAIL || b >= STONE_BRICK_STAIR && b < STONE_BRICK_STAIR + 4
            || b >= STONE_BRICK_STAIR_TOP && b < STONE_BRICK_STAIR_TOP + 4;
    }

    public static boolean isSlab(byte b) {
        return b == BIRCH_SLAB || b == BIRCH_SLAB_TOP;
    }

    public static boolean isTopStair(byte b) {
        return b >= BIRCH_STAIR_TOP && b < BIRCH_STAIR_TOP + 8 || b >= STONE_BRICK_STAIR_TOP && b < STONE_BRICK_STAIR_TOP + 4
            || b >= OAK_STAIR_TOP && b < OAK_STAIR_TOP + 4;
    }

    public static boolean isRail(byte b) {
        return b == SANDSTONE_RAIL || b == STONE_BRICK_RAIL;
    }

    public static boolean isLectern(byte b) {
        return b >= LECTERN && b < LECTERN + 4;
    }

    public static boolean isChest(byte b) {
        return b >= CHEST && b < CHEST + 4;
    }

    public static boolean isChiseled(byte b) {
        return b >= CHISELED && b < CHISELED + 4;
    }

    public static boolean isLantern(byte b) {
        return b >= LANTERN && b <= OXIDIZED_COPPER_LANTERN || isLivingLantern(b);
    }

    public static boolean isLivingLantern(byte b) {
        return b >= CHAINWARDEN_LANTERN && b <= SOULWICK_LANTERN;
    }

    public static boolean isStair(byte b) {
        return (b >= OAK_STAIR && b < BIRCH_STAIR_TOP) || (b >= STONE_BRICK_STAIR && b < STONE_BRICK_STAIR + 4);
    }
}
