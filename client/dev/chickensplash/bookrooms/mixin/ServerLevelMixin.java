package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.Nests;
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
    @Inject(method = "gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
        at = @At("HEAD"))
    private void bookrooms$heard(Holder<GameEvent> event, Vec3 at, GameEvent.Context context, CallbackInfo ci) {
        Nests.heard((ServerLevel) (Object) this, event, at, context);
    }
}
