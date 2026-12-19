package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.mob.ArchivistEntity;
import dev.chickensplash.bookrooms.mob.BookEntity;
import dev.chickensplash.bookrooms.mob.ChainwardenEntity;
import dev.chickensplash.bookrooms.mob.MarionetteEntity;
import dev.chickensplash.bookrooms.mob.SoulwickEntity;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.client.ArchivistRenderer;
import dev.chickensplash.bookrooms.client.BookRenderer;
import dev.chickensplash.bookrooms.client.ChainwardenRenderer;
import dev.chickensplash.bookrooms.client.MarionetteRenderer;
import dev.chickensplash.bookrooms.client.SoulwickRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mod's mobs' renderers, in the game's own renderer registry (keyed by the entity's id), on both loaders. */
@Mixin(EntityRenderers.class)
abstract class EntityRenderersMixin {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void bookrooms$book(WritableRegistry<EntityRendererProvider<?>> registry, CallbackInfo ci) {
        EntityRendererProvider<BookEntity> book = BookRenderer::new;
        Registry.register(registry, Bookrooms.BOOK, book);
        EntityRendererProvider<ArchivistEntity> archivist = ArchivistRenderer::new;
        Registry.register(registry, Bookrooms.ARCHIVIST, archivist);
        EntityRendererProvider<ChainwardenEntity> chainwarden = ChainwardenRenderer::new;
        Registry.register(registry, Bookrooms.CHAINWARDEN, chainwarden);
        EntityRendererProvider<MarionetteEntity> marionette = MarionetteRenderer::new;
        Registry.register(registry, Bookrooms.MARIONETTE, marionette);
        EntityRendererProvider<SoulwickEntity> soulwick = SoulwickRenderer::new;
        Registry.register(registry, Bookrooms.SOULWICK, soulwick);
    }
}
