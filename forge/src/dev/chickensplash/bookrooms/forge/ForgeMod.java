package dev.chickensplash.bookrooms.forge;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.Content;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

/** The mod on Forge: registers everything in the mod's table, and passes Forge's events on to {@link Bookrooms}. */
@Mod(Bookrooms.ID)
public final class ForgeMod {
    //? if >1.20.1 {
    public ForgeMod(FMLJavaModLoadingContext context) {
    //?} else {
    /*// 1.20.1's Forge (and the NeoForge of then) hands a mod's constructor nothing: the context is asked for.
    @SuppressWarnings("removal")
    public ForgeMod() {
        FMLJavaModLoadingContext context = FMLJavaModLoadingContext.get();
    *///?}
        Bookrooms mod = new Bookrooms();
        //? if >1.21.1 {
        RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> {
            for (Content.Entry<?> entry : mod.content()) register(event, entry);
        });
        LevelEvent.Load.BUS.addListener(event -> {
            if (event.getLevel() instanceof ServerLevel level) mod.levelLoaded(level);
        });
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> mod.tick(event.server()));
        RegisterCommandsEvent.BUS.addListener(event -> mod.commands(event.getDispatcher()));
        // Only watching: false leaves the click to go on as it would.
        PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
            mod.used(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
            return false;
        });
        //?} else {
        /*// Before Forge gave each event its own bus: the mod's bus and the game's.
        context.getModEventBus().addListener((RegisterEvent event) -> {
            for (Content.Entry<?> entry : mod.content()) register(event, entry);
        });
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.addListener((LevelEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel level) mod.levelLoaded(level);
        });
        //? if >1.20.1 {
        bus.addListener((TickEvent.ServerTickEvent.Post event) -> mod.tick(event.getServer()));
        //?} else {
        /^bus.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) mod.tick(event.getServer());
        });
        ^///?}
        bus.addListener((RegisterCommandsEvent event) -> mod.commands(event.getDispatcher()));
        // Only watching: the click goes on as it would.
        bus.addListener((PlayerInteractEvent.RightClickBlock event) ->
            mod.used(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec()));
        *///?}
    }

    /** Registers one entry of the mod's table (see {@link Content#entries}): the event takes only those for the registry it is filling. */
    private static <T> void register(RegisterEvent event, Content.Entry<T> entry) {
        event.register(entry.registry(), entry.id(), () -> entry.value().get());
    }
}
