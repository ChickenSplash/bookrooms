package dev.chickensplash.bookrooms.archivist;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.world.Generated;
import dev.chickensplash.bookrooms.Library;
import dev.chickensplash.bookrooms.Bookrooms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * When the Archivists come. Every bookshelf the generator placed in the Bookrooms that stops being a
 * bookshelf, however it happens (a player, an explosion, fire, a piston), has a CHANCE of bringing an
 * {@link ArchivistEntity} out of another shelf a few blocks away (see {@link #spawnSpot}). Nothing is
 * stored: each shelf is its own roll.
 */
public final class Archivists {
    /** The chance each shelf broken brings one: 1 in 8, as common as the old count of 8. */
    static final double CHANCE = 0.125;
    /** How far from the shelf broken (and from any player) it comes out: no closer than MIN_GAP, no further than NEAR if it can. */
    private static final int MIN_GAP = 3, NEAR = 5;
    /** How far it may look when there is nowhere within NEAR. */
    private static final int SPAWN_RANGE = 16;
    /** How near the shelf whoever broke it is looked for, and the longest walk to them that counts as near. */
    private static final int NEAR_BREAKER = 6, WALK = 20;
    /** The most routes planned for one Archivist coming out, so a library full of shelves can't stall the server. */
    private static final int MAX_ROUTES = 24;
    /**
     * A soft cap, as an Evoker's on its vexes: with n Archivists already within CAP_RANGE of the shelf, one
     * that rolls still only comes with a chance of (ARCHIVIST_CAP - n) / ARCHIVIST_CAP, so none come at ARCHIVIST_CAP.
     */
    static final int ARCHIVIST_CAP = 18, CAP_RANGE = 24;

    /**
     * Where one can come out or go in: the floor-level air block in front of a shelf, the way out of the
     * shelf, and whether the wall there is at least 3 blocks high (enough to hide it standing; otherwise
     * it comes and goes on all fours).
     */
    record Spot(BlockPos front, Direction out, boolean tall) {}

    private static final List<BlockPos> broken = new ArrayList<>();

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
        if (level.dimension() != Bookrooms.DIMENSION || !Generated.isShelf(from) || Generated.isShelf(to)) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL || !generated(pos)) return;
        // Rolled at the end of the tick: this is called from the middle of whatever is breaking the block.
        broken.add(pos.immutable());
    }

    /** Whether the generator put a bookshelf at this position (so shelves that players place don't count). */
    private static boolean generated(BlockPos pos) {
        return Generated.shelf(pos);
    }

    /** The end of every server tick (from Bookrooms.tick). */
    public static void tick(MinecraftServer server) {
        if (broken.isEmpty()) return;
        ServerLevel level = server.getLevel(Bookrooms.DIMENSION);
        List<BlockPos> rolls = List.copyOf(broken);
        broken.clear();
        if (level == null) return;
        for (BlockPos pos : rolls) {
            if (level.getRandom().nextDouble() >= CHANCE) continue;
            if (level.getRandom().nextInt(ARCHIVIST_CAP) < nearby(level, pos)) continue;
            ArchivistEntity archivist = Compat.create(Content.archivistType(), level, EntitySpawnReason.TRIGGERED);
            if (archivist == null) continue;
            // With nowhere to come out near here, this one doesn't come.
            Spot spot = spawnSpot(level, pos, archivist);
            if (spot != null) archivist.emerge(level, spot);
        }
    }

    /** How many Archivists are within CAP_RANGE of a point (one that came out earlier this tick counts too). */
    private static int nearby(ServerLevel level, BlockPos pos) {
        double r = CAP_RANGE;
        Vec3 at = Vec3.atCenterOf(pos);
        return level.getEntitiesOfClass(ArchivistEntity.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r), a -> a.distanceToSqr(at) <= r * r).size();
    }

    /**
     * Where one comes out for a shelf broken here: never within MIN_GAP of it or of a player, so it doesn't
     * step out of the very next shelf. Best is a spot with a short walk (WALK steps) to whoever broke it,
     * taken to be the nearest prey within NEAR_BREAKER of the shelf (or the shelf itself, for fire and
     * explosions with nobody there), so it doesn't come out on the far side of a wall. Then, in order, a
     * random one of: a wall 3 high with room to stand within NEAR; any wall within NEAR; the same out to
     * SPAWN_RANGE; each on the same level of the Bookrooms first. Only with no walk from anywhere does it
     * take a spot without one, by the same order.
     */
    static Spot spawnSpot(ServerLevel level, BlockPos around, ArchivistEntity archivist) {
        List<Player> players = new ArrayList<>(level.players());
        BlockPos goal = breaker(level, around);
        List<Spot> all = spots(level, around, SPAWN_RANGE, 2, false);
        all.removeIf(s -> tooClose(s.front(), around, players));
        Map<Spot, Boolean> walks = new HashMap<>();
        for (boolean walk : new boolean[] {true, false}) {
            for (int range : new int[] {NEAR, SPAWN_RANGE}) {
                for (boolean tall : new boolean[] {true, false}) {
                    for (boolean sameLevel : new boolean[] {true, false}) {
                        List<Spot> spots = new ArrayList<>();
                        for (Spot s : all) {
                            if (horizontal(s.front(), around) > range * range) continue;
                            if (tall && !(s.tall() && level.getBlockState(s.front().above(2)).isAir())) continue;
                            if (sameLevel && Generated.levelOf(s.front().getY()) != Generated.levelOf(around.getY())) continue;
                            spots.add(s);
                        }
                        Collections.shuffle(spots, new Random(level.getRandom().nextLong()));
                        for (Spot s : spots) {
                            if (!walk) return s;
                            Boolean known = walks.get(s);
                            if (known == null) {
                                // A route planned for each spot tried, but only so many: past that, no walk is found.
                                if (walks.size() >= MAX_ROUTES) continue;
                                known = archivist.canWalk(s, goal, WALK);
                                walks.put(s, known);
                            }
                            if (known) return s;
                        }
                    }
                }
            }
        }
        return null;
    }

    /** The nearest prey within NEAR_BREAKER of a shelf just broken (most likely whoever broke it), or the shelf. */
    private static BlockPos breaker(ServerLevel level, BlockPos shelf) {
        Vec3 at = Vec3.atCenterOf(shelf);
        LivingEntity nearest = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(shelf).inflate(NEAR_BREAKER),
                e -> e.isAlive() && !e.isSpectator() && Library.isPrey(e))) {
            if (nearest == null || e.distanceToSqr(at) < nearest.distanceToSqr(at)) nearest = e;
        }
        return nearest != null ? nearest.blockPosition() : shelf;
    }

    private static boolean tooClose(BlockPos front, BlockPos around, List<Player> players) {
        if (horizontal(front, around) < MIN_GAP * MIN_GAP) return true;
        for (Player p : players) if (horizontal(front, p.blockPosition()) < MIN_GAP * MIN_GAP && Math.abs(front.getY() - p.getBlockY()) <= 4) return true;
        return false;
    }

    private static int horizontal(BlockPos a, BlockPos b) {
        int dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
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
        for (Spot spot : spots(level, around, range, headroom, sameLevel)) {
            double d = spot.front().relative(spot.out().getOpposite()).distSqr(around);
            if (d < bestDistance) {
                best = spot;
                bestDistance = d;
            }
        }
        return best;
    }

    /**
     * Every place round a point to come out of a shelf: two bookshelves one on the other, with floor in
     * front and so many blocks of air above it, one per shelf (its first open side).
     */
    private static List<Spot> spots(ServerLevel level, BlockPos around, int range, int headroom, boolean sameLevel) {
        List<Spot> spots = new ArrayList<>();
        boolean inside = level.dimension() == Bookrooms.DIMENSION;
        if (sameLevel && !inside) return spots;
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-range, -4, -range), around.offset(range, 4, range))) {
            if (!level.isLoaded(pos)) continue;
            if (sameLevel && Generated.levelOf(pos.getY()) != Generated.levelOf(around.getY())) continue;
            if (!Generated.isShelf(level.getBlockState(pos)) || !Generated.isShelf(level.getBlockState(pos.above()))) continue;
            for (Direction out : Direction.Plane.HORIZONTAL) {
                BlockPos front = pos.relative(out);
                if (!level.getBlockState(front.below()).isFaceSturdy(level, front.below(), Direction.UP)) continue;
                boolean clear = true;
                for (int i = 0; i < headroom && clear; i++) clear = level.getBlockState(front.above(i)).isAir();
                if (!clear) continue;
                spots.add(new Spot(front.immutable(), out, level.getBlockState(pos.above(2)).canOcclude()));
                break;
            }
        }
        return spots;
    }
}
