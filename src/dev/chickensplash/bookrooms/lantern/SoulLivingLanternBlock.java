package dev.chickensplash.bookrooms.lantern;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * The living soul lantern, the Soulwick's ({@link SoulwickEntity}). Unlike the other two it doesn't only wait for
 * prey below: anywhere mobs move, that is within the server's simulation distance of a player, it now and
 * then comes out by itself, with nothing to go for, to roam the library, and later hangs itself up again
 * somewhere else. Prey under it wakes it as with the others.
 */
public final class SoulLivingLanternBlock extends LivingLanternBlock {
    /**
     * Its odds of coming out each time it looks (every half second, see {@link LivingLanternBlockEntity}): 1 in this
     * many, so on average once every 2 minutes.
     */
    static final int WANDER_ONE_IN = 240;

    public SoulLivingLanternBlock(Properties properties, Supplier<? extends EntityType<? extends Mob>> mob) {
        super(properties, mob);
    }

    /** Whether it comes out by itself now: a roll, within simulation distance (its chunk's mobs tick), and not in peaceful. */
    boolean wandersOut(ServerLevel level, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || level.getRandom().nextInt(WANDER_ONE_IN) != 0) return false;
        return level.isPositionEntityTicking(pos);
    }
}
