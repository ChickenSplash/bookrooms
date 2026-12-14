package dev.chickensplash.bookrooms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * Flocks of flying books hiding in bookshelves, woken by noise the way a sculk sensor is.
 *
 * <p>A nest is a plain bookshelf with open air beside it. Which shelves start as nests, and how many
 * books each holds, comes from the seed and the position (1 in NEST_ONE_IN shelves, 3 to 6 books), so
 * nothing is stored for them. The only saved data is {@code bookrooms-nests.txt} in the world folder:
 * one line per shelf whose flock has changed, {@code x y z count}, 0 for a nest that has gone off,
 * more for a shelf a retreating flock moved into. The shelf itself stays a vanilla bookshelf.
 *
 * <p>Only three things wake a nest within SENSE_RANGE: a block breaking, a player jumping, a player
 * sprinting. It wakes a tick per block of distance later, unless wool is in the way, as a sculk sensor would. The flock comes out of
 * the shelf's open face and goes for the player who made the noise, or the nearest one, finding its
 * way round the maze, and gives up when that player gets away or none of it can find a way to them:
 * the survivors fly to the nearest free bookshelf and slip in, and it becomes a nest.
 */
public final class Nests {
    static final int NEST_ONE_IN = 600;
    static final double SENSE_RANGE = 8;
    /** A flock gives up when its target is this far from the flock for GIVE_UP_TICKS. */
    private static final double GIVE_UP_RANGE = 24;
    private static final int GIVE_UP_TICKS = 100;
    /** How far from a retreating flock's middle it looks for a shelf to move into. */
    private static final int HOME_RANGE = 16;
    /** How often a sprinting player counts as a noise. */
    private static final int SPRINT_EVERY = 10;

    private static final Nests INSTANCE = new Nests();

    private final Map<BlockPos, Integer> changed = new HashMap<>();
    private final List<Flock> flocks = new ArrayList<>();
    private final Map<BlockPos, Long> pending = new HashMap<>();
    private final Map<BlockPos, UUID> pendingTarget = new HashMap<>();
    private final Map<UUID, Integer> jumps = new HashMap<>();
    private Path file;
    private boolean dirty;
    private long lastSave;

    static Nests get() {
        return INSTANCE;
    }

    // ---- Which shelves are nests ----

