package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.world.Generated;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What the flying books and their nests share: who they may go for, which shelves a book can move
 * into, and the alarm. Books are neutral, as bees are. Breaking a bookshelf (or a nest) or hurting a
 * book sets every book in the air and every nest within ALARM_RANGE on whoever did it; each book then
 * chases and gives up by itself (see {@link BookEntity}).
 */
public final class Nests {
    /** How far from a broken bookshelf or a hurt book the alarm carries. */
    static final double ALARM_RANGE = 8;
    /** How far a book looks for a shelf to move into: this far sideways, half as far up and down. */
    private static final int HOME_RANGE = 12;

    private Nests() {}

    /** Something a book may go for: alive, and not a player in creative or spectator (as vanilla's mobs). */
    static boolean prey(LivingEntity entity) {
        return entity.isAlive() && !entity.isRemoved() && !entity.isSpectator() && !(entity instanceof Player p && p.isCreative());
    }

    /** The open face of a shelf, where books come out and go in: an air block beside it, or null. */
    static BlockPos door(Level level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (level.getBlockState(side).isAir()) return side;
        }
        return null;
    }

    /** How near a player must be for what they can see to count, in blocks. */
    private static final double SIGHT = 32;

    /**
     * The open face on a player's side of the wall, or null if none is open: one they can see before one they can't,
     * then the nearest. A face against the next shelf isn't open, so standing beside a nest, along its wall, still
     * leaves only front and back, and the one on their side of the wall is always the nearer.
     */
    static BlockPos door(Level level, BlockPos pos, Player player) {
        Vec3 eye = player.getEyePosition();
        BlockPos best = null;
        boolean bestSeen = false;
        double nearest = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (!level.getBlockState(side).isAir()) continue;
            Vec3 at = Vec3.atCenterOf(side);
            // (From far off nothing is seen: the look there could load the chunks between.)
            boolean seen = at.distanceToSqr(eye) < SIGHT * SIGHT && level.clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
            double distance = at.distanceToSqr(eye);
            if (best != null && (seen == bestSeen ? distance >= nearest : bestSeen)) continue;
            best = side;
            bestSeen = seen;
            nearest = distance;
        }
        return best;
    }

    /** The open face nearest a point: books going for someone come out on their side of the wall. */
    static BlockPos door(Level level, BlockPos pos, Vec3 towards) {
        BlockPos best = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (!level.getBlockState(side).isAir()) continue;
            if (best == null || Vec3.atCenterOf(side).distanceToSqr(towards) < Vec3.atCenterOf(best).distanceToSqr(towards)) best = side;
        }
        return best;
    }

    /**
     * A shelf a book could move into now: a plain bookshelf, or a nest with room, with an open face. Books
     * never share: a nest holds wild books or one player's books (owner, null for wild), never both.
     */
    static boolean vacancy(ServerLevel level, BlockPos pos, java.util.UUID owner) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.BOOKSHELF)) return door(level, pos) != null;
        return state.is(Content.nestBlock()) && level.getBlockEntity(pos) instanceof BookNestBlockEntity nest
            && nest.count() < BookNestBlockEntity.MAX && java.util.Objects.equals(nest.owner(), owner) && door(level, pos) != null;
    }

    /** The nearest shelf with a vacancy for a book of this owner (null: wild) round a point, except one; null if there is none in reach. */
    static BlockPos findShelf(ServerLevel level, BlockPos around, BlockPos except, java.util.UUID owner) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-HOME_RANGE, -HOME_RANGE / 2, -HOME_RANGE),
                around.offset(HOME_RANGE, HOME_RANGE / 2, HOME_RANGE))) {
            double d = pos.distSqr(around);
            if (d >= bestDistance || pos.equals(except) || !vacancy(level, pos, owner)) continue;
            bestDistance = d;
            best = pos.immutable();
        }
        return best;
    }

    /** A book flies into the shelf at pos, which becomes a nest if it was a plain bookshelf. False if it can't. */
    static boolean enter(ServerLevel level, BlockPos pos, BookEntity book) {
        if (!vacancy(level, pos, Compat.owner(book))) return false;
        if (level.getBlockState(pos).is(Blocks.BOOKSHELF)) level.setBlockAndUpdate(pos, Content.nestBlock().defaultBlockState());
        return level.getBlockEntity(pos) instanceof BookNestBlockEntity nest && nest.enter(level, book);
    }

    /** A block broken on the server (its game event, from ServerLevelMixin): a bookshelf or a nest breaking sets off the alarm. */
    public static void broken(ServerLevel level, Vec3 at, GameEvent.Context context) {
        BlockState broken = context.affectedState();
        if (broken == null || !Generated.isShelf(broken)) return;
        Entity source = context.sourceEntity();
        // A nest taken with Silk Touch upsets nobody (as a bee nest).
        if (broken.is(Content.nestBlock()) && source instanceof LivingEntity l && BookNestBlock.silkTouch(l.getMainHandItem())) return;
        // Nobody broke it (an explosion, say): the nearest player gets the blame.
        LivingEntity culprit = source instanceof LivingEntity l ? l
            : level.getNearestPlayer(at.x, at.y, at.z, 24, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        if (culprit != null) alarm(level, at, culprit, BlockPos.containing(at));
    }

    /**
     * The alarm: every wild book in the air within ALARM_RANGE of a point that isn't already in a fight goes
     * for the culprit, and every nest of wild books in range lets them all out after them (except the nest at one position, which is being broken
     * and sees to its own).
     */
    static void alarm(ServerLevel level, Vec3 at, LivingEntity culprit, BlockPos except) {
        if (!prey(culprit)) return;
        double r = ALARM_RANGE;
        for (BookEntity book : level.getEntitiesOfClass(BookEntity.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r))) {
            // Books already in a fight stay in it: one chasing a player doesn't drop them for a claimed book that pecked another.
            if (book.distanceToSqr(at) <= r * r && book.getTarget() == null) book.anger(culprit);
        }
        for (BookNestBlockEntity nest : nests(level, at, r)) {
            if (!nest.getBlockPos().equals(except)) nest.releaseWild(level, culprit);
        }
    }

    /** How far from its prey an Archivist's call reaches the books and nests already there, and how far it looks for shelves to fill. */
    private static final double CALL_RANGE = 16;
    private static final int CALL_SHELVES_RANGE = 10;
    /**
     * A soft cap on the call's new nests, as an Evoker's on its vexes: with n wild books already within
     * CALL_RANGE of the prey (flying or in nests), it makes new ones with a chance of (BOOK_CAP - n) / BOOK_CAP,
     * so none at BOOK_CAP. The books already there still come.
     */
    static final int BOOK_CAP = 36;

    /**
     * An Archivist's call: every book in the air and every nest within CALL_RANGE of its prey goes for them,
     * and the nearest plain bookshelves to them with an open face become nests of 2 or 3 books, as the
     * generator makes them, which come out after them too (less often the more wild books are near: see
     * BOOK_CAP). The books go home to those nests afterwards. Returns how many shelves it filled.
     */
    public static int call(ServerLevel level, LivingEntity prey, int shelves) {
        if (!prey(prey)) return 0;
        Vec3 at = prey.position();
        double r = CALL_RANGE;
        List<BookEntity> books = level.getEntitiesOfClass(BookEntity.class, AABB.ofSize(at, 2 * r, 2 * r, 2 * r));
        List<BookNestBlockEntity> nests = nests(level, at, r);
        // Counted before the nests let theirs out, so no book counts twice.
        int wild = (int) books.stream().filter(b -> !b.isOwned() && b.distanceToSqr(at) <= r * r).count();
        for (BookNestBlockEntity nest : nests) if (nest.owner() == null) wild += nest.count();
        for (BookEntity book : books) book.anger(prey);
        for (BookNestBlockEntity nest : nests) nest.releaseWild(level, prey);
        if (level.getRandom().nextInt(BOOK_CAP) < wild) return 0;
        BlockPos around = prey.blockPosition();
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        int range = CALL_SHELVES_RANGE;
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-range, -2, -range), around.offset(range, 4, range))) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.BOOKSHELF) && door(level, pos) != null) found.add(pos.immutable());
        }
        found.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(around)));
        int filled = 0;
        for (BlockPos pos : found) {
            if (filled >= shelves) break;
            level.setBlockAndUpdate(pos, Content.nestBlock().defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof BookNestBlockEntity nest)) continue;
            nest.fill(2 + level.getRandom().nextInt(2));
            nest.releaseAll(level, prey);
            filled++;
        }
        return filled;
    }

    /** One of this player's books was hurt here: their others near it, flying or in nests, go for whoever did it (never the passive ones). */
    static void rally(ServerLevel level, Vec3 at, java.util.UUID owner, LivingEntity by) {
        if (!BookEntity.foe(owner, by)) return;
        double range = BookEntity.GUARD_RANGE;
        for (BookEntity book : level.getEntitiesOfClass(BookEntity.class, new AABB(at, at).inflate(range),
                book -> owner.equals(book.ownerId()) && book.position().distanceToSqr(at) <= range * range)) book.rally(by);
        for (BookNestBlockEntity nest : nests(level, at, range)) if (owner.equals(nest.owner())) nest.rally(level, by);
    }

    /** The nearest monster to a book (as an iron golem picks them: any but creepers) that is within GUARD_RANGE of a point, and that it sees; null for none. */
    static LivingEntity monster(ServerLevel level, Vec3 round, java.util.UUID owner, Vec3 book, java.util.function.Predicate<LivingEntity> sees) {
        double range = BookEntity.GUARD_RANGE;
        return level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(round, round).inflate(range),
                mob -> mob instanceof net.minecraft.world.entity.monster.Enemy && BookEntity.foe(owner, mob) && mob.position().distanceToSqr(round) <= range * range
                    && !mob.isInLava())
            .stream().sorted(java.util.Comparator.comparingDouble(mob -> mob.position().distanceToSqr(book))).filter(sees).findFirst().orElse(null);
    }

    /** The nests within a distance of a point, found from the loaded chunks' block entities (no block scanning). */
    public static java.util.List<BookNestBlockEntity> nests(ServerLevel level, Vec3 at, double range) {
        return near(level, at, range, BookNestBlockEntity.class);
    }

    /** The block entities of one kind within a distance of a point (nests, living lanterns), found the same way. */
    public static <T extends BlockEntity> java.util.List<T> near(ServerLevel level, Vec3 at, double range, Class<T> kind) {
        java.util.List<T> found = new java.util.ArrayList<>();
        int x0 = (int) Math.floor(at.x - range) >> 4, x1 = (int) Math.floor(at.x + range) >> 4;
        int z0 = (int) Math.floor(at.z - range) >> 4, z1 = (int) Math.floor(at.z + range) >> 4;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (kind.isInstance(be) && !be.isRemoved()
                        && Vec3.atCenterOf(be.getBlockPos()).distanceToSqr(at) <= range * range) found.add(kind.cast(be));
                }
            }
        }
        return found;
    }
}
