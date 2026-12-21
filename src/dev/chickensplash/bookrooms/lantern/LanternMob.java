package dev.chickensplash.bookrooms.lantern;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A mob that lives as a lantern (see {@link LivingLanternBlock}): the Chainwarden, the Marionette and the Soulwick.
 * {@link Lanterns#wake} makes one in its lantern's place and {@link Lanterns#hang} turns it back into
 * the block, keeping its saved data, so it is the same mob each time it comes out.
 */
public interface LanternMob {
    /**
     * Whether this mob, just made and not yet in the level, has room to come out of the lantern at this
     * position: asked before prey below wakes it, and with no room the lantern sleeps on (a lantern that is
     * broken wakes whatever this says). The Chainwarden is too wide for a corridor one block across.
     */
    default boolean hasRoom(ServerLevel level, BlockPos lantern, BlockState state) {
        return true;
    }

    /**
     * Called on the mob just made in its lantern's place, before it joins the level: its feet are at the
     * bottom centre of the block the lantern was in, any data kept from its last time out is loaded and the
     * block is already gone (or about to be, when it was broken).
     *
     * @param lantern where the lantern was
     * @param state the lantern as it was: hanging or standing, and for a copper one how weathered
     * @param prey what woke it, to go for; null when nothing did (the block was broken by something that is no prey)
     */
    void woken(BlockPos lantern, BlockState state, LivingEntity prey);
}
