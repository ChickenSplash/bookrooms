package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.archivist.ArchivistEntity;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.lantern.ChainwardenEntity;
import dev.chickensplash.bookrooms.lantern.MarionetteEntity;
import dev.chickensplash.bookrooms.lantern.SoulwickEntity;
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
        Registry.register(registry, Content.BOOK, book);
        EntityRendererProvider<ArchivistEntity> archivist = ArchivistRenderer::new;
        Registry.register(registry, Content.ARCHIVIST, archivist);
        EntityRendererProvider<ChainwardenEntity> chainwarden = ChainwardenRenderer::new;
        Registry.register(registry, Content.CHAINWARDEN, chainwarden);
        EntityRendererProvider<MarionetteEntity> marionette = MarionetteRenderer::new;
        Registry.register(registry, Content.MARIONETTE, marionette);
        EntityRendererProvider<SoulwickEntity> soulwick = SoulwickRenderer::new;
        Registry.register(registry, Content.SOULWICK, soulwick);
    }
}
