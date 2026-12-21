package dev.chickensplash.bookrooms.lantern;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * The living soul lantern, the Soulwick's ({@link SoulwickEntity}). Unlike the other two it doesn't only wait for
 * prey below: while a player is anywhere near (its chunk is ticking, and one is within WANDER_RANGE) it now and
 * then comes out by itself, with nothing to go for, to roam the library, and later hangs itself up again
 * somewhere else. Prey under it wakes it as with the others.
 */
public final class SoulLivingLanternBlock extends LivingLanternBlock {
    /** A player at least this near (any height) for it to come out by itself. */
    static final double WANDER_RANGE = 64;
    /**
     * Its odds of coming out each time it looks (every half second, see {@link LivingLanternBlockEntity}): 1 in this
     * many, so on average once every 2 minutes with a player near.
     */
    static final int WANDER_ONE_IN = 240;

    public SoulLivingLanternBlock(Properties properties, Supplier<? extends EntityType<? extends Mob>> mob) {
        super(properties, mob);
    }

    /** Whether it comes out by itself now: a roll, a player near enough, and not in peaceful. */
    boolean wandersOut(ServerLevel level, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || level.getRandom().nextInt(WANDER_ONE_IN) != 0) return false;
        return level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, WANDER_RANGE, false) != null;
    }
}
