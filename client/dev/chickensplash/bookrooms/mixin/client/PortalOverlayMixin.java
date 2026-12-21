package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.client.PortalOverlay;
//? if >1.21.1 {
import net.minecraft.client.gui.Hud;
//?} else
//import net.minecraft.client.gui.Gui;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The swirl drawn over the screen while waiting in a portal. */
//? if >1.21.1 {
@Mixin(Hud.class)
abstract class PortalOverlayMixin {
    @ModifyArg(method = "extractPortalOverlay", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/BlockStateModelSet;getParticleMaterial(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/sprite/Material$Baked;"))
//?} else {
/*@Mixin(Gui.class)
abstract class PortalOverlayMixin {
    @ModifyArg(method = "renderPortalOverlay", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/BlockModelShaper;getParticleIcon(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
*///?}
    private BlockState bookrooms$portal(BlockState vanilla) {
        return PortalOverlay.waiting(vanilla);
    }
}
