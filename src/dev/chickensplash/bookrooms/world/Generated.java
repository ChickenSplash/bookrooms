package dev.chickensplash.bookrooms.world;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.world.layout.Codes;
import dev.chickensplash.bookrooms.world.layout.Layout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the rest of the mod asks about the generated Bookrooms: the world seed everything is worked out from
 * (levels load before any chunk is generated, and every level shares it), which level a height is on, and
 * where the generator put bookshelves.
 */
public final class Generated {
    private Generated() {}

    private static volatile long seed;

    /** From each loader's level-load event, before any chunk is generated. */
    public static void levelLoaded(long worldSeed) {
        seed = worldSeed;
    }

    public static long seed() {
        return seed;
    }

    /** Which of the Bookrooms' levels a height is on. */
    public static int levelOf(int y) {
        return Layout.levelOf(y);
    }

    /** Whether the generator put a bookshelf at this position in the Bookrooms. */
    public static boolean shelf(BlockPos pos) {
        int y = pos.getY();
        return y >= 0 && y < Layout.HEIGHT && Layout.column(seed, pos.getX(), pos.getZ())[y] == Codes.WALL;
    }

    /** A bookshelf as far as portals, books and the alarm go: a plain one or a nest. */
    public static boolean isShelf(BlockState state) {
        return state.is(Blocks.BOOKSHELF) || state.is(Content.nestBlock());
    }
}
