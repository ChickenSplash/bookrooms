package dev.chickensplash.bookrooms.compat;

import dev.chickensplash.bookrooms.Content;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;
//?} else {
/*import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
*///?}

/**
 * What the mod keeps on an item: its custom data, name, lore, enchantments and a nest's books. From 1.20.5 an
 * item holds these as components; before, in its NBT tag (a nest's books under BlockEntityTag, where the game
 * hands them to the block entity when the nest is placed).
 */
public final class ItemData {
    private ItemData() {}

    /** A copy of the item's custom data (empty if it has none). */
    public static CompoundTag customData(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        //?} else {
        /*CompoundTag tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.copy();
        *///?}
    }

    public static void setCustomData(ItemStack stack, CompoundTag data) {
        //? if >=1.20.5 {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        //?} else {
        /*CompoundTag tag = stack.getOrCreateTag();
        for (String key : data.getAllKeys()) tag.put(key, data.get(key).copy());
        *///?}
    }

    /** The name it was given (an anvil's, say), or null. */
    public static Component customName(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.get(DataComponents.CUSTOM_NAME);
        //?} else
        //return stack.hasCustomHoverName() ? stack.getHoverName() : null;
    }

    public static void setCustomName(ItemStack stack, Component name) {
        //? if >=1.20.5 {
        stack.set(DataComponents.CUSTOM_NAME, name);
        //?} else
        //stack.setHoverName(name);
    }

    /** The colour of the tinted layer of its picture (assets/bookrooms/items/flying_book.json). Before 1.21.4 items have no such tint: it stays as painted. */
    public static void setTint(ItemStack stack, int rgb) {
        //? if >=1.21.4
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(List.of(), List.of(), List.of(), List.of(0xFF000000 | rgb)));
    }

    /** Lines under the item's name. */
    public static void setLore(ItemStack stack, List<Component> lines) {
        //? if >=1.20.5 {
        stack.set(DataComponents.LORE, new ItemLore(lines));
        //?} else {
        /*ListTag lore = new ListTag();
        for (Component line : lines) lore.add(StringTag.valueOf(Component.Serializer.toJson(line)));
        stack.getOrCreateTagElement("display").put("Lore", lore);
        *///?}
    }

    /** Its enchantments and their levels, in order: those stored in an enchanted book, or those on the item itself. */
    public static Map<Holder<Enchantment>, Integer> enchantments(ItemStack stack, boolean stored) {
        Map<Holder<Enchantment>, Integer> out = new LinkedHashMap<>();
        //? if >=1.20.5 {
        var enchantments = stack.getOrDefault(stored ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (var entry : enchantments.entrySet()) out.put(entry.getKey(), entry.getIntValue());
        //?} else {
        /*CompoundTag tag = stack.getTag();
        ListTag list = tag == null ? new ListTag() : tag.getList(stored ? "StoredEnchantments" : "Enchantments", Tag.TAG_COMPOUND);
        EnchantmentHelper.deserializeEnchantments(list).forEach((enchantment, level) -> out.put(BuiltInRegistries.ENCHANTMENT.wrapAsHolder(enchantment), level));
        *///?}
        return out;
    }

    public static void setEnchantments(ItemStack stack, boolean stored, Map<Holder<Enchantment>, Integer> enchantments) {
        //? if >=1.20.5 {
        var mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.forEach(mutable::set);
        stack.set(stored ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, mutable.toImmutable());
        //?} else {
        /*ListTag list = new ListTag();
        enchantments.forEach((enchantment, level) ->
            list.add(EnchantmentHelper.storeEnchantment(EnchantmentHelper.getEnchantmentId(enchantment.value()), level)));
        stack.getOrCreateTag().put(stored ? "StoredEnchantments" : "Enchantments", list);
        *///?}
    }

    /** The books a book nest item holds (see BookNestBlockEntity). */
    public static List<CompoundTag> books(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.getOrDefault(Content.booksComponent(), List.of());
        //?} else {
        /*CompoundTag entity = stack.getTagElement("BlockEntityTag");
        return entity == null ? List.of() : Tags.read(entity, "books", Content.BOOKS_CODEC).orElse(List.of());
        *///?}
    }

    public static void setBooks(ItemStack stack, List<CompoundTag> books) {
        //? if >=1.20.5 {
        stack.set(Content.booksComponent(), books);
        //?} else
        //Tags.store(stack.getOrCreateTagElement("BlockEntityTag"), "books", Content.BOOKS_CODEC, books);
    }
}
