package dev.chickensplash.bookrooms.mixin;

// 1.21.1 only, whose trades are code (on 26.4 they are data: data/*/villager_trade, written by tools/trades.py).
// The build names this mixin in the mixin config only where it has a body (buildSrc's bookrooms.gradle.kts).
//? if <=1.21.1 {
/*import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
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
@Mixin(VillagerTrades.EnchantBookForEmeralds.class)
abstract class LibrarianTradesMixin {
    @Shadow
    @Final
    private TagKey<Enchantment> tradeableEnchantments;

    @Unique
    private static final TagKey<Enchantment> LIBRARY_TRADES =
        TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(Bookrooms.ID, "library_trades"));

    @Redirect(method = "getOffer", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/world/entity/npc/VillagerTrades$EnchantBookForEmeralds;tradeableEnchantments:Lnet/minecraft/tags/TagKey;"))
    private TagKey<Enchantment> bookrooms$library(VillagerTrades.EnchantBookForEmeralds trade, Entity trader, RandomSource random) {
        boolean inside = trader.level().dimension() == Bookrooms.DIMENSION;
        return inside && tradeableEnchantments == EnchantmentTags.TRADEABLE ? LIBRARY_TRADES : tradeableEnchantments;
    }
}
*///?}