    /** Books in the shelf at pos, given what the block is: 0 for no nest. */
    int books(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.is(Blocks.BOOKSHELF) || !open(level, pos)) return 0;
        return stored(pos);
    }

    /** Books at pos by the seed and the saved changes alone, whatever the block is now. */
    private int stored(BlockPos pos) {
        Integer known = changed.get(pos);
        if (known != null) return known;
        SplittableRandom r = Layout.random(Bookrooms.seed(), pos.getX(), pos.getZ(), pos.getY(), 19);
        return r.nextInt(NEST_ONE_IN) == 0 ? 3 + r.nextInt(4) : 0;
    }

    /** A shelf a flock can live in: with air on at least one side. */
    private static boolean open(ServerLevel level, BlockPos pos) {
        return door(level, pos) != null;
    }

    /** The open face of a shelf, where its books come out and go in: an air block beside it, or null. */
    private static BlockPos door(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (level.getBlockState(side).isAir()) return side;
        }
        return null;
    }

    /** The nearest nest within range of a point, for /bookrooms find nest; null if none. */
    BlockPos nearest(ServerLevel level, BlockPos around, int range) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        load(level.getServer());
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-range, -range, -range), around.offset(range, range, range))) {
            if (stored(pos) == 0) continue;
            double d = pos.distSqr(around);
            if (d < bestDistance && books(level, pos, level.getBlockState(pos)) > 0) {
                bestDistance = d;
                best = pos.immutable();
            }
        }
        return best;
    }

    // ---- Hearing ----

    /** Every game event on the server passes through here (from ServerLevelMixin). */
    public static void heard(ServerLevel level, Holder<GameEvent> event, Vec3 at, GameEvent.Context context) {
        if (level.dimension() != Bookrooms.DIMENSION) return;
        // Of all game events only a block breaking wakes them (jumping and sprinting are counted from the players themselves).
        if (event != GameEvent.BLOCK_DESTROY) return;
        Entity source = context.sourceEntity();
        if (source instanceof BookEntity || source != null && source.isSpectator()) return;
        INSTANCE.noise(level, at, source, context.affectedState());
    }

    /**
     * A noise at a point: wake every nest in range that can hear it. If the noise was a nest being
     * broken, its flock bursts out at once.
     */
    private void noise(ServerLevel level, Vec3 at, Entity source, BlockState broken) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        if (level.getNearestPlayer(at.x, at.y, at.z, GIVE_UP_RANGE, EntitySelector.NO_SPECTATORS) == null) return;
        load(level.getServer());
        UUID target = source instanceof Player p ? p.getUUID() : null;
        BlockPos centre = BlockPos.containing(at);
        if (broken != null && broken.is(Blocks.BOOKSHELF)) {
            int books = stored(centre);
            if (books > 0) wake(level, centre, books, target);
        }
        int r = (int) Math.ceil(SENSE_RANGE);
        long now = level.getGameTime();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            if (stored(pos) == 0 || pending.containsKey(pos)) continue;
            Vec3 nest = Vec3.atCenterOf(pos);
            double distance = nest.distanceTo(at);
            if (distance > SENSE_RANGE || books(level, pos, level.getBlockState(pos)) == 0 || occluded(level, at, nest, pos)) continue;
            BlockPos key = pos.immutable();
            pending.put(key, now + (long) Math.floor(distance));
            if (target != null) pendingTarget.put(key, target);
        }
    }

    /** Wool (or anything else that stops vibrations) on the straight line between the noise and the nest. */
    private static boolean occluded(ServerLevel level, Vec3 from, Vec3 to, BlockPos nest) {
        Vec3 step = to.subtract(from);
        int n = (int) Math.ceil(step.length() * 2);
        for (int i = 1; i < n; i++) {
            BlockPos p = BlockPos.containing(from.add(step.scale(i / (double) n)));
            if (!p.equals(nest) && level.getBlockState(p).is(BlockTags.OCCLUDES_VIBRATION_SIGNALS)) return true;
        }
        return false;
    }

    /** Players are noisy too: every few ticks while sprinting, and on every jump. */
    private void listenToPlayers(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            int jumped = player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
            Integer before = jumps.put(player.getUUID(), jumped);
            boolean jump = before != null && jumped > before;
            boolean sprint = player.isSprinting() && player.tickCount % SPRINT_EVERY == 0;
            if (jump || sprint) noise(level, player.position(), player, null);
        }
    }

    // ---- Flocks ----

    /** A nest goes off: its books burst out of the shelf and go for the player who woke them, or the nearest. */
    private void wake(ServerLevel level, BlockPos nest, int books, UUID by) {
        BlockPos door = door(level, nest);
        Vec3 at = Vec3.atCenterOf(door != null ? door : nest);
        LivingEntity target = by != null && level.getEntity(by) instanceof Player p && p.isAlive() && !p.isSpectator()
            && p.distanceToSqr(at) < GIVE_UP_RANGE * GIVE_UP_RANGE ? p : level.getNearestPlayer(at.x, at.y, at.z, GIVE_UP_RANGE, EntitySelector.NO_SPECTATORS);
        if (target == null) return;
        change(nest, 0);
        Flock flock = new Flock(level, nest, door != null ? door : nest, target);
        for (int i = 0; i < books; i++) {
            BookEntity book = Bookrooms.bookType().create(level, EntitySpawnReason.TRIGGERED);
            if (book == null) continue;
            book.snapTo(at.x + (level.getRandom().nextDouble() - 0.5) * 0.3, at.y - 0.2 + (level.getRandom().nextDouble() - 0.5) * 0.3,
                at.z + (level.getRandom().nextDouble() - 0.5) * 0.3, level.getRandom().nextFloat() * 360, 0);
            book.flock = flock;
            flock.members.add(book);
            level.addFreshEntity(book);
        }
        flocks.add(flock);
        level.playSound(null, nest, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.HOSTILE, 1.2f, 0.7f);
        level.playSound(null, nest, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.HOSTILE, 1f, 0.8f);
        Vec3 face = Vec3.atCenterOf(nest).add(at).scale(0.5);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BOOKSHELF.defaultBlockState()), face.x, face.y, face.z,
            30, 0.4, 0.4, 0.4, 0.1);
    }

    /** Every server tick (from Bookrooms.tick). */
    void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(Bookrooms.DIMENSION);
        if (level == null) return;
        load(server);
        listenToPlayers(level);
        long now = level.getGameTime();
        for (Iterator<Map.Entry<BlockPos, Long>> it = pending.entrySet().iterator(); it.hasNext();) {
            Map.Entry<BlockPos, Long> e = it.next();
            if (e.getValue() > now) continue;
            it.remove();
            BlockPos pos = e.getKey();
            UUID by = pendingTarget.remove(pos);
            int books = level.isLoaded(pos) ? books(level, pos, level.getBlockState(pos)) : 0;
            if (books > 0) wake(level, pos, books, by);
        }
        for (Iterator<Flock> it = flocks.iterator(); it.hasNext();) {
            Flock f = it.next();
            f.members.removeIf(b -> b.isRemoved() || !b.isAlive());
            if (f.members.isEmpty()) {
                it.remove();
                continue;
            }
            f.tick();
        }
        if (dirty && now - lastSave >= 100) {
            save();
            lastSave = now;
        }
    }

    /**
     * One wakened flock: where it came from, whom it chases, and, once it gives up, the shelf it is
     * moving into. Kept only in memory, like its books.
     */
    final class Flock {
        private final ServerLevel level;
        private final BlockPos origin, originDoor;
        private LivingEntity target;
        private BlockPos home, homeDoor;
        private int away;
        final Set<BookEntity> members = new HashSet<>();

        Flock(ServerLevel level, BlockPos origin, BlockPos originDoor, LivingEntity target) {
            this.level = level;
            this.origin = origin;
            this.originDoor = originDoor;
            this.target = target;
        }

        LivingEntity target() {
            return target;
        }

        boolean retreating() {
            return home != null;
        }

        /** The open face of the shelf it is moving into. */
        Vec3 doorCentre() {
            return Vec3.atCenterOf(homeDoor);
        }

        Vec3 centre() {
            Vec3 sum = Vec3.ZERO;
            for (BookEntity b : members) sum = sum.add(b.position());
            return members.isEmpty() ? Vec3.atCenterOf(origin) : sum.scale(1.0 / members.size());
        }

        private void tick() {
            if (home != null) return;
            boolean lost = target == null || !target.isAlive() || target.isRemoved() || target.level() != level
                || target.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL;
            boolean stuck = true;
            for (BookEntity b : members) stuck &= b.pathless >= GIVE_UP_TICKS;
            if (!lost && (stuck || target.position().distanceTo(centre()) > GIVE_UP_RANGE)) away++;
            else away = 0;
            if (lost || away >= GIVE_UP_TICKS) retreat();
        }

        /** Pick the nearest free bookshelf to the flock's middle (loaded, open, no flock in it), or go back where it came from. */
        private void retreat() {
            BlockPos centre = BlockPos.containing(centre());
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            Set<BlockPos> taken = new HashSet<>();
            for (Flock f : flocks) if (f.home != null) taken.add(f.home);
            for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-HOME_RANGE, -HOME_RANGE, -HOME_RANGE),
                    centre.offset(HOME_RANGE, HOME_RANGE, HOME_RANGE))) {
                double d = pos.distSqr(centre);
                if (d >= bestDistance || !level.isLoaded(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (!state.is(Blocks.BOOKSHELF) || !open(level, pos) || stored(pos) > 0 || taken.contains(pos)) continue;
                bestDistance = d;
                best = pos.immutable();
            }
            home = best != null ? best : origin;
            BlockPos door = best != null ? door(level, best) : originDoor;
            homeDoor = door != null ? door : home;
            target = null;
        }

        /** A book reaches its new shelf (or its chunk unloads): one more book in the nest it was heading for. */
        void home(BookEntity book) {
            if (!members.remove(book)) return;
            BlockPos into = home != null ? home : origin;
            change(into, Math.max(0, changed.getOrDefault(into, 0)) + 1);
        }
    }

    // ---- Saved changes ----

    private void change(BlockPos pos, int books) {
        changed.put(pos.immutable(), books);
        dirty = true;
    }

    private void load(MinecraftServer server) {
        if (file != null) return;
        file = server.getWorldPath(LevelResource.ROOT).resolve("bookrooms-nests.txt");
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file)) {
                String[] p = line.trim().split("\\s+");
                if (p.length != 4) continue;
                try {
                    changed.put(new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])), Integer.parseInt(p[3]));
                } catch (NumberFormatException ignored) {
                    // Not a nest line.
                }
            }
        } catch (IOException e) {
            Bookrooms.LOG.warn("Couldn't read {}", file, e);
        }
    }

    /** Write the changed nests (from the tick, at most every 5 seconds, and when the server stops). */
    void save() {
        if (file == null || !dirty) return;
        StringBuilder sb = new StringBuilder("# Bookrooms nests whose flock has changed: x y z books (0 = gone off)\n");
        for (Map.Entry<BlockPos, Integer> e : changed.entrySet()) {
            BlockPos p = e.getKey();
            sb.append(p.getX()).append(' ').append(p.getY()).append(' ').append(p.getZ()).append(' ').append(e.getValue()).append('\n');
        }
        try {
            Files.writeString(file, sb);
            dirty = false;
        } catch (IOException e) {
            Bookrooms.LOG.warn("Couldn't write {}", file, e);
        }
    }

    /** When the server stops: save, and forget everything (the next world may be another). */
    void stopped() {
        // Books still flying go back into their shelves.
        for (Flock f : flocks) for (BookEntity b : List.copyOf(f.members)) f.home(b);
        dirty |= !flocks.isEmpty();
        save();
        flocks.clear();
        pending.clear();
        pendingTarget.clear();
        jumps.clear();
        changed.clear();
        file = null;
    }
}
