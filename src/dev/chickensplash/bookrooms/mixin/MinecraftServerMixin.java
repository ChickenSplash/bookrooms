package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.book.BookLedger;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The ledger of claimed books is saved with the world: at each autosave, /save-all and when the server stops. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "saveAllChunks", at = @At("HEAD"))
    private void bookrooms$books(boolean quiet, boolean flush, boolean force, CallbackInfoReturnable<Boolean> cir) {
        BookLedger.save((MinecraftServer) (Object) this);
    }
}
