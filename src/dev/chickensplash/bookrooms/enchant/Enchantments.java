package dev.chickensplash.bookrooms.enchant;

// Before 1.21 only, where enchantments are code: from 1.21 they are data (data/bookrooms/enchantment/).
//? if <1.21 {
/*import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.book.BookEntity;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

// The mod's four enchantments as code, each as its 26.4 data has it: Venom, Withering and Frostbite,
// which apply their effect to whatever a sword (or a book's peck) hits in melee, and Thick Pages, a flying book's health.
// None turns up in the enchanting table, in random loot or in trades: only in the library's loot and its
// librarians' trades (#bookrooms:library_loot, #bookrooms:library_trades), as on 26.4.
public final class Enchantments {
    private Enchantments() {}

    public static List<Content.Entry<Enchantment>> entries() {
        return List.of(
            entry("venom", () -> new Affliction((target, level) ->
                target.addEffect(new MobEffectInstance(MobEffects.POISON, ticks(4.5 + 5.0 * (level - 1)), 0)))),
            entry("withering", () -> new Affliction((target, level) ->
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks(3.5 + 4.0 * (level - 1)), 1)))),
            entry("frostbite", () -> new Affliction((target, level) -> {
                dev.chickensplash.bookrooms.compat.Compat.freeze(target, target.getTicksRequiredToFreeze());
                target.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.get(Bookrooms.id("freezing")), ticks(4.0 + 4.0 * (level - 1)), 0));
            })),
            entry("thick_pages", () -> new ForBooks(4, 10)),
            entry("fresh_ink", () -> new ForBooks(2, 20)));
    }

    private static Content.Entry<Enchantment> entry(String name, java.util.function.Supplier<Enchantment> value) {
        return new Content.Entry<>(Registries.ENCHANTMENT, Bookrooms.id(name), value);
    }

    // Seconds as ticks, as the game rounds an effect's duration in the 26.4 data.
    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    // Kept out of the enchanting table, random loot and trades (isDiscoverable, isTradeable). Rare: as weight 2.
    private abstract static class Hidden extends Enchantment {
        Hidden(EnchantmentCategory category, EquipmentSlot... slots) {
            super(Rarity.RARE, category, slots);
        }

        @Override
        public boolean isDiscoverable() {
            return false;
        }

        @Override
        public boolean isTradeable() {
            return false;
        }
    }

    // Thick Pages (up to IV) and Fresh Ink (up to II), on a flying book only. They do nothing themselves: BookEntity reads their levels.
    private static final class ForBooks extends Hidden {
        private final int levels, cost;

        ForBooks(int levels, int cost) {
            super(EnchantmentCategory.WEAPON, EquipmentSlot.MAINHAND);
            this.levels = levels;
            this.cost = cost;
        }

        @Override
        public boolean canEnchant(ItemStack stack) {
            return stack.getItem() instanceof dev.chickensplash.bookrooms.book.FlyingBookItem;
        }

        @Override
        public int getMaxLevel() {
            return levels;
        }

        @Override
        public int getMinCost(int level) {
            return 10 + cost * (level - 1);
        }

        @Override
        public int getMaxCost(int level) {
            return 60 + cost * (level - 1);
        }
    }

    // Venom, Withering and Frostbite: up to II, on swords, one at most (with Fire Aspect, #bookrooms:exclusive_set/affliction).
    private static final class Affliction extends Hidden {
        private final BiConsumer<LivingEntity, Integer> effect;

        Affliction(BiConsumer<LivingEntity, Integer> effect) {
            super(EnchantmentCategory.WEAPON, EquipmentSlot.MAINHAND);
            this.effect = effect;
        }

        @Override
        public int getMaxLevel() {
            return 2;
        }

        @Override
        public int getMinCost(int level) {
            return 10 + 20 * (level - 1);
        }

        @Override
        public int getMaxCost(int level) {
            return 60 + 20 * (level - 1);
        }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            return super.checkCompatibility(other) && !BuiltInRegistries.ENCHANTMENT.wrapAsHolder(other).is(BookEntity.ABILITIES);
        }

        // After a hit in melee. The game calls this for whatever the attacker wears and holds (and a player's
        // main hand twice), and for an arrow's owner too: only the held weapon's counts, and twice is the same as once.
        @Override
        public void doPostAttack(LivingEntity attacker, Entity target, int level) {
            if (attacker.level().isClientSide() || !(target instanceof LivingEntity living)) return;
            if (EnchantmentHelper.getItemEnchantmentLevel(this, attacker.getMainHandItem()) != level) return;
            effect.accept(living, level);
        }
    }
}
*///?}
