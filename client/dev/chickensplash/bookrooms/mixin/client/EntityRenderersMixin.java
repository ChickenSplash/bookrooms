package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.archivist.ArchivistEntity;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.book.HealingPaper;
import dev.chickensplash.bookrooms.lantern.ChainwardenEntity;
import dev.chickensplash.bookrooms.lantern.MarionetteEntity;
import dev.chickensplash.bookrooms.lantern.SoulwickEntity;
import dev.chickensplash.bookrooms.client.ArchivistRenderer;
import dev.chickensplash.bookrooms.client.BookRenderer;
import dev.chickensplash.bookrooms.client.ChainwardenRenderer;
import dev.chickensplash.bookrooms.client.MarionetteRenderer;
import dev.chickensplash.bookrooms.client.SoulwickRenderer;
//? if >1.21.1
import net.minecraft.core.Registry;
//? if >1.21.1
import net.minecraft.core.WritableRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >1.21.1
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mod's mobs' renderers, in the game's own renderer registry (keyed by the entity's id), on both loaders. */
@Mixin(EntityRenderers.class)
abstract class EntityRenderersMixin {
    //? if >1.21.1 {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void bookrooms$book(WritableRegistry<EntityRendererProvider<?>> registry, CallbackInfo ci) {
        EntityRendererProvider<BookEntity> book = BookRenderer::new;
        Registry.register(registry, Content.BOOK, book);
        EntityRendererProvider<HealingPaper> paper = ThrownItemRenderer::new;
        Registry.register(registry, Content.HEALING_PAPER, paper);
        EntityRendererProvider<ArchivistEntity> archivist = ArchivistRenderer::new;
        Registry.register(registry, Content.ARCHIVIST, archivist);
        EntityRendererProvider<ChainwardenEntity> chainwarden = ChainwardenRenderer::new;
        Registry.register(registry, Content.CHAINWARDEN, chainwarden);
        EntityRendererProvider<MarionetteEntity> marionette = MarionetteRenderer::new;
        Registry.register(registry, Content.MARIONETTE, marionette);
        EntityRendererProvider<SoulwickEntity> soulwick = SoulwickRenderer::new;
        Registry.register(registry, Content.SOULWICK, soulwick);
    }
    //?} else {
    /*@org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private static java.util.Map<net.minecraft.world.entity.EntityType<?>, EntityRendererProvider<?>> PROVIDERS;

    // Before 1.21.2 they are kept by entity type: put in each time the renderers are made (on every resource reload).
    @Inject(method = "createEntityRenderers", at = @At("HEAD"))
    private static void bookrooms$renderers(EntityRendererProvider.Context context,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<?> cir) {
        EntityRendererProvider<BookEntity> book = BookRenderer::new;
        PROVIDERS.put(Content.bookType(), book);
        EntityRendererProvider<HealingPaper> paper = ThrownItemRenderer::new;
        PROVIDERS.put(Content.healingPaperType(), paper);
        EntityRendererProvider<ArchivistEntity> archivist = ArchivistRenderer::new;
        PROVIDERS.put(Content.archivistType(), archivist);
        EntityRendererProvider<ChainwardenEntity> chainwarden = ChainwardenRenderer::new;
        PROVIDERS.put(Content.chainwardenType(), chainwarden);
        EntityRendererProvider<MarionetteEntity> marionette = MarionetteRenderer::new;
        PROVIDERS.put(Content.marionetteType(), marionette);
        EntityRendererProvider<SoulwickEntity> soulwick = SoulwickRenderer::new;
        PROVIDERS.put(Content.soulwickType(), soulwick);
    }
    *///?}
}
