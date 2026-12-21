package dev.chickensplash.bookrooms.enchant;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.book.BookStaffItem;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.gameevent.GameEvent;

/** Awakening: the enchantment only an enchanted book can hold, which turns the book into a flying one when used on a block. */
public final class Awakening {
    private Awakening() {}

    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT, Bookrooms.id("awakening"));

    /**
     * An enchanted book holding Awakening, used on a block, becomes a flying book there (and is used up, except
     * in creative), as a spawn egg would. It is claimed at once: for the player it is bound to, if it came from
     * one of their books (the staff, sneaking), else for whoever used it, unless that player already has
     * BookEntity.MAX_PER_PLAYER. It keeps the book's ability (Fire Aspect, Venom, Withering or Frostbite, added
     * in an anvil), name and ribbon (see {@link BookEntity#awakened}). Called for every item used on a block
     * (ItemMixin), on both sides: null for anything else, so the click goes on as it would.
     */
    public static InteractionResult use(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (stack.getItem() != Items.ENCHANTED_BOOK) return null;
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored == null || stored.keySet().stream().noneMatch(enchantment -> enchantment.is(KEY))) return null;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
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
        book.awakened(stack, owner, owner != null ? level.getServer().getPlayerList().getPlayer(owner) : null);
        stack.consume(1, player);
        level.playSound(null, at, Compat.sound(SoundEvents.BOOK_PAGE_TURN), SoundSource.NEUTRAL, 1f, 1f);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        return InteractionResult.SUCCESS;
    }
}
