package dev.chickensplash.bookrooms.mixin.client;

// After 1.20.1 only: 1.20.1's loading screen has no portal swirl behind it. The build names this mixin in the
// mixin config only where it has a body (buildSrc's bookrooms.gradle.kts).
//? if >1.20.1 {
import dev.chickensplash.bookrooms.client.PortalOverlay;
//? if >1.21.1 {
import net.minecraft.client.gui.screens.LevelLoadingScreen;
//?} else
//import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game gives the portal loading screen only to trips to and from the nether: give it to the Bookrooms too. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "determineLevelLoadingReason", at = @At("HEAD"), cancellable = true)
    private void bookrooms$reason(boolean dead, ResourceKey<Level> from, ResourceKey<Level> to,
    //? if >1.21.1 {
            CallbackInfoReturnable<LevelLoadingScreen.Reason> cir) {
        if (!dead && PortalOverlay.travelling(from, to)) cir.setReturnValue(LevelLoadingScreen.Reason.NETHER_PORTAL);
    //?} else {
            /*CallbackInfoReturnable<ReceivingLevelScreen.Reason> cir) {
        if (!dead && PortalOverlay.travelling(from, to)) cir.setReturnValue(ReceivingLevelScreen.Reason.NETHER_PORTAL);
    *///?}
    }
}
//?}
