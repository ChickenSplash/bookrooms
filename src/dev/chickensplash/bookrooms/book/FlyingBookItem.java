package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.compat.Compat;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A flying book in the hand, as an axolotl in its bucket: used on a block it flies off from there, claimed at once
 * for the player it is bound to, if it was one of their books (see {@link BookEntity#toItem}), else for whoever used
 * it, unless that player already has BookEntity.MAX_PER_PLAYER. It keeps the item's enchantments, which work on its
 * pecks as they would on a sword (it takes a sword's: #minecraft:enchantable/melee_weapon), name and ribbon.
 */
public final class FlyingBookItem extends Item {
    public FlyingBookItem(Properties properties) {
        super(properties);
    }

    //? if <1.21.2 {
    /*@Override
    public int getEnchantmentValue() {
        return 14;
    }
    *///?}

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        UUID owner = BookEntity.boundOwner(stack);
        if (owner == null && player != null) owner = player.getUUID();
        if (owner != null && BookStaffItem.full(level, owner)) {
            if (player != null) Compat.overlay(player, Component.translatable("bookrooms.staff.too_many", BookEntity.MAX_PER_PLAYER));
            return InteractionResult.FAIL;
        }
        BlockPos clicked = context.getClickedPos();
        // In the block's own space when it has no shape to stand on (grass, snow), else against the face clicked.
        BlockPos at = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(context.getClickedFace());
        BookEntity book = Content.bookType().spawn(level, at, EntitySpawnReason.SPAWN_ITEM_USE);
        if (book == null) return InteractionResult.FAIL;
        book.placed(stack, owner, owner != null ? level.getServer().getPlayerList().getPlayer(owner) : null);
        Compat.consume(stack, 1, player);
        level.playSound(null, at, Compat.sound(SoundEvents.BOOK_PAGE_TURN), SoundSource.NEUTRAL, 1f, 1f);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        return InteractionResult.SUCCESS;
    }
}
