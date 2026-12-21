package dev.chickensplash.bookrooms;

import com.mojang.brigadier.CommandDispatcher;
import dev.chickensplash.bookrooms.archivist.Archivists;
import dev.chickensplash.bookrooms.book.BookStaffItem;
import dev.chickensplash.bookrooms.command.BookroomsCommand;
import dev.chickensplash.bookrooms.portal.Portals;
import dev.chickensplash.bookrooms.world.Endermen;
import dev.chickensplash.bookrooms.world.Generated;
import dev.chickensplash.bookrooms.world.ZoneBiomeSource;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Bookrooms, as each loader sees it: one of these per game, made by the loader's entry point (fabric/,
 * neoforge/, forge/), which registers everything in {@link #content()} and passes its events on to the methods
 * here. Loader-free: the rest of the mod uses only the game's own classes.
 */
public final class Bookrooms {
    public static final String ID = "bookrooms";
    public static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ID);
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, id("bookrooms"));

    /** An id in the mod's namespace. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    private final Portals portals = new Portals();

    /** Everything to register (see {@link Content#entries}). */
    public List<Content.Entry<?>> content() {
        return Content.entries(portals);
    }

    /** Levels load before any chunk is generated, and every level shares the world seed. */
    public void levelLoaded(ServerLevel level) {
        Generated.levelLoaded(level.getSeed());
    }

    public void chunkLoaded(ServerLevel level, LevelChunk chunk) {
        ZoneBiomeSource.restoreBiomes(level, chunk);
    }

    public void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        BookroomsCommand.register(dispatcher);
    }

    /** A player used a block with an item in hand (before the item does anything). */
    public void used(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        portals.used(player, level, hand, hit);
    }

    /** The end of every server tick. */
    public void tick(MinecraftServer server) {
        portals.tick(server);
        Archivists.tick(server);
        if (server.getTickCount() % BookStaffItem.REVEAL_EVERY == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) BookStaffItem.reveal(player);
        }
        Endermen.tick(server);
    }
}
