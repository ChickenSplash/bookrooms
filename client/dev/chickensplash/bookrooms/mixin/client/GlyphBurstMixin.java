package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.client.GlyphBurst;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An order's glyphs ({@link dev.chickensplash.bookrooms.Content#burstGlyph}): the game's own drift in to a point at
 * one speed, unlit at first. These shoot out of it, slow down, sink a little and shrink away, bright all the while.
 */
//? if >1.20.1 {
@Mixin(net.minecraft.client.particle.FlyTowardsPositionParticle.class)
//?} else
//@Mixin(net.minecraft.client.particle.EnchantmentTableParticle.class)
abstract class GlyphBurstMixin extends Particle implements GlyphBurst {
    @Shadow @Final private double xStart;
    @Shadow @Final private double yStart;
    @Shadow @Final private double zStart;
    @Unique private boolean bookrooms$bursting;

    private GlyphBurstMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Override
    public void bookrooms$burst() {
        bookrooms$bursting = true;
        // Hardly into the floor: there they would be lost.
        yd = Math.max(yd, -0.6);
        x = xo = xStart;
        y = yo = yStart;
        z = zo = zStart;
        scale(1.7f);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void bookrooms$fly(CallbackInfo ci) {
        if (!bookrooms$bursting) return;
        double done = Math.min(1, (double) age / lifetime), left = 1 - done, out = 1 - left * left * left * left;
        x = xStart + xd * out;
        y = yStart + yd * out - done * done * 0.6;
        z = zStart + zd * out;
        if (done > 0.65) scale(0.86f);
    }

    //? if >1.21.1 {
    @Inject(method = "getLightCoords", at = @At("HEAD"), cancellable = true)
    //?} else
    //@Inject(method = "getLightColor", at = @At("HEAD"), cancellable = true)
    private void bookrooms$bright(float partial, CallbackInfoReturnable<Integer> cir) {
        if (bookrooms$bursting) cir.setReturnValue(0xF000F0);
    }
}
