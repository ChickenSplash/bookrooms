package dev.chickensplash.bookrooms.world;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.world.layout.Layout;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
//? if >1.21.1
import net.minecraft.world.entity.EntityTypes;
//? else
//import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The odd enderman near players in the Bookrooms. */
public final class Endermen {
    private Endermen() {}

    /** Endermen: a try every this many ticks per player, with this chance, while fewer than MAX are within RANGE. */
    private static final int ENDERMAN_EVERY = 200;
    private static final int ENDERMAN_ONE_IN = 3;
    private static final int ENDERMAN_MAX = 2;
    private static final double ENDERMAN_RANGE = 48;

    /** The end of every server tick. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % ENDERMAN_EVERY != 0) return;
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (player.isSpectator() || player.isRemoved()) continue;
            if (player.level().dimension() == Bookrooms.DIMENSION) endermen(Compat.level(player), player);
        }
    }

    /** Now and then, an enderman appears somewhere on the player's level, 12 to 28 blocks away. */
    private static void endermen(ServerLevel level, ServerPlayer player) {
        RandomSource r = level.getRandom();
        if (!Compat.spawningMonsters(level) || r.nextInt(ENDERMAN_ONE_IN) != 0) return;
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
            //? if >1.21.1
            EntityTypes.ENDERMAN.spawn(level, feet, EntitySpawnReason.NATURAL);
            //? else
            //EntityType.ENDERMAN.spawn(level, feet, EntitySpawnReason.NATURAL);
            return;
        }
    }
}
