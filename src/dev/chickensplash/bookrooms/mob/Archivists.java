package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * When the Archivists come. Every bookshelf the generator placed in the Bookrooms that stops being a
 * bookshelf, however it happens (a player, an explosion, fire, a piston), adds one to a count shared by
 * everyone. It never drains, and is kept in {@code bookrooms-shelves-broken.txt} in the world folder.
 * Every SHELVES_EACH, an {@link ArchivistEntity} comes out of the nearest bookshelf it can stand in
 * front of, within SPAWN_RANGE of the last one broken.
 */
public final class Archivists {
    static final int SHELVES_EACH = 8;
    private static final int SPAWN_RANGE = 16;

    /**
     * Where one can come out or go in: the floor-level air block in front of a shelf, the way out of the
     * shelf, and whether the wall there is at least 3 blocks high (enough to hide it standing; otherwise
     * it comes and goes on all fours).
     */
    record Spot(BlockPos front, Direction out, boolean tall) {}

    private static final List<BlockPos> broken = new ArrayList<>();
    private static Path file;
    private static int count;

    private Archivists() {}

    /** More than 0 while the mod itself is changing blocks (see {@link #uncounted}). */
    private static int uncounted;

    /**
     * Runs the mod's own building, such as a portal carving its far side out of the maze, without the
     * shelves it removes counting: only what players and the world do to the library brings an Archivist.
     */
    public static void uncounted(Runnable building) {
        uncounted++;
        try {
            building.run();
        } finally {
            uncounted--;
        }
    }

    /** Every block change on the server passes through here (from ServerLevelMixin). */
    public static void changed(ServerLevel level, BlockPos pos, BlockState from, BlockState to) {
        if (uncounted > 0) return;
        if (level.dimension() != Bookrooms.DIMENSION || !Bookrooms.isShelf(from) || Bookrooms.isShelf(to)) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL || !generated(pos)) return;
        // Counted at the end of the tick: this is called from the middle of whatever is breaking the block.
        broken.add(pos.immutable());
    }

    /** Whether the generator put a bookshelf at this position (so shelves that players place don't count). */
    private static boolean generated(BlockPos pos) {
        return Bookrooms.generatedShelf(pos);
    }

    /** The end of every server tick (from Bookrooms.tick). */
    public static void tick(MinecraftServer server) {
        if (broken.isEmpty()) return;
        load(server);
        ServerLevel level = server.getLevel(Bookrooms.DIMENSION);
        BlockPos last = broken.get(broken.size() - 1);
        count += broken.size();
        broken.clear();
        // With nowhere to come out near here, the count waits for the next shelf broken.
        while (level != null && count >= SHELVES_EACH) {
            Spot spot = findSpot(level, last, SPAWN_RANGE, 2);
            ArchivistEntity archivist = spot == null ? null : Bookrooms.archivistType().create(level, EntitySpawnReason.TRIGGERED);
            if (archivist == null) break;
            archivist.emerge(level, spot);
            count -= SHELVES_EACH;
        }
        save();
    }

    /**
     * The nearest place round a point to come out of a shelf: two bookshelves one on the other, with
     * floor in front and so many blocks of air above it (2 is enough to come out crawling).
     */
    static Spot findSpot(ServerLevel level, BlockPos around, int range, int headroom) {
        // On the same level of the Bookrooms as the point if there is anywhere there, otherwise the nearest on any.
        Spot same = findSpot(level, around, range, headroom, true);
        return same != null ? same : findSpot(level, around, range, headroom, false);
    }

    private static Spot findSpot(ServerLevel level, BlockPos around, int range, int headroom, boolean sameLevel) {
        Spot best = null;
        double bestDistance = Double.MAX_VALUE;
        boolean inside = level.dimension() == Bookrooms.DIMENSION;
        if (sameLevel && !inside) return null;
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-range, -4, -range), around.offset(range, 4, range))) {
            double d = pos.distSqr(around);
            if (d >= bestDistance || !level.isLoaded(pos)) continue;
            if (sameLevel && Bookrooms.levelOf(pos.getY()) != Bookrooms.levelOf(around.getY())) continue;
            if (!Bookrooms.isShelf(level.getBlockState(pos)) || !Bookrooms.isShelf(level.getBlockState(pos.above()))) continue;
            for (Direction out : Direction.Plane.HORIZONTAL) {
                BlockPos front = pos.relative(out);
                if (!level.getBlockState(front.below()).isFaceSturdy(level, front.below(), Direction.UP)) continue;
                boolean clear = true;
                for (int i = 0; i < headroom && clear; i++) clear = level.getBlockState(front.above(i)).isAir();
                if (!clear) continue;
                best = new Spot(front.immutable(), out, level.getBlockState(pos.above(2)).canOcclude());
                bestDistance = d;
                break;
            }
        }
        return best;
    }

    private static void load(MinecraftServer server) {
        Path path = server.getWorldPath(LevelResource.ROOT).resolve("bookrooms-shelves-broken.txt");
        if (path.equals(file)) return;
        file = path;
        count = 0;
        try {
            if (Files.exists(file)) count = Integer.parseInt(Files.readString(file).trim());
        } catch (IOException | NumberFormatException e) {
            Bookrooms.LOG.warn("Couldn't read {}", file, e);
        }
    }

    private static void save() {
        try {
            Files.writeString(file, count + "\n");
        } catch (IOException e) {
            Bookrooms.LOG.warn("Couldn't write {}", file, e);
        }
    }
}
