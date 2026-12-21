package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.enchant.Awakening;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An enchanted book holding Awakening is used on a block as a spawn egg is. The game only gets here
 * once the block itself has passed on the click (or the player is sneaking), so chests, anvils and
 * chiseled bookshelves still take the book as usual.
 */
@Mixin(Item.class)
abstract class ItemMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void bookrooms$awaken(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = Awakening.use(context);
        if (result != null) cir.setReturnValue(result);
    }
}
