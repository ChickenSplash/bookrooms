package dev.chickensplash.bookrooms;

import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Bookrooms: registers the maze generator and zone biomes, runs the lantern portals (see
 * {@link Portals}), spawns the odd enderman near players inside, and adds /bookrooms. Loader-free:
 * the Fabric and NeoForge entry points (fabric/ and neoforge/) register the codecs under
 * {@link #GENERATOR} and {@link #BIOMES} and the block from {@link #createPortalBlock()} under
 * {@link #PORTAL}, and pass their events on to the methods here.
 */
public final class Bookrooms {
    public static final String ID = "bookrooms";
    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ID);
    public static final ResourceKey<Level> DIMENSION =
        ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(ID, "bookrooms"));

    /** Endermen: a try every this many ticks per player, with this chance, while fewer than MAX are within RANGE. */
    private static final int ENDERMAN_EVERY = 200;
    private static final int ENDERMAN_ONE_IN = 3;
    private static final int ENDERMAN_MAX = 2;
    private static final double ENDERMAN_RANGE = 48;

    private static volatile long seed;
    private static volatile boolean reportedBiomes;

    private final Portals portals = new Portals();

    /** The chunk generator and biome source codecs, and the ids each loader registers them under. */
    public static final Identifier GENERATOR = Identifier.fromNamespaceAndPath(ID, "maze");
    public static final Identifier BIOMES = Identifier.fromNamespaceAndPath(ID, "zones");
    /** The portal block's id. */
    public static final Identifier PORTAL = Identifier.fromNamespaceAndPath(ID, "portal");

    private static PortalBlock portalBlock;

    /** Each loader calls this once, while blocks are being registered (blocks can't be made at any other time). */
    public PortalBlock createPortalBlock() {
        return portalBlock = new PortalBlock(portals);
    }

    public static PortalBlock portalBlock() {
        return portalBlock;
    }

    static long seed() {
        return seed;
    }

    /** Levels load before any chunk is generated, and every level shares the world seed. */
    public void levelLoaded(ServerLevel level) {
        seed = level.getSeed();
    }

    /**
     * Chunks saved under another name for the mod (Backrooms, before 0.9.0) name biomes that no longer
     * exist, which load as plains and so spawn plains mobs. Give any chunk like that its zone biomes back.
     */
    public void chunkLoaded(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != DIMENSION
            || !(level.getChunkSource().getGenerator().getBiomeSource() instanceof ZoneBiomeSource zones)) return;
        Set<Holder<Biome>> ours = zones.possibleBiomes();
        for (LevelChunkSection section : chunk.getSections()) {
            if (!section.getBiomes().maybeHas(biome -> !ours.contains(biome))) continue;
            chunk.fillBiomes(zones::getNoiseBiome);
            chunk.markUnsaved();
            if (!reportedBiomes) {
                reportedBiomes = true;
                LOG.info("Giving chunks saved with other biomes their zone biomes back (first at {})", chunk.getPos());
            }
            return;
        }
    }

    public void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bookrooms").executes(c -> where(c.getSource())));
    }

    /** A player used a block with an item in hand (before the item does anything). */
    public void used(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        portals.used(player, level, hand, hit);
    }

    private static int where(CommandSourceStack source) {
        if (source.getLevel().dimension() != DIMENSION) {
            source.sendSuccess(() -> Component.literal("You're not in the Bookrooms."), false);
            return 0;
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        int level = Layout.levelOf(pos.getY());
        int rx = Math.floorDiv(pos.getX(), Layout.REGION), rz = Math.floorDiv(pos.getZ(), Layout.REGION);
        Layout.Zone zone = Layout.zone(seed, rx, rz, level);
        int width = Layout.period(seed, rx, rz, level) - 1;
        String floor = Layout.stoneFloor(seed, rx, rz, level) ? "stone brick" : "sandstone";
        source.sendSuccess(() -> Component.literal("Bookrooms · level " + (level + 1) + " of " + Layout.LEVELS
            + " · " + zone.title + " · " + width + "-wide corridors · " + floor + " floor"), false);
        return 1;
    }

    /** The end of every server tick. */
    public void tick(MinecraftServer server) {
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
