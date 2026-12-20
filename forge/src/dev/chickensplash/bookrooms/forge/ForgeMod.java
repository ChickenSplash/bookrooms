package dev.chickensplash.bookrooms.forge;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.FreezeEffect;
import dev.chickensplash.bookrooms.GibberishFunction;
import dev.chickensplash.bookrooms.MazeChunkGenerator;
import dev.chickensplash.bookrooms.ZoneBiomeSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

/** The mod on Forge: registers the codecs and the portal block, and passes Forge's events on to {@link Bookrooms}. */
@Mod(Bookrooms.ID)
public final class ForgeMod {
    public ForgeMod(FMLJavaModLoadingContext context) {
        Bookrooms mod = new Bookrooms();
        RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> {
            event.register(Registries.CHUNK_GENERATOR, Bookrooms.GENERATOR, () -> MazeChunkGenerator.CODEC);
            event.register(Registries.BIOME_SOURCE, Bookrooms.BIOMES, () -> ZoneBiomeSource.CODEC);
            event.register(Registries.BLOCK, Bookrooms.PORTAL, mod::createPortalBlock);
            event.register(Registries.ENTITY_TYPE, Bookrooms.BOOK, mod::createBookType);
            event.register(Registries.ENTITY_TYPE, Bookrooms.ARCHIVIST, mod::createArchivistType);
            event.register(Registries.ENTITY_TYPE, Bookrooms.CHAINWARDEN, mod::createChainwardenType);
            event.register(Registries.ENTITY_TYPE, Bookrooms.MARIONETTE, mod::createMarionetteType);
            event.register(Registries.ENTITY_TYPE, Bookrooms.SOULWICK, mod::createSoulwickType);
            event.register(Registries.BLOCK, Bookrooms.NEST, mod::createNestBlock);
            event.register(Registries.ITEM, Bookrooms.NEST, mod::createNestItem);
            event.register(Registries.ITEM, Bookrooms.BOOK_STAFF, mod::createBookStaff);
            event.register(Registries.PARTICLE_TYPE, Bookrooms.GLYPH, mod::createGlyphType);
            event.register(Registries.MENU, Bookrooms.BOOKS_MENU, mod::createBooksMenu);
            for (var sound : Bookrooms.SOUNDS) event.register(Registries.SOUND_EVENT, sound.location(), () -> sound);
            event.register(Registries.RECIPE_SERIALIZER, Bookrooms.STAFF_RECIPE, mod::createStaffRecipeSerializer);
            event.register(Registries.ITEM, Bookrooms.BOOK_EGG, () -> mod.createSpawnEgg(Bookrooms.BOOK_EGG, Bookrooms.bookType()));
            event.register(Registries.ITEM, Bookrooms.ARCHIVIST_EGG, () -> mod.createSpawnEgg(Bookrooms.ARCHIVIST_EGG, Bookrooms.archivistType()));
            event.register(Registries.ITEM, Bookrooms.CHAINWARDEN_EGG, () -> mod.createSpawnEgg(Bookrooms.CHAINWARDEN_EGG, Bookrooms.chainwardenType()));
            event.register(Registries.ITEM, Bookrooms.MARIONETTE_EGG, () -> mod.createSpawnEgg(Bookrooms.MARIONETTE_EGG, Bookrooms.marionetteType()));
            event.register(Registries.ITEM, Bookrooms.SOULWICK_EGG, () -> mod.createSpawnEgg(Bookrooms.SOULWICK_EGG, Bookrooms.soulwickType()));
            event.register(Registries.BLOCK_ENTITY_TYPE, Bookrooms.NEST, mod::createNestType);
            event.register(Registries.BLOCK, Bookrooms.CHAINWARDEN_LANTERN, mod::createChainwardenLantern);
            event.register(Registries.BLOCK, Bookrooms.MARIONETTE_LANTERN, mod::createMarionetteLantern);
            event.register(Registries.BLOCK, Bookrooms.SOULWICK_LANTERN, mod::createSoulwickLantern);
            event.register(Registries.ITEM, Bookrooms.CHAINWARDEN_LANTERN, () -> mod.createLanternItem(Bookrooms.CHAINWARDEN_LANTERN, Bookrooms.chainwardenLantern()));
            event.register(Registries.ITEM, Bookrooms.MARIONETTE_LANTERN, () -> mod.createLanternItem(Bookrooms.MARIONETTE_LANTERN, Bookrooms.marionetteLantern()));
            event.register(Registries.ITEM, Bookrooms.SOULWICK_LANTERN, () -> mod.createLanternItem(Bookrooms.SOULWICK_LANTERN, Bookrooms.soulwickLantern()));
            event.register(Registries.BLOCK_ENTITY_TYPE, Bookrooms.LIVING_LANTERN, mod::createLanternType);
            event.register(Registries.DATA_COMPONENT_TYPE, Bookrooms.BOOKS, mod::createBooksComponent);
            event.register(Registries.LOOT_FUNCTION_TYPE, Bookrooms.GIBBERISH, () -> GibberishFunction.CODEC);
            event.register(Registries.ENCHANTMENT_ENTITY_EFFECT_TYPE, Bookrooms.FREEZE, () -> FreezeEffect.CODEC);
        });
        LevelEvent.Load.BUS.addListener(event -> {
            if (event.getLevel() instanceof ServerLevel level) mod.levelLoaded(level);
        });
        ChunkEvent.Load.BUS.addListener(event -> {
            if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) mod.chunkLoaded(level, chunk);
        });
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> mod.tick(event.server()));
        RegisterCommandsEvent.BUS.addListener(event -> mod.commands(event.getDispatcher()));
        // Only watching: false leaves the click to go on as it would.
        PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
            mod.used(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
            return false;
        });
    }
}
