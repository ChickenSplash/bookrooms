package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.client.GlyphBurst;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
//? if >1.21.1
import net.minecraft.client.particle.ParticleResources;
//? if >1.21.1
import net.minecraft.client.particle.SingleQuadParticle;
//? if >1.21.1
import net.minecraft.core.Registry;
//? if >1.21.1
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
//? if >1.21.1
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The coloured glyph ({@link Content#GLYPH}): the game's own enchanting glyph particle, made by its own
 * provider (so the same pictures and flight), then tinted with the colour the server sent. One sent less than opaque bursts outwards (see {@link GlyphBurstMixin}).
 */
//? if >1.21.1 {
@Mixin(ParticleResources.class)
abstract class GlyphParticleMixin {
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
            if (option.getAlpha() < 1 && particle instanceof GlyphBurst burst) burst.bookrooms$burst();
            return particle;
        };
        Registry.register(registry, ResourceKey.create(registry.key(), Content.GLYPH), glyph);
    }
}
//?} else {
/*@Mixin(net.minecraft.client.particle.ParticleEngine.class)
abstract class GlyphParticleMixin {
    // Before 1.21.2 the providers are made by the particle engine; the enchanting glyph's sprites are kept by its id.
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private java.util.Map<Identifier, ? extends net.minecraft.client.particle.SpriteSet> spriteSets;

    @org.spongepowered.asm.mixin.Shadow
    private <T extends net.minecraft.core.particles.ParticleOptions> void register(net.minecraft.core.particles.ParticleType<T> type,
            ParticleProvider<T> provider) {}

    @Inject(method = "registerProviders", at = @At("TAIL"))
    private void bookrooms$glyph(CallbackInfo ci) {
        net.minecraft.client.particle.SpriteSet sprites = spriteSets.get(Identifier.withDefaultNamespace("enchant"));
        if (sprites == null) return;
        //? if >1.20.1 {
        ParticleProvider<SimpleParticleType> enchant = new net.minecraft.client.particle.FlyTowardsPositionParticle.EnchantProvider(sprites);
        //?} else
        //ParticleProvider<SimpleParticleType> enchant = new net.minecraft.client.particle.EnchantmentTableParticle.Provider(sprites);
        ParticleProvider<ColorParticleOption> glyph = (option, level, x, y, z, xd, yd, zd) -> {
            Particle particle = enchant.createParticle(ParticleTypes.ENCHANT, level, x, y, z, xd, yd, zd);
            if (particle != null) {
                // A little light and shade from glyph to glyph, as the game's own have.
                float shade = 0.75f + level.random.nextFloat() * 0.25f;
                particle.setColor(option.getRed() * shade, option.getGreen() * shade, option.getBlue() * shade);
            }
            if (option.getAlpha() < 1 && particle instanceof GlyphBurst burst) burst.bookrooms$burst();
            return particle;
        };
        register(Content.glyphType(), glyph);
    }
}
*///?}
