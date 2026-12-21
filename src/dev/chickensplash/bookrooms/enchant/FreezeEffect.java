package dev.chickensplash.bookrooms.enchant;

// From 1.21, where enchantments are data (before, Frostbite does this itself: enchant/Enchantments).
//? if >=1.21 {
import dev.chickensplash.bookrooms.compat.Compat;
import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

/**
 * The enchantment effect {@code bookrooms:freeze}: freezes the entity right through at once, as if it
 * had stood in powder snow for the 7 seconds that takes. Frostbite (data/bookrooms/enchantment/frostbite.json)
 * follows it with the game's Freezing effect, which keeps the entity frozen (and so hurt and slowed)
 * for as long as it lasts; alone, the frost would start thawing on the next tick. Entities the game
 * won't freeze (strays, polar bears, anything on fire) are left alone, as by powder snow.
 */
public final class FreezeEffect implements EnchantmentEntityEffect {
    public static final FreezeEffect INSTANCE = new FreezeEffect();
    public static final MapCodec<FreezeEffect> CODEC = MapCodec.unit(INSTANCE);

    private FreezeEffect() {}

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
        Compat.freeze(entity, entity.getTicksRequiredToFreeze());
    }

    @Override
    public MapCodec<FreezeEffect> codec() {
        return CODEC;
    }
}
//?}
