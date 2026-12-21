package dev.chickensplash.bookrooms.forge;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.Content;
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

/** The mod on Forge: registers everything in the mod's table, and passes Forge's events on to {@link Bookrooms}. */
@Mod(Bookrooms.ID)
public final class ForgeMod {
    public ForgeMod(FMLJavaModLoadingContext context) {
        Bookrooms mod = new Bookrooms();
        RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> {
            for (Content.Entry<?> entry : mod.content()) register(event, entry);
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

    /** Registers one entry of the mod's table (see {@link Content#entries}): the event takes only those for the registry it is filling. */
    private static <T> void register(RegisterEvent event, Content.Entry<T> entry) {
        event.register(entry.registry(), entry.id(), () -> entry.value().get());
    }
}
