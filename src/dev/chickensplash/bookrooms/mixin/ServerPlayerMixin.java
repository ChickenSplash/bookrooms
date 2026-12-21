package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.book.BookEntity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.2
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

    //? if >=1.21.2 {
    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"))
    private void bookrooms$before(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        bookrooms$leaving();
    }

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("RETURN"))
    private void bookrooms$after(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        bookrooms$arrived(cir.getReturnValue());
    }
    //?} else {
    /*// Before 1.21.2 a player goes through a portal or by ender pearl with changeDimension, and by command with
    // teleportTo (which calls changeDimension for another dimension: the inner one takes the books). In 1.20.1
    // Forge's (and so NeoForge's) player has only its own changeDimension, with a teleporter.
    //? if >1.20.1 {
    @Inject(method = "changeDimension", at = @At("HEAD"))
    //?} else if fabric
    //@Inject(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;", at = @At("HEAD"))
    //? else
    //@Inject(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraftforge/common/util/ITeleporter;)Lnet/minecraft/world/entity/Entity;", at = @At("HEAD"), remap = false)
    private void bookrooms$beforeDimension(CallbackInfoReturnable<?> cir) {
        bookrooms$leaving();
    }

    //? if >1.20.1 {
    @Inject(method = "changeDimension", at = @At("RETURN"))
    //?} else if fabric
    //@Inject(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;", at = @At("RETURN"))
    //? else
    //@Inject(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraftforge/common/util/ITeleporter;)Lnet/minecraft/world/entity/Entity;", at = @At("RETURN"), remap = false)
    private void bookrooms$afterDimension(CallbackInfoReturnable<?> cir) {
        bookrooms$arrived(null);
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At("HEAD"))
    private void bookrooms$beforeTeleport(CallbackInfoReturnable<Boolean> cir) {
        bookrooms$leaving();
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At("RETURN"))
    private void bookrooms$afterTeleport(CallbackInfoReturnable<Boolean> cir) {
        bookrooms$arrived(null);
    }
    *///?}

    @Unique
    private void bookrooms$leaving() {
        bookrooms$following = BookEntity.following((ServerPlayer) (Object) this);
    }

    /** The player is there (as the new player object, where the game makes one). */
    @Unique
    private void bookrooms$arrived(ServerPlayer arrived) {
        List<BookEntity> books = bookrooms$following;
        bookrooms$following = null;
        if (books == null || books.isEmpty()) return;
        BookEntity.travel(arrived != null ? arrived : (ServerPlayer) (Object) this, books);
    }
}
