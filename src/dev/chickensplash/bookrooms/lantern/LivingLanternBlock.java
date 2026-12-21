package dev.chickensplash.bookrooms.lantern;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.book.BookNestBlock;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * A lantern that is a monster asleep: it looks and behaves exactly like the lantern it copies, and its
 * {@link LivingLanternBlockEntity} watches the air below it. When prey (see {@link Library#isPrey}) comes
 * under it, it turns into its mob ({@link Lanterns#wake}); the mob turns back into the block when it has
 * nothing left to kill ({@link Lanterns#hang}). Breaking it wakes it too, after whoever did it; only
 * Silk Touch takes it asleep.
 */
public class LivingLanternBlock extends LanternBlock implements EntityBlock {
    private final Supplier<? extends EntityType<? extends Mob>> mob;

    public LivingLanternBlock(Properties properties, Supplier<? extends EntityType<? extends Mob>> mob) {
        super(properties);
        this.mob = mob;
    }

    /** The mob this lantern is. */
    public EntityType<? extends Mob> mob() {
        return mob.get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LivingLanternBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != Content.lanternType()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<LivingLanternBlockEntity>) LivingLanternBlockEntity::serverTick;
    }

    /**
     * Broken by a player, with any tool or none, in any game mode: without Silk Touch it wakes, after them.
     * (Not playerDestroy, as the book nest uses: a lantern broken by hand drops nothing, so that is never called.)
     */
    @Override
    //? if >1.20.1 {
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    //?} else
    //public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && !BookNestBlock.silkTouch(player.getMainHandItem())) {
            Lanterns.wake(server, pos, state, player, false);
        }
        //? if >1.20.1 {
        return super.playerWillDestroy(level, pos, state, player);
        //?} else
        //super.playerWillDestroy(level, pos, state, player);
    }

    /** Broken by anything else (its ceiling gone, an explosion, a piston): it wakes. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        Entity breaker = params.getOptionalParameter(LootContextParams.THIS_ENTITY);
        if (!(breaker instanceof Player)) {
            BlockPos pos = BlockPos.containing(params.getParameter(LootContextParams.ORIGIN));
            Lanterns.wake(params.getLevel(), pos, state, params.getOptionalParameter(LootContextParams.BLOCK_ENTITY),
                breaker instanceof LivingEntity living ? living : null, false);
        }
        return super.getDrops(state, params);
    }
}
