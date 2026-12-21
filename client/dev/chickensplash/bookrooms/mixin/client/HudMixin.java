package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.client.PortalOverlay;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The swirl drawn over the screen while waiting in a portal. */
@Mixin(Hud.class)
abstract class HudMixin {
    @ModifyArg(method = "extractPortalOverlay", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/BlockStateModelSet;getParticleMaterial(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/sprite/Material$Baked;"))
    private BlockState bookrooms$portal(BlockState vanilla) {
        return PortalOverlay.waiting(vanilla);
    }
}
