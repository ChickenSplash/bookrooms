package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.Content;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * A bookshelf with flying books living in it, as a bee nest has bees: it looks and behaves like a plain
 * bookshelf, and keeps its books in a {@link BookNestBlockEntity}. A plain bookshelf becomes one when a
 * book moves in and turns back when the last one leaves. Broken with Silk Touch it keeps its books;
 * broken any other way they all come out after whoever did it (the vanilla bee nest's rules).
 */
public final class BookNestBlock extends Block implements EntityBlock {
    public BookNestBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BookNestBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != Content.nestType()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BookNestBlockEntity>) BookNestBlockEntity::serverTick;
    }

    /** In creative nothing drops, so the books just come out. */
    @Override
    //? if >1.20.1 {
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    //?} else
    //public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && player.isCreative() && level.getBlockEntity(pos) instanceof BookNestBlockEntity nest) {
            nest.releaseAll(server, null);
        }
        //? if >1.20.1 {
        return super.playerWillDestroy(level, pos, state, player);
        //?} else
        //super.playerWillDestroy(level, pos, state, player);
    }

    /** Broken by a player with a tool: without Silk Touch the books come out first, after them (as BeehiveBlock does). */
    //? if >1.21.1 {
    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        if (blockEntity instanceof BookNestBlockEntity nest && !silkTouch(tool)) nest.releaseAll(level, player);
    //?} else {
    /*@Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer by && blockEntity instanceof BookNestBlockEntity nest
            && !silkTouch(tool)) nest.releaseAll(server, by);
    *///?}
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    /** Broken by anything else that drops things (an explosion): the books come out. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        Entity breaker = params.getOptionalParameter(LootContextParams.THIS_ENTITY);
        if (!(breaker instanceof Player) && params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BookNestBlockEntity nest) {
            nest.releaseAll(params.getLevel(), breaker instanceof LivingEntity living ? living : null);
        }
        return super.getDrops(state, params);
    }

    /** The same enchantment tag that keeps bees in their nest (before 1.21, Silk Touch, which is all it holds). */
    public static boolean silkTouch(ItemStack tool) {
        //? if >=1.21 {
        return tool != null && EnchantmentHelper.hasTag(tool, EnchantmentTags.PREVENTS_BEE_SPAWNS_WHEN_MINING);
        //?} else
        //return tool != null && EnchantmentHelper.hasSilkTouch(tool);
    }
}
