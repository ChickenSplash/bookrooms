package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.Bookrooms;
import java.util.Collection;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts the mod's items in the creative inventory, the same way on every loader: the spawn eggs at the
 * end of Spawn Eggs, the book staff at the end of Tools and Utilities and the book nest at the end of Functional Blocks (see {@link Content#creativeItems}).
 */
@Mixin(CreativeModeTab.class)
abstract class CreativeModeTabMixin {
    @Shadow private Collection<ItemStack> displayItems;
    @Shadow private Set<ItemStack> displayItemsSearchTab;

    @Inject(method = "buildContents", at = @At("TAIL"))
    private void bookrooms$add(CreativeModeTab.ItemDisplayParameters parameters, CallbackInfo ci) {
        BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey((CreativeModeTab) (Object) this).ifPresent(key -> {
            for (ItemStack stack : Content.creativeItems(key.identifier())) {
                displayItems.add(stack);
                displayItemsSearchTab.add(stack);
            }
        });
    }
}
