package dev.chickensplash.backrooms;

import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Backrooms: registers the maze generator and zone biomes, runs the lantern portals (see
 * {@link Portals}), spawns the odd enderman near players inside, and adds /backrooms.
 */
public final class Backrooms implements ModInitializer {
    public static final String ID = "backrooms";
    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ID);
    public static final ResourceKey<Level> DIMENSION =
        ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(ID, "backrooms"));

    /** Endermen: a try every this many ticks per player, with this chance, while fewer than MAX are within RANGE. */
    private static final int ENDERMAN_EVERY = 200;
    private static final int ENDERMAN_ONE_IN = 6;
    private static final int ENDERMAN_MAX = 2;
    private static final double ENDERMAN_RANGE = 48;

    private static volatile long seed;

    private final Portals portals = new Portals();

    static long seed() {
        return seed;
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath(ID, "maze"),
            MazeChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.BIOME_SOURCE, Identifier.fromNamespaceAndPath(ID, "zones"),
            ZoneBiomeSource.CODEC);
        // Levels load before any chunk is generated, and every level shares the world seed.
        ServerLevelEvents.LOAD.register((server, level) -> seed = level.getSeed());
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        portals.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
            dispatcher.register(Commands.literal("backrooms").executes(c -> where(c.getSource()))));
    }

    private static int where(CommandSourceStack source) {
        if (source.getLevel().dimension() != DIMENSION) {
            source.sendSuccess(() -> Component.literal("You're not in the Backrooms."), false);
            return 0;
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        int level = Layout.levelOf(pos.getY());
        int rx = Math.floorDiv(pos.getX(), Layout.REGION), rz = Math.floorDiv(pos.getZ(), Layout.REGION);
        Layout.Zone zone = Layout.zone(seed, rx, rz, level);
        int width = Layout.period(seed, rx, rz, level) - 1;
        String floor = Layout.stoneFloor(seed, rx, rz, level) ? "stone brick" : "sandstone";
        source.sendSuccess(() -> Component.literal("Backrooms · level " + (level + 1) + " of " + Layout.LEVELS
            + " · " + zone.title + " · " + width + "-wide corridors · " + floor + " floor"), false);
        return 1;
    }

    private void tick(MinecraftServer server) {
        portals.tick(server);
        if (server.getTickCount() % ENDERMAN_EVERY != 0) return;
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (player.isSpectator() || player.isRemoved()) continue;
            if (player.level().dimension() == DIMENSION) endermen(player.level(), player);
        }
    }

    /** Now and then, an enderman appears somewhere on the player's level, 12 to 28 blocks away. */
    private static void endermen(ServerLevel level, ServerPlayer player) {
        RandomSource r = level.getRandom();
        if (!level.isSpawningMonsters() || r.nextInt(ENDERMAN_ONE_IN) != 0) return;
        if (level.getEntitiesOfClass(Enderman.class, player.getBoundingBox().inflate(ENDERMAN_RANGE)).size() >= ENDERMAN_MAX) return;
        int f = Layout.floorY(Layout.levelOf(player.getBlockY()));
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = r.nextDouble() * Math.PI * 2, distance = 12 + r.nextDouble() * 16;
            BlockPos feet = BlockPos.containing(player.getX() + Math.cos(angle) * distance, f + 1,
                player.getZ() + Math.sin(angle) * distance);
            if (!level.isPositionEntityTicking(feet)) continue;
            BlockState floor = level.getBlockState(feet.below());
            if (!floor.is(Blocks.SANDSTONE) && !floor.is(Blocks.STONE_BRICKS)) continue;
            if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()
                || !level.getBlockState(feet.above(2)).isAir()) continue;
            EntityTypes.ENDERMAN.spawn(level, feet, EntitySpawnReason.NATURAL);
            return;
        }
    }
}
