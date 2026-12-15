package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A book nest burns exactly as a bookshelf does (30 to catch, 20 to burn away), the same way on both loaders. */
@Mixin(FireBlock.class)
abstract class FireBlockMixin {
    @Inject(method = "getIgniteOdds(Lnet/minecraft/world/level/block/state/BlockState;)I", at = @At("HEAD"), cancellable = true)
    private void bookrooms$ignite(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (state.is(Bookrooms.nestBlock())) cir.setReturnValue(30);
    }

    @Inject(method = "getBurnOdds", at = @At("HEAD"), cancellable = true)
    private void bookrooms$burn(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (state.is(Bookrooms.nestBlock())) cir.setReturnValue(20);
    }
}
