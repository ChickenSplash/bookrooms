package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.book.BookEntity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player's flying books in Follow go with them when they teleport: through a portal, by command or by ender pearl. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Unique private List<BookEntity> bookrooms$following;

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"))
    private void bookrooms$before(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        bookrooms$following = BookEntity.following((ServerPlayer) (Object) this);
    }

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("RETURN"))
    private void bookrooms$after(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        List<BookEntity> books = bookrooms$following;
        bookrooms$following = null;
        if (books == null || books.isEmpty()) return;
        ServerPlayer player = cir.getReturnValue() != null ? cir.getReturnValue() : (ServerPlayer) (Object) this;
        BookEntity.travel(player, books);
    }
}
