package dev.chickensplash.bookrooms.fabric;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.FreezeEffect;
import dev.chickensplash.bookrooms.GibberishFunction;
import dev.chickensplash.bookrooms.MazeChunkGenerator;
import dev.chickensplash.bookrooms.ZoneBiomeSource;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;

/** The mod on Fabric: registers the codecs and the portal block, and passes Fabric API's events on to {@link Bookrooms}. */
public final class FabricMod implements ModInitializer {
    @Override
    public void onInitialize() {
        Bookrooms mod = new Bookrooms();
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Bookrooms.GENERATOR, MazeChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.BIOME_SOURCE, Bookrooms.BIOMES, ZoneBiomeSource.CODEC);
        Registry.register(BuiltInRegistries.BLOCK, Bookrooms.PORTAL, mod.createPortalBlock());
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Bookrooms.BOOK, mod.createBookType());
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Bookrooms.ARCHIVIST, mod.createArchivistType());
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Bookrooms.CHAINWARDEN, mod.createChainwardenType());
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Bookrooms.MARIONETTE, mod.createMarionetteType());
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Bookrooms.SOULWICK, mod.createSoulwickType());
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.BOOK_EGG, mod.createSpawnEgg(Bookrooms.BOOK_EGG, Bookrooms.bookType()));
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.ARCHIVIST_EGG, mod.createSpawnEgg(Bookrooms.ARCHIVIST_EGG, Bookrooms.archivistType()));
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.CHAINWARDEN_EGG, mod.createSpawnEgg(Bookrooms.CHAINWARDEN_EGG, Bookrooms.chainwardenType()));
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.MARIONETTE_EGG, mod.createSpawnEgg(Bookrooms.MARIONETTE_EGG, Bookrooms.marionetteType()));
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.SOULWICK_EGG, mod.createSpawnEgg(Bookrooms.SOULWICK_EGG, Bookrooms.soulwickType()));
        Registry.register(BuiltInRegistries.BLOCK, Bookrooms.NEST, mod.createNestBlock());
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.NEST, mod.createNestItem());
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.BOOK_STAFF, mod.createBookStaff());
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Bookrooms.GLYPH, mod.createGlyphType());
        Registry.register(BuiltInRegistries.MENU, Bookrooms.BOOKS_MENU, mod.createBooksMenu());
        for (var sound : Bookrooms.SOUNDS) Registry.register(BuiltInRegistries.SOUND_EVENT, sound.location(), sound);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Bookrooms.STAFF_RECIPE, mod.createStaffRecipeSerializer());
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Bookrooms.NEST, mod.createNestType());
        Registry.register(BuiltInRegistries.BLOCK, Bookrooms.CHAINWARDEN_LANTERN, mod.createChainwardenLantern());
        Registry.register(BuiltInRegistries.BLOCK, Bookrooms.MARIONETTE_LANTERN, mod.createMarionetteLantern());
        Registry.register(BuiltInRegistries.BLOCK, Bookrooms.SOULWICK_LANTERN, mod.createSoulwickLantern());
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.CHAINWARDEN_LANTERN, mod.createLanternItem(Bookrooms.CHAINWARDEN_LANTERN, Bookrooms.chainwardenLantern()));
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.MARIONETTE_LANTERN, mod.createLanternItem(Bookrooms.MARIONETTE_LANTERN, Bookrooms.marionetteLantern()));
        Registry.register(BuiltInRegistries.ITEM, Bookrooms.SOULWICK_LANTERN, mod.createLanternItem(Bookrooms.SOULWICK_LANTERN, Bookrooms.soulwickLantern()));
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Bookrooms.LIVING_LANTERN, mod.createLanternType());
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Bookrooms.BOOKS, mod.createBooksComponent());
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, Bookrooms.GIBBERISH, GibberishFunction.CODEC);
        Registry.register(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE, Bookrooms.FREEZE, FreezeEffect.CODEC);
        ServerLevelEvents.LOAD.register((server, level) -> mod.levelLoaded(level));
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> mod.chunkLoaded(level, chunk));
        ServerTickEvents.END_SERVER_TICK.register(mod::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> mod.commands(dispatcher));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            mod.used(player, level, hand, hit);
            return InteractionResult.PASS;
        });
    }
}
