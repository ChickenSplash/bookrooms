package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A book nest in the hand: says how many books are in it, as a bee nest says how many bees. */
public final class BookNestItem extends BlockItem {
    public BookNestItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        int books = stack.getOrDefault(Bookrooms.booksComponent(), List.<CompoundTag>of()).size();
        lines.accept(Component.translatable("item.bookrooms.book_nest.books", books, BookNestBlockEntity.MAX).withStyle(ChatFormatting.GRAY));
    }
}
