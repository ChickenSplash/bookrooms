package dev.chickensplash.bookrooms.lantern;

import net.minecraft.nbt.CompoundTag;
import dev.chickensplash.bookrooms.compat.BlockSound;
import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.Library;
import dev.chickensplash.bookrooms.book.BookNestBlock;
import dev.chickensplash.bookrooms.Bookrooms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import dev.chickensplash.bookrooms.compat.Dimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Soulwick: the mob asleep in a soul lantern (see {@link SoulLivingLanternBlock}). A hooded wraith in a long,
 * ragged cloak with no legs, the soul lantern burning where its face should be. It is the one living lantern that
 * roams: within simulation distance of a player, it now and then comes out by itself to wander the library, and hangs itself up
 * again somewhere else.
 *
 * <p><b>A ghost.</b> It walks through bookshelves (and chiseled ones, and book nests) as through air
 * ({@link #passesThrough}, kept by EntityCollisionContextMixin), and finds its way through them too
 * ({@link ShelfWalkNodeEvaluator}); everything else it goes round as any walker does, so it never goes from one floor
 * to another but by the stairs. Inside a shelf it can't strike and sheds soul particles,
 * the one sign of it beyond its sight. Players only see it from VISIBLE_RANGE blocks or nearer, faintly (its
 * renderer); further off it is not drawn at all.
 *
 * <p><b>Waking.</b> Out of a hanging lantern it drifts down as the lantern, slowly, then its cloak pours out of it
 * (EMERGE_TICKS, and nothing can hurt it meanwhile). It hunts only what it sees within its follow range (FOLLOW
 * blocks, as the other two), and only a few blocks up or down (SEEK_HEIGHT): it can't reach other floors.
 * It strikes with a two-handed claw (SLASH_TICKS, landing on SLASH_HIT) that chills: a few seconds of Slowness.
 *
 * <p><b>Lanterns flicker.</b> As it roams, the plain and copper lanterns near it flicker to soul lanterns and back,
 * twice, quickly. Only to the players watching: each flash is a block change sent to them, never made in the world,
 * so nothing is left changed if it dies or its chunk unloads part-way (and then the real lantern is sent again at once).
 * Living lanterns are left alone.
 *
 * <p><b>Going back.</b> After a while with nothing to hunt (a minute or two out on its own, IDLE_TICKS after a hunt)
 * it walks under a ceiling it can hang from, near where it is, and rises into a soul lantern there (RISE_TICKS). With
 * no such ceiling for SETTLE_AFTER more it folds down into a lantern on the floor (SETTLE_TICKS). In peaceful it
 * turns straight back into a lantern.
 */
public final class SoulwickEntity extends Monster implements LanternMob {
    /** How far it hunts: what it sees this near. The other living lanterns hunt to 32. */
    public static final int FOLLOW = 32;
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 20)
        .add(Attributes.ATTACK_DAMAGE, 5)
        .add(Attributes.MOVEMENT_SPEED, 0.25)
        //? if >=1.20.5
        .add(Attributes.STEP_HEIGHT, 1)
        .add(Attributes.FOLLOW_RANGE, FOLLOW)
        .build();

    public static final float WIDTH = 0.8f, HEIGHT = 1.9f, EYE_HEIGHT = 1.6f;
    private static final EntityDimensions STANDING = Dimensions.eyed(EntityDimensions.scalable(WIDTH, HEIGHT), EYE_HEIGHT);
    /** A lantern's own size: what it is while it drifts down, comes out, rises and folds. */
    private static final EntityDimensions LANTERN = Dimensions.eyed(EntityDimensions.scalable(0.375f, 0.5625f), 0.3f);

    /** What it is doing besides living: drifting down as a lantern, coming out of it, rising back into one, folding down on the floor. */
    public static final byte NORMAL = 0, DRIFTING = 1, EMERGING = 2, RISING = 3, SETTLING = 4;
    /** How long each takes; the renderer's poses are timed by these. */
    public static final int EMERGE_TICKS = 30, RISE_TICKS = 30, SETTLE_TICKS = 30;
    /** The claw: its length and the tick it lands. */
    public static final int SLASH_TICKS = 14, SLASH_HIT = 6;
    /** Players see it from this near, fully from FADE_FROM nearer than that (its renderer). */
    public static final double VISIBLE_RANGE = 5, FADE_FROM = 2;
    /** How fast it drifts down, blocks a tick. */
    private static final double DRIFT_SPEED = 0.08;
    private static final byte SLASH_EVENT = 4;
    /** The claw: reach (to its prey's edge), wait between, and the Slowness it leaves (ticks). */
    private static final double SLASH_REACH = 1.6;
    private static final int SLASH_WAIT = 30, CHILL_TICKS = 60;
    /** It looks for prey only this far up and down. */
    private static final double SEEK_HEIGHT = 4;
    /** Out on its own it roams this long (to twice this) before it goes back; after a hunt, IDLE_TICKS. Then SETTLE_AFTER more with no ceiling and it settles on the floor. */
    private static final int ROAM_TICKS = 1200, IDLE_TICKS = 400, SETTLE_AFTER = 600;
    /** A ceiling it can go back to is at most this many blocks above its floor, and it looks for one this far round itself. */
    private static final int CEILING_REACH = 6, ROOST_RANGE = 10;
    /** How far down a hanging lantern can drift (as far as it watches, see {@link Lanterns}), and the longest a drift is waited out. */
    private static final int MAX_DROP = 48, DRIFT_LIMIT = 900;
    /** The flicker: lanterns this far round it (and this far up and down), looked for this often, and to whom it shows. */
    private static final int FLICKER_RANGE = 6, FLICKER_HEIGHT = 3, FLICKER_EVERY = 80, FLICKER_MAX = 4;
    private static final double FLICKER_SEEN = 48;
    /** The ticks of a flicker at which a lantern turns to soul, and back: twice, quickly. */
    private static final int[] FLICKER_SOUL = {0, 6}, FLICKER_BACK = {3, 9};

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(SoulwickEntity.class, EntityDataSerializers.BYTE);
    /** How far above its feet the lantern block it rises into is, in blocks. */
    private static final EntityDataAccessor<Float> ANCHOR = SynchedEntityData.defineId(SoulwickEntity.class, EntityDataSerializers.FLOAT);

    /** Ticks since what it is doing last changed, and into the claw (-1 for none): counted on both sides. */
    public int kindAge, slashTicks = -1;
    /** For the renderer: how far roused to a hunt it is, 0 to 1, with last tick's value. */
    public float aggroAnim, aggroAnimO;

    /** The block it is going back to hang in, the floor under it, and where it rises from. */
    private BlockPos roost;
    private double riseFrom;
    private int idle, roamFor = ROAM_TICKS, slashWait, searchWait, walking, flickerWait = FLICKER_EVERY;
    private final List<Flicker> flickers = new ArrayList<>();
    private final boolean ready;

    /** A lantern flickering: where, what it shows as soul, and the tick it began. */
    private record Flicker(BlockPos pos, BlockState soul, int start) {}

    public SoulwickEntity(EntityType<? extends SoulwickEntity> type, Level level) {
        super(type, level);
        xpReward = 15;
        // (Before 1.20.5 how high it steps is not an attribute.)
        //? if <1.20.5
        //setMaxUpStep(1);
        ready = true;
    }

    /** What it walks through: bookshelves, chiseled bookshelves and book nests. */
    public static boolean isShelf(BlockState state) {
        return state.is(Blocks.BOOKSHELF) || state.is(Blocks.CHISELED_BOOKSHELF) || state.getBlock() instanceof BookNestBlock;
    }

    /**
     * Whether this block is no more than air to it: a shelf, unless it stands on it (its top at or under its feet), so
     * it walks on shelves as on any floor and never sinks into one.
     */
    public boolean passesThrough(BlockState state, BlockPos pos) {
        return isShelf(state) && pos.getY() + 1 > getY() + 1.0e-4;
    }

    /** Whether it is in a shelf now: at its feet or its head. */
    public boolean inShelf() {
        BlockPos feet = BlockPos.containing(getX(), getY() + 0.1, getZ());
        return isShelf(level().getBlockState(feet)) || isShelf(level().getBlockState(BlockPos.containing(getX(), getY() + HEIGHT - 0.2, getZ())));
    }

    @Override
    //? if >=1.20.5 {
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
    //?} else {
    /*protected void defineSynchedData() {
        super.defineSynchedData();
        var builder = new dev.chickensplash.bookrooms.compat.SynchedData(entityData);
    *///?}
        builder.define(KIND, NORMAL);
        builder.define(ANCHOR, 3f);
    }

    public byte kind() {
        return entityData.get(KIND);
    }

    /** The lantern block it rises into: how far above its feet (where it rose from), in blocks. */
    public float anchor() {
        return entityData.get(ANCHOR);
    }

    private void setKind(byte kind) {
        entityData.set(KIND, kind);
        kindAge = 0;
        setNoGravity(kind == DRIFTING || kind == RISING);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            kindAge = 0;
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        if (!ready) return STANDING;
        return kind() == NORMAL ? STANDING : LANTERN;
    }

    //? if <1.20.5 {
    /*@Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dev.chickensplash.bookrooms.compat.Dimensions.eyeHeight(dimensions, super.getStandingEyeHeight(pose, dimensions));
    }
    *///?}

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Busy());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new Fight());
        goalSelector.addGoal(3, new GoBack());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SoulwickEntity.class));
        // The nearest prey it sees, on its own floor or near it (it can't get to another); once seen, followed seen or not, through the shelves.
        //? if >=1.21.2
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false, (entity, level) -> Library.isPrey(entity)) {
        //? else
        //targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false, entity -> Library.isPrey(entity)) {
            @Override
            protected AABB getTargetSearchArea(double range) {
                return mob.getBoundingBox().inflate(range, SEEK_HEIGHT, range);
            }
        });
    }

    /** A walker's way-finding, through shelves. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxVisitedNodes) {
                nodeEvaluator = new ShelfWalkNodeEvaluator();
                nodeEvaluator.setCanPassDoors(true);
                return new PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
    }

    /** It never jumps inside a shelf: that would lift its feet over the shelf below and stand it up in the wall. */
    @Override
    public void jumpFromGround() {
        if (!inShelf()) super.jumpFromGround();
    }

    /** No wall smothers a ghost. */
    @Override
    public boolean isInWall() {
        return false;
    }

    // ---- waking ----

    /**
     * Room to come out where its lantern would come down, shelves being no obstacle, nor the lantern itself (still
     * there when this is asked: a standing one is in the way of the body that replaces it, as the Chainwarden's is).
     */
    @Override
    public boolean hasRoom(ServerLevel level, BlockPos lantern, BlockState state) {
        double floor = state.getValue(LanternBlock.HANGING) ? floorUnder(level, lantern) : lantern.getY();
        return !Double.isNaN(floor) && fits(level, lantern.getX() + 0.5, floor, lantern.getZ() + 0.5, lantern);
    }

    /** The top of the first thing to stand on under a block, or NaN within MAX_DROP. */
    private static double floorUnder(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 1; i <= MAX_DROP && pos.getY() - i >= Compat.minY(level); i++) {
            at.setY(pos.getY() - i);
            VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
            if (!shape.isEmpty()) return at.getY() + shape.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }

    /** Whether it could stand here: nothing it can't pass through where its body would be (but the block at ignore, if given). */
    private static boolean fits(ServerLevel level, double x, double y, double z, BlockPos ignore) {
        AABB box = STANDING.makeBoundingBox(x, y, z).deflate(0.01, 0, 0.01).setMinY(y + 0.01);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (isShelf(state) || pos.equals(ignore)) continue;
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty() && shape.move(pos.getX(), pos.getY(), pos.getZ()).bounds().intersects(box)) return false;
        }
        return true;
    }

    @Override
    public void woken(BlockPos lantern, BlockState state, LivingEntity prey) {
        roost = null;
        idle = 0;
        roamFor = prey != null ? IDLE_TICKS : ROAM_TICKS + random.nextInt(ROAM_TICKS);
        slashTicks = -1;
        setKind(state.getValue(LanternBlock.HANGING) ? DRIFTING : EMERGING);
        if (prey != null) setTarget(prey);
    }

    private static BlockState lantern(boolean hanging) {
        return Content.soulwickLantern().defaultBlockState().setValue(LanternBlock.HANGING, hanging);
    }

    // ---- every tick ----

    @Override
    public void tick() {
        super.tick();
        kindAge++;
        if (slashTicks >= 0 && ++slashTicks >= SLASH_TICKS) slashTicks = -1;
        if (!(level() instanceof ServerLevel level)) {
            aggroAnimO = aggroAnim;
            aggroAnim += ((isAggressive() ? 1 : 0) - aggroAnim) * 0.2f;
            // Just seen: no easing into what it is already doing.
            if (tickCount <= 1) aggroAnimO = aggroAnim = isAggressive() ? 1 : 0;
            return;
        }
        if (slashWait > 0) slashWait--;
        flicker(level);
        switch (kind()) {
            case DRIFTING -> {
                if (kindAge == 1) playSound(Content.SOULWICK_STIR, 1, 0.7f);
                setDeltaMovement(0, -DRIFT_SPEED, 0);
                if (onGround() || kindAge > DRIFT_LIMIT) {
                    setDeltaMovement(Vec3.ZERO);
                    setKind(EMERGING);
                }
            }
            case EMERGING -> {
                if (kindAge % 6 == 1) playSound(Content.SOULWICK_STIR, 1, 0.6f + kindAge * 0.02f);
                if (kindAge % 3 == 0) level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.3, getZ(), 1, 0.2, 0.3, 0.2, 0.01);
                if (kindAge >= EMERGE_TICKS) setKind(NORMAL);
            }
            case RISING -> {
                setDeltaMovement(Vec3.ZERO);
                setPos(getX(), Mth.lerp(Math.min(1, kindAge / (double) RISE_TICKS), riseFrom, roost == null ? riseFrom : roost.getY()), getZ());
                if (kindAge % 6 == 1) playSound(Content.SOULWICK_STIR, 1, 1.2f - kindAge * 0.015f);
                if (kindAge >= RISE_TICKS) sleep(level, roost, true);
            }
            case SETTLING -> {
                if (kindAge % 6 == 1) playSound(Content.SOULWICK_STIR, 1, 0.8f);
                if (kindAge >= SETTLE_TICKS) sleep(level, blockPosition(), false);
            }
            default -> awake(level);
        }
    }

    /** It turns into its lantern at pos. Where it can't (something is in the way by now) it is a Soulwick a while longer. */
    private void sleep(ServerLevel level, BlockPos pos, boolean hanging) {
        if (pos != null && Lanterns.hang(level, pos, lantern(hanging), this)) {
            playSound(Content.SOULWICK_STIR, 1, 1.4f);
            // As a soul lantern being put up (the same sounds as a lantern), as the other two do going back in.
            BlockSound.PLACE.of(Blocks.SOUL_LANTERN, level).ifPresent(sound -> level.playSound(null, pos, sound, getSoundSource(), 1, 0.8f));
            return;
        }
        if (kind() == RISING) setPos(getX(), riseFrom, getZ());
        roost = null;
        idle = roamFor - 100;
        setKind(NORMAL);
    }

    /** About: the claw runs its course, shelves shed soul, and with nothing to kill it counts towards going back. */
    private void awake(ServerLevel level) {
        if (slashTicks == SLASH_HIT) slash(level);
        if (tickCount % 5 == 0 && inShelf()) level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1, getZ(), 1, 0.3, 0.5, 0.3, 0.01);
        if (getTarget() != null) {
            idle = 0;
            roamFor = IDLE_TICKS;
            roost = null;
            return;
        }
        idle++;
        if (idle < roamFor || roost != null || searchWait-- > 0) return;
        searchWait = 60;
        walking = 0;
        roost = findRoost(level);
        // No ceiling to go back to for a good while: a lantern on the floor, where it stands (not in a wall).
        if (roost == null && idle >= roamFor + SETTLE_AFTER && onGround() && !inShelf() && Lanterns.canHang(level, blockPosition(), lantern(false))) {
            navigation.stop();
            setKind(SETTLING);
        }
    }

    /** In peaceful it turns straight back into a lantern, on the floor where it stands, or failing that where it was going to hang. */
    @Override
    public void checkDespawn() {
        if (!(level() instanceof ServerLevel level) || level.getDifficulty() != Difficulty.PEACEFUL || kind() != NORMAL || !onGround()) return;
        setTarget(null);
        if (!inShelf() && Lanterns.hang(level, blockPosition(), lantern(false), this)) return;
        if (roost != null) Lanterns.hang(level, roost, lantern(true), this);
    }

    // ---- the flicker ----

    /** Now and then while it roams, the lanterns near it flicker to soul and back; each flicker under way runs its course. */
    private void flicker(ServerLevel level) {
        for (int i = flickers.size() - 1; i >= 0; i--) {
            Flicker flicker = flickers.get(i);
            int age = tickCount - flicker.start;
            for (int at : FLICKER_SOUL) if (age == at) show(level, flicker, true);
            for (int at : FLICKER_BACK) if (age == at) show(level, flicker, false);
            if (age >= FLICKER_BACK[FLICKER_BACK.length - 1]) flickers.remove(i);
        }
        if (kind() != NORMAL || --flickerWait > 0) return;
        flickerWait = FLICKER_EVERY / 2 + random.nextInt(FLICKER_EVERY);
        BlockPos centre = blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-FLICKER_RANGE, -FLICKER_HEIGHT, -FLICKER_RANGE), centre.offset(FLICKER_RANGE, FLICKER_HEIGHT + 2, FLICKER_RANGE))) {
            if (flickers(level.getBlockState(pos))) found.add(pos.immutable());
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(position())));
        for (int i = 0; i < found.size() && i < FLICKER_MAX; i++) {
            BlockPos pos = found.get(i);
            BlockState state = level.getBlockState(pos);
            BlockState soul = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, state.getValue(LanternBlock.HANGING))
                .setValue(LanternBlock.WATERLOGGED, state.getValue(LanternBlock.WATERLOGGED));
            // A lantern a little further off flickers a moment later.
            flickers.add(new Flicker(pos, soul, tickCount + i * 2));
        }
    }

    /** The lanterns that flicker: the game's plain and copper ones, not soul lanterns, and not the living ones. */
    private static boolean flickers(BlockState state) {
        return state.getBlock() instanceof LanternBlock && !(state.getBlock() instanceof LivingLanternBlock) && !state.is(Blocks.SOUL_LANTERN);
    }

    /** Shows the players near a lantern as soul, or as it really is (whatever that is by now). */
    private void show(ServerLevel level, Flicker flicker, boolean soul) {
        if (soul && !flickers(level.getBlockState(flicker.pos))) return;
        ClientboundBlockUpdatePacket packet = soul ? new ClientboundBlockUpdatePacket(flicker.pos, flicker.soul) : new ClientboundBlockUpdatePacket(level, flicker.pos);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(Vec3.atCenterOf(flicker.pos)) < FLICKER_SEEN * FLICKER_SEEN) player.connection.send(packet);
        }
        if (soul) level.playSound(null, flicker.pos, Compat.sound(SoundEvents.SOUL_ESCAPE), SoundSource.HOSTILE, 0.25f, 1.4f + random.nextFloat() * 0.3f);
    }

    /** Gone (dead, hung up, unloaded) part-way through a flicker: the real lanterns are sent again at once. */
    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            for (Flicker flicker : flickers) show(level, flicker, false);
            flickers.clear();
        }
        super.remove(reason);
    }

    // ---- fighting ----

    private void startSlash(ServerLevel level) {
        slashTicks = 0;
        slashWait = SLASH_WAIT;
        level.broadcastEntityEvent(this, SLASH_EVENT);
        playSound(Content.SOULWICK_CLAW, 1, 1.3f);
    }

    /** The claw lands: what it is fighting, if still in reach and in sight, is hit and chilled. */
    private void slash(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !inReach(target) || !hasLineOfSight(target)) return;
        if (Compat.attack(this, level, target)) target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CHILL_TICKS, 0), this);
    }

    private boolean inReach(LivingEntity target) {
        double dx = target.getX() - getX(), dz = target.getZ() - getZ(), reach = SLASH_REACH + target.getBbWidth() / 2 + WIDTH / 2;
        return dx * dx + dz * dz < reach * reach && target.getY() < getY() + HEIGHT && target.getY() + target.getBbHeight() > getY() - 0.5;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SLASH_EVENT) slashTicks = 0;
        else super.handleEntityEvent(id);
    }

    // ---- going back ----

    /** Whether a block will do to hang in: free, with a ceiling to hang from, at most CEILING_REACH over a floor where it can stand. */
    private boolean roostable(ServerLevel level, BlockPos pos) {
        if (!Lanterns.canHang(level, pos, lantern(true))) return false;
        double floor = floorUnder(level, pos);
        return !Double.isNaN(floor) && pos.getY() + 1 - floor >= HEIGHT && pos.getY() - floor <= CEILING_REACH
            && !isShelf(level.getBlockState(BlockPos.containing(pos.getX(), floor, pos.getZ()))) && fits(level, pos.getX() + 0.5, floor, pos.getZ() + 0.5, null);
    }

    /** The block to hang in over a column, looking up from about its own feet, or null. */
    private BlockPos roostOver(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, 0, z);
        int y = blockPosition().getY();
        if (!level.getBlockState(at.setY(y)).getCollisionShape(level, at).isEmpty()) return null;
        for (int i = 1; i <= CEILING_REACH; i++) {
            if (level.getBlockState(at.setY(y + i)).getCollisionShape(level, at).isEmpty()) continue;
            BlockPos pos = new BlockPos(x, y + i - 1, z);
            return roostable(level, pos) ? pos : null;
        }
        return null;
    }

    /** Where to go back up: the nearest ceiling that will do and that it can get under. */
    private BlockPos findRoost(ServerLevel level) {
        BlockPos feet = blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (int dx = -ROOST_RANGE; dx <= ROOST_RANGE; dx++) {
            for (int dz = -ROOST_RANGE; dz <= ROOST_RANGE; dz++) {
                BlockPos pos = roostOver(level, feet.getX() + dx, feet.getZ() + dz);
                if (pos != null) found.add(pos);
            }
        }
        found.sort(Comparator.comparingDouble(pos -> Mth.square(pos.getX() - feet.getX()) + Mth.square(pos.getZ() - feet.getZ())));
        for (int i = 0; i < found.size() && i < 6; i++) {
            BlockPos pos = found.get(i);
            if (pos.getX() == feet.getX() && pos.getZ() == feet.getZ()) return pos;
            Path path = navigation.createPath(BlockPos.containing(pos.getX() + 0.5, floorUnder(level, pos), pos.getZ() + 0.5), 0);
            if (path != null && path.canReach()) return pos;
        }
        return null;
    }

    // ---- what it is ----

    /** As a lantern, and half one, nothing hurts it (as a warden digging in or out). */
    //? if >=1.21.2 {
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return kind() != NORMAL && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }
    //?} else {
    /*@Override
    public boolean isInvulnerableTo(DamageSource source) {
        return kind() != NORMAL && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }
    *///?}

    // Undead: by the tag data/minecraft/tags/entity_type/undead.json, and before 1.20.5, which has no such tag, by this.
    //? if <1.20.5 {
    /*@Override
    public net.minecraft.world.entity.MobType getMobType() {
        return net.minecraft.world.entity.MobType.UNDEAD;
    }
    *///?}

    @Override
    public boolean isPushable() {
        return kind() == NORMAL && super.isPushable();
    }

    @Override
    //? if >=1.21.5
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
    //? else
    //public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
    //?} else {
    /*@Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ValueOutput out = new ValueOutput(tag, level().registryAccess());
    *///?}
        out.putByte("Kind", kind());
        out.putInt("KindAge", kindAge);
        out.putInt("Idle", idle);
        out.putInt("RoamFor", roamFor);
        out.putDouble("RiseFrom", riseFrom);
        out.storeNullable("Roost", BlockPos.CODEC, roost);
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
    //?} else {
    /*@Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ValueInput in = new ValueInput(tag, level().registryAccess());
    *///?}
        // One saved before its health changed comes back with today's.
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(ATTRIBUTES.getBaseValue(Attributes.MAX_HEALTH));
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
        setKind(in.getByteOr("Kind", NORMAL));
        kindAge = in.getIntOr("KindAge", 0);
        idle = in.getIntOr("Idle", 0);
        roamFor = in.getIntOr("RoamFor", ROAM_TICKS);
        riseFrom = in.getDoubleOr("RiseFrom", getY());
        roost = in.read("Roost", BlockPos.CODEC).orElse(null);
        // Saved part-way up with nowhere left to go: it stands where it rose from.
        if (kind() == RISING && roost == null) setKind(NORMAL);
    }

    // ---- sounds: quiet, a ghost's ----

    @Override
    protected SoundEvent getAmbientSound() {
        return kind() == NORMAL ? Content.SOULWICK_AMBIENT : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f + random.nextFloat() * 0.2f;
    }

    /** Its sounds are its own (Bookrooms.SOULWICK_*), at different pitches. */
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Content.SOULWICK_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Content.SOULWICK_DEATH;
    }

    /** It has no feet to step with. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    /** Coming out, going back up or folding down: it does nothing else. */
    private final class Busy extends Goal {
        Busy() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return kind() != NORMAL;
        }

        @Override
        public void start() {
            navigation.stop();
        }
    }

    /** It goes at what it is fighting, through shelves if that is the way, and claws it in reach: never from inside a shelf. */
    private final class Fight extends Goal {
        private int repath;

        Fight() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return kind() == NORMAL && target != null && target.isAlive();
        }

        /** Seen by the players' games: its arms come up. */
        @Override
        public void start() {
            setAggressive(true);
        }

        @Override
        public void stop() {
            setAggressive(false);
            navigation.stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || !(level() instanceof ServerLevel level)) return;
            getLookControl().setLookAt(target, 30, 30);
            if (slashTicks >= 0) return;
            if (inReach(target) && !inShelf() && getSensing().hasLineOfSight(target)) {
                navigation.stop();
                if (slashWait <= 0) startSlash(level);
                return;
            }
            if (--repath <= 0 || navigation.isDone()) {
                repath = 10;
                navigation.moveTo(target, 1.0);
            }
        }
    }

    /** Done roaming: it goes under the ceiling it chose and rises into a lantern there. */
    private final class GoBack extends Goal {
        GoBack() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return kind() == NORMAL && roost != null && getTarget() == null;
        }

        @Override
        public void stop() {
            navigation.stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (roost == null || !(level() instanceof ServerLevel level)) return;
            // Can't get there, or it will no longer do: look again later.
            if (!roostable(level, roost) || ++walking > 400) {
                roost = null;
                return;
            }
            double floor = floorUnder(level, roost);
            Vec3 at = new Vec3(roost.getX() + 0.5, floor, roost.getZ() + 0.5);
            double dx = at.x - getX(), dz = at.z - getZ(), distance = dx * dx + dz * dz;
            if (distance < 0.4 * 0.4 && Math.abs(getY() - floor) < 0.6 && onGround()) {
                navigation.stop();
                setPos(at.x, getY(), at.z);
                riseFrom = getY();
                entityData.set(ANCHOR, (float) (roost.getY() - getY()));
                setKind(RISING);
            } else if (distance < 1.5 * 1.5) {
                // The last step is taken straight: a route counts as finished a little short of the middle of the block.
                navigation.stop();
                getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.8);
            } else if (walking % 20 == 1 || navigation.isDone()) {
                navigation.moveTo(at.x, at.y, at.z, 0.8);
            }
        }
    }
}
