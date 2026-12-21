package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.compat.ItemData;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >1.21.1
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A book nest in the hand: says how many books are in it, as a bee nest says how many bees. */
public final class BookNestItem extends BlockItem {
    public BookNestItem(Block block, Properties properties) {
        super(block, properties);
    }

    //? if >1.21.1 {
    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
    //?} else {
    /*@Override
    //? if >=1.20.5 {
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    //?} else
    //public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, List<Component> tooltip, TooltipFlag flag) {
        Consumer<Component> lines = tooltip::add;
    *///?}
        int books = ItemData.books(stack).size();
        lines.accept(Component.translatable("item.bookrooms.book_nest.books", books, BookNestBlockEntity.MAX).withStyle(ChatFormatting.GRAY));
    }
}
