package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.archivist.Archivists;
import dev.chickensplash.bookrooms.book.Nests;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every game event (the noises a sculk sensor hears) goes past the book nests too. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    //? if >1.20.1 {
    @Inject(method = "gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
        at = @At("HEAD"))
    private void bookrooms$heard(Holder<GameEvent> event, Vec3 at, GameEvent.Context context, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
        at = @At("HEAD"))
    private void bookrooms$heard(GameEvent event, Vec3 at, GameEvent.Context context, CallbackInfo ci) {
    *///?}
        if (event == GameEvent.BLOCK_DESTROY) Nests.broken((ServerLevel) (Object) this, at, context);
    }

    /** Every block change on the server, whatever made it: the Archivists count the bookshelves lost. */
    //? if >1.21.1
    @Inject(method = "updatePOIOnBlockStateChange", at = @At("HEAD"))
    //? else
    //@Inject(method = "onBlockStateChange", at = @At("HEAD"))
    private void bookrooms$changed(BlockPos pos, BlockState from, BlockState to, CallbackInfo ci) {
        Archivists.changed((ServerLevel) (Object) this, pos, from, to);
    }
}
