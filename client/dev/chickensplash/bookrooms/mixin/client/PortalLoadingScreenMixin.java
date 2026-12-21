package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.client.PortalOverlay;
//? if >1.21.1 {
import net.minecraft.client.gui.screens.LevelLoadingScreen;
//?} else
//import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The swirl behind the loading screen after going through a portal. */
//? if >1.21.1 {
@Mixin(LevelLoadingScreen.class)
//?} else
//@Mixin(ReceivingLevelScreen.class)
abstract class PortalLoadingScreenMixin {
    @Shadow
    private TextureAtlasSprite cachedNetherPortalSprite;

    /** The screen can be reused from one trip to the next, so look the sprite up afresh. */
    @Inject(method = "getNetherPortalSprite", at = @At("HEAD"))
    private void bookrooms$forget(CallbackInfoReturnable<TextureAtlasSprite> cir) {
        cachedNetherPortalSprite = null;
    }

    @ModifyArg(method = "getNetherPortalSprite", at = @At(value = "INVOKE",
        //? if >1.21.1 {
        target = "Lnet/minecraft/client/renderer/block/BlockStateModelSet;getParticleMaterial(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/sprite/Material$Baked;"))
        //?} else
        //target = "Lnet/minecraft/client/renderer/block/BlockModelShaper;getParticleIcon(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private BlockState bookrooms$portal(BlockState vanilla) {
        return PortalOverlay.pick(vanilla);
    }
}
