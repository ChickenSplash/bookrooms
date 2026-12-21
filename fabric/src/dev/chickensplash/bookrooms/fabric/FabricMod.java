package dev.chickensplash.bookrooms.fabric;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.Content;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;

/** The mod on Fabric: registers everything in the mod's table, and passes Fabric API's events on to {@link Bookrooms}. */
public final class FabricMod implements ModInitializer {
    @Override
    public void onInitialize() {
        Bookrooms mod = new Bookrooms();
        for (Content.Entry<?> entry : mod.content()) register(entry);
        ServerLevelEvents.LOAD.register((server, level) -> mod.levelLoaded(level));
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> mod.chunkLoaded(level, chunk));
        ServerTickEvents.END_SERVER_TICK.register(mod::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> mod.commands(dispatcher));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            mod.used(player, level, hand, hit);
            return InteractionResult.PASS;
        });
    }

    /** Registers one entry of the mod's table (see {@link Content#entries}), in its registry. */
    @SuppressWarnings("unchecked")
    private static <T> void register(Content.Entry<T> entry) {
        Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(entry.registry().identifier());
        Registry.register(registry, entry.id(), entry.value().get());
    }
}
