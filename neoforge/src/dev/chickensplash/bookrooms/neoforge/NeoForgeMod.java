package dev.chickensplash.bookrooms.neoforge;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.Content;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** The mod on NeoForge: registers everything in the mod's table, and passes NeoForge's events on to {@link Bookrooms}. */
@Mod(Bookrooms.ID)
public final class NeoForgeMod {
    public NeoForgeMod(IEventBus modBus) {
        Bookrooms mod = new Bookrooms();
        modBus.addListener(RegisterEvent.class, event -> {
            for (Content.Entry<?> entry : mod.content()) register(event, entry);
        });
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(LevelEvent.Load.class, event -> {
            if (event.getLevel() instanceof ServerLevel level) mod.levelLoaded(level);
        });
        bus.addListener(ChunkEvent.Load.class, event -> {
            if (event.getLevel() instanceof ServerLevel level) mod.chunkLoaded(level, event.getChunk());
        });
        bus.addListener(ServerTickEvent.Post.class, event -> mod.tick(event.getServer()));
        bus.addListener(RegisterCommandsEvent.class, event -> mod.commands(event.getDispatcher()));
        bus.addListener(PlayerInteractEvent.RightClickBlock.class, event ->
            mod.used(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec()));
    }

    /** Registers one entry of the mod's table (see {@link Content#entries}): the event takes only those for the registry it is filling. */
    private static <T> void register(RegisterEvent event, Content.Entry<T> entry) {
        event.register(entry.registry(), entry.id(), () -> entry.value().get());
    }
}
