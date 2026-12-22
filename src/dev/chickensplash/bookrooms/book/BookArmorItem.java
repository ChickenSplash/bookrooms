package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.Bookrooms;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.component.ItemAttributeModifiers;
//?}

/**
 * Armour for a claimed flying book, in the horse's kinds with the horse's figures: put on by using it on the book, or
 * from the staff's menu (see {@link BooksMenu}). The book wears it in its body slot, so the game applies its attributes,
 * saves it, tells the client and drops it when the book dies. It takes no wear, as a horse's.
 */
public final class BookArmorItem extends Item {
    public enum Kind {
        LEATHER(3, 0, 0), COPPER(4, 0, 0), IRON(5, 0, 0), GOLDEN(7, 0, 0), DIAMOND(11, 2, 0), NETHERITE(19, 3, 0.1);

        final double armor, toughness, knockbackResistance;

        Kind(double armor, double toughness, double knockbackResistance) {
            this.armor = armor;
            this.toughness = toughness;
            this.knockbackResistance = knockbackResistance;
        }

        /** Its name in ids and language keys. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Its item's id. */
        public Identifier id() {
            return Bookrooms.id(key() + "_book_armor");
        }
    }

    public final Kind kind;

    public BookArmorItem(Kind kind, Properties properties) {
        //? if >=1.20.5
        super(properties.stacksTo(1).attributes(attributes(kind)));
        //? else
        //super(properties.stacksTo(1));
        this.kind = kind;
    }

    /** The kind of book armour this is, or null for anything else. */
    public static Kind kind(ItemStack stack) {
        return stack.getItem() instanceof BookArmorItem armor ? armor.kind : null;
    }

    //? if >=1.20.5 {
    private static ItemAttributeModifiers attributes(Kind kind) {
        var all = ItemAttributeModifiers.builder()
            .add(Attributes.ARMOR, modifier(kind.armor), EquipmentSlotGroup.BODY);
        if (kind.toughness > 0) all.add(Attributes.ARMOR_TOUGHNESS, modifier(kind.toughness), EquipmentSlotGroup.BODY);
        if (kind.knockbackResistance > 0) all.add(Attributes.KNOCKBACK_RESISTANCE, modifier(kind.knockbackResistance), EquipmentSlotGroup.BODY);
        return all.build();
    }

    private static AttributeModifier modifier(double amount) {
        return new AttributeModifier(Bookrooms.id("book_armor"), amount, AttributeModifier.Operation.ADD_VALUE);
    }
    //?} else {
    /*private static final java.util.UUID MODIFIER = java.util.UUID.fromString("5b0d6d1e-6f0b-4f0e-9a53-8c1c5b1f7a20");

    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute, AttributeModifier> getDefaultAttributeModifiers(net.minecraft.world.entity.EquipmentSlot slot) {
        if (slot != dev.chickensplash.bookrooms.compat.Compat.BODY) return super.getDefaultAttributeModifiers(slot);
        var all = com.google.common.collect.ImmutableMultimap.<net.minecraft.world.entity.ai.attributes.Attribute, AttributeModifier>builder()
            .put(Attributes.ARMOR, modifier(kind.armor));
        if (kind.toughness > 0) all.put(Attributes.ARMOR_TOUGHNESS, modifier(kind.toughness));
        if (kind.knockbackResistance > 0) all.put(Attributes.KNOCKBACK_RESISTANCE, modifier(kind.knockbackResistance));
        return all.build();
    }

    private static AttributeModifier modifier(double amount) {
        return new AttributeModifier(MODIFIER, "Book armor", amount, AttributeModifier.Operation.ADDITION);
    }
    *///?}
}
