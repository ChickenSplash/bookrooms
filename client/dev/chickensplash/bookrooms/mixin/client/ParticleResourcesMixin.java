package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The coloured glyph ({@link Content#GLYPH}): the game's own enchanting glyph particle, made by its own
 * provider (so the same pictures and flight), then tinted with the colour the server sent.
 */
@Mixin(ParticleResources.class)
abstract class ParticleResourcesMixin {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    @SuppressWarnings("unchecked")
    private static void bookrooms$glyph(WritableRegistry<ParticleProvider<?>> registry, CallbackInfo ci) {
        ParticleProvider<SimpleParticleType> enchant = (ParticleProvider<SimpleParticleType>) registry.getValue(Identifier.withDefaultNamespace("enchant"));
        if (enchant == null) return;
        ParticleProvider<ColorParticleOption> glyph = (option, level, x, y, z, xd, yd, zd, random) -> {
            Particle particle = enchant.createParticle(ParticleTypes.ENCHANT, level, x, y, z, xd, yd, zd, random);
            if (particle instanceof SingleQuadParticle quad) {
                // A little light and shade from glyph to glyph, as the game's own have.
                float shade = 0.75f + random.nextFloat() * 0.25f;
                quad.setColor(option.getRed() * shade, option.getGreen() * shade, option.getBlue() * shade);
            }
            return particle;
        };
        Registry.register(registry, ResourceKey.create(registry.key(), Content.GLYPH), glyph);
    }
}
