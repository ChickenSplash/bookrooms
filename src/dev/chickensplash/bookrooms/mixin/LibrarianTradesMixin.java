package dev.chickensplash.bookrooms.mixin;

// 1.21.1 and before, whose trades are code (on 26.4 they are data: data/*/villager_trade, written by tools/trades.py).
// The build names this mixin in the mixin config only where it has a body (buildSrc's bookrooms.gradle.kts).
//? if <=1.21.1 {
/*import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
//? if >=1.21
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.enchantment.Enchantment;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// A librarian's enchanted-book trade rolled in the Bookrooms picks from #bookrooms:library_trades instead of the
// game's #minecraft:tradeable, as the 26.x data does: the same four trades (levels 1 to 4), the same prices.
// The trade rebalance's per-biome trades (other tags) are left alone, as there.
//? if >1.20.1 {
@Mixin(VillagerTrades.EnchantBookForEmeralds.class)
//?} else
//@Mixin(targets = "net.minecraft.world.entity.npc.VillagerTrades$EnchantBookForEmeralds")
abstract class LibrarianTradesMixin {
    @Unique
    private static final TagKey<Enchantment> LIBRARY_TRADES =
        TagKey.create(Registries.ENCHANTMENT, Bookrooms.id("library_trades"));
    //? if >=1.21 {

    @Shadow
    @Final
    private TagKey<Enchantment> tradeableEnchantments;

    @Redirect(method = "getOffer", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/world/entity/npc/VillagerTrades$EnchantBookForEmeralds;tradeableEnchantments:Lnet/minecraft/tags/TagKey;"))
    private TagKey<Enchantment> bookrooms$library(VillagerTrades.EnchantBookForEmeralds trade, Entity trader, RandomSource random) {
        boolean inside = trader.level().dimension() == Bookrooms.DIMENSION;
        return inside && tradeableEnchantments == EnchantmentTags.TRADEABLE ? LIBRARY_TRADES : tradeableEnchantments;
    }
    //?} else {
    /^// Before 1.21 the trade picks from every enchantment the game calls tradeable, which none of the mod's is:
    // in the Bookrooms, from the library's tag instead.
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "getOffer", at = @At("STORE"), ordinal = 0)
    private java.util.List<Enchantment> bookrooms$library(java.util.List<Enchantment> tradeable, Entity trader, RandomSource random) {
        if (trader.level().dimension() != Bookrooms.DIMENSION) return tradeable;
        var library = net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.getTag(LIBRARY_TRADES);
        if (library.isEmpty()) return tradeable;
        java.util.List<Enchantment> out = library.get().stream().map(net.minecraft.core.Holder::value).toList();
        return out.isEmpty() ? tradeable : out;
    }
    ^///?}
}
*///?}
