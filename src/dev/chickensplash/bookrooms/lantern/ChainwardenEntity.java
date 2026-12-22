package dev.chickensplash.bookrooms.lantern;

import net.minecraft.nbt.CompoundTag;
import dev.chickensplash.bookrooms.compat.BlockSound;
import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.Library;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Chainwarden: the mob asleep in an iron lantern (see {@link LivingLanternBlock}). An iron cage on two legs
 * built round the lantern, a helm on top, and a fist on a chain for each arm. It is the heaviest hitter in the
 * library, and slow.
 *
 * <p><b>Waking.</b> The lantern lets go of the ceiling and falls as a lantern, lantern-sized, however far (a
 * gallery's well is 30 blocks), and takes no harm from it. Where it lands it unfolds (UNFOLD_TICKS, and nothing
 * can hurt it meanwhile): the cage out of the lantern, shoulders, helm, fists, and last its legs, which stand it
 * up. It needs room to stand (WIDTH by HEIGHT) within half a block of where it lands, or the lantern sleeps on
 * ({@link #hasRoom}); one broken loose where there is no room lands as a lantern standing on the floor.
 *
 * <p><b>Fighting.</b> It kills what the library's hunters kill ({@link Library#isPrey}), and the library's own
 * only when they hurt it. In reach it raises both fists and brings them down (SLAM_TICKS, landing on tick
 * SLAM_HIT): everything foreign under them is hit and thrown upward, as an iron golem throws. Prey further off
 * (PULL_MIN blocks or more) with a clear straight line to it, however far within its follow range, gets its right
 * fist thrown on its chain: caught, the prey is dragged all the way in to its feet, and it throws again a second or
 * two after each pull, so running in the open never loses it. The chain never goes through a wall: getting a corner
 * between them stops a throw, and breaks a drag.
 *
 * <p><b>Going back.</b> With nothing to kill for IDLE_TICKS it walks under a ceiling its chain can reach (the
 * place it hung, if that is one), throws its fist up (THROW_TICKS: hurt it or show it prey in that time and it
 * stays down), and hauls itself up, folding as it rises (HAUL_TICKS), into the lantern block again, which keeps
 * it as it is. With no such ceiling for SETTLE_AFTER more it folds down where it stands into a lantern on the
 * floor (SETTLE_TICKS). In peaceful it turns straight back into a lantern.
 */
public final class ChainwardenEntity extends Monster implements LanternMob {
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 60)
        .add(Attributes.ARMOR, 6)
        .add(Attributes.ATTACK_DAMAGE, 14)
        .add(Attributes.ATTACK_KNOCKBACK, 1)
        .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
        .add(Attributes.MOVEMENT_SPEED, 0.23)
        //? if >=1.20.5
        .add(Attributes.STEP_HEIGHT, 1)
        .add(Attributes.FOLLOW_RANGE, 32)
        .build();

    public static final float WIDTH = 1.4f, HEIGHT = 2.8f;
    private static final EntityDimensions STANDING = Dimensions.eyed(EntityDimensions.scalable(WIDTH, HEIGHT), 2.45f);
    /** A lantern's own size: what it is while it falls, unfolds and folds. */
    private static final EntityDimensions LANTERN = Dimensions.eyed(EntityDimensions.scalable(0.375f, 0.5625f), 0.3f);

    /** What it is doing besides living: on its way down as a lantern, unfolding, throwing its fist at the ceiling, hauling itself up, folding down on the floor. */
    public static final byte NORMAL = 0, FALLING = 1, UNFOLDING = 2, THROWING = 3, HAULING = 4, SETTLING = 5;
    /** How long each takes. The renderer's poses (and design/chainwarden.html) are timed by these. */
    public static final int UNFOLD_TICKS = 40, THROW_TICKS = 16, HAUL_TICKS = 50, SETTLE_TICKS = 30;
    /** The slam: its length, and the tick the fists land. The chain pull: its length, the tick the fist reaches its prey, and the tick it lets go. */
    public static final int SLAM_TICKS = 20, SLAM_HIT = 8, PULL_TICKS = 30, PULL_HIT = 10, PULL_DRAG_END = 22;
    /** The entity events that start the slam and the chain pull on the client. */
    private static final byte SLAM_EVENT = 4, PULL_EVENT = 61;

    /** A slam starts with prey this near (to its edge), lands this far in front, and hits everything this far round that; then it waits before the next. */
    private static final double SLAM_REACH = 2.3, SLAM_FORWARD = 1.6, SLAM_RADIUS = 1.3;
    private static final int SLAM_WAIT = 36;
    /** A shield that blocks a slam is knocked out of use this long, in seconds, as by an axe. */
    private static final float SHIELD_DISABLE = 5;
    /** How hard what it hits is thrown upward (an iron golem's is 0.4), less the victim's knockback resistance. */
    private static final double THROW_UP = 0.5;
    /**
     * The chain pull: prey at least this far from its shoulders, and as far as its follow range. The fist still
     * catches prey that has got this much further off by the time it arrives.
     */
    private static final double PULL_MIN = 4.5, PULL_SLACK = 3;
    /** What the fist does when it catches, how fast it drags (blocks a tick), and how far in front of itself it lets go. */
    private static final float PULL_DAMAGE = 4;
    private static final double PULL_SPEED = 0.6, PULL_TO = 1.8;
    /** Ticks between pulls (this to half as much again), into a fight before the first, and the longest one drag lasts. */
    private static final int PULL_WAIT = 20, PULL_FIRST = 10, DRAG_LIMIT = 100;
    /** Nothing to kill for this long (20 seconds) and it goes back; this much longer with no ceiling in reach (30 seconds) and it settles on the floor. */
    private static final int IDLE_TICKS = 400, SETTLE_AFTER = 600;
    /** A ceiling it can go back to is at most this many blocks above the floor it stands on, and it looks for one this far round itself. */
    private static final int CEILING_REACH = 7, ROOST_RANGE = 8;
    /** Prey this near, in plain sight, stops it throwing its fist up. */
    private static final double SPOT_RANGE = 10;
    /** How far down a hanging lantern can fall (as far as it watches, see {@link Lanterns}), and the longest a fall is waited out. */
    private static final int MAX_DROP = 48, FALL_LIMIT = 600;
    /** Where it may stand up, from where its lantern lands: there, or as near as it fits. */
    private static final double[] SHIFTS = {0, 0, 0.3, 0, -0.3, 0, 0, 0.3, 0, -0.3, 0.3, 0.3, -0.3, 0.3, 0.3, -0.3, -0.3, -0.3,
        0.5, 0, -0.5, 0, 0, 0.5, 0, -0.5, 0.5, 0.5, -0.5, 0.5, 0.5, -0.5, -0.5, -0.5};

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(ChainwardenEntity.class, EntityDataSerializers.BYTE);
    /** How far above its feet the ceiling it throws its fist at is, in blocks. */
    private static final EntityDataAccessor<Float> ANCHOR = SynchedEntityData.defineId(ChainwardenEntity.class, EntityDataSerializers.FLOAT);
    /** What it is fighting: that entity's id plus one, or 0. The renderer draws the chain pull to it. */
    private static final EntityDataAccessor<Integer> PREY = SynchedEntityData.defineId(ChainwardenEntity.class, EntityDataSerializers.INT);
    /** It has caught what it threw its fist at and is dragging it in: the pull holds at its last dragging tick for as long as this is set. */
    private static final EntityDataAccessor<Boolean> DRAGGING = SynchedEntityData.defineId(ChainwardenEntity.class, EntityDataSerializers.BOOLEAN);

    /** Ticks since what it is doing last changed, and into the slam and the chain pull (-1 for none): all counted on both sides. */
    public int kindAge, slamTicks = -1, pullTicks = -1;
    /** On the client: where what it pulls was last seen (its middle). */
    private Vec3 pullAt;

    /** The block it hung in, and the one it is going back to hang in. */
    private BlockPos home, roost;
    /** Where it stands up, or folds down. */
    private Vec3 spot;
    private int idle, slamWait, pullWait = PULL_FIRST, searchWait, walking;
    private LivingEntity pulled;
    private boolean caught;
    private int dragTicks;
    private final boolean ready;

    public ChainwardenEntity(EntityType<? extends ChainwardenEntity> type, Level level) {
        super(type, level);
        xpReward = 25;
        // (Before 1.20.5 how high it steps is not an attribute.)
        //? if <1.20.5
        //setMaxUpStep(1);
        ready = true;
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
        builder.define(ANCHOR, 4f);
        builder.define(PREY, 0);
        builder.define(DRAGGING, false);
    }

    public byte kind() {
        return entityData.get(KIND);
    }

    /** The ceiling it is going back up to: how far above its feet, in blocks. */
    public float anchor() {
        return entityData.get(ANCHOR);
    }

    private void setKind(byte kind) {
        entityData.set(KIND, kind);
        kindAge = 0;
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

    /** Lantern-sized whenever it is not all there: falling, unfolding, hauling itself up (when it is drawn rising, its feet where they were) and folding down. */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        if (!ready) return STANDING;
        byte kind = kind();
        return kind == NORMAL || kind == THROWING ? STANDING : LANTERN;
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
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        // The library's own it leaves alone until they hurt it; another Chainwarden never.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, ChainwardenEntity.class));
        targetSelector.addGoal(2, Library.seek(this, entity -> true));
    }

    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target);
        entityData.set(PREY, target == null ? 0 : target.getId() + 1);
    }

    // ---- waking ----

    /** Room to stand, at most half a block from under the lantern, on the floor it would land on. */
    @Override
    public boolean hasRoom(ServerLevel level, BlockPos lantern, BlockState state) {
        double floor = lantern.getY();
        if (state.getValue(LanternBlock.HANGING)) {
            floor = Double.NaN;
            BlockPos.MutableBlockPos at = lantern.mutable();
            for (int i = 1; i <= MAX_DROP && lantern.getY() - i >= Compat.minY(level); i++) {
                at.setY(lantern.getY() - i);
                VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
                if (shape.isEmpty()) continue;
                floor = at.getY() + shape.max(Direction.Axis.Y);
                break;
            }
            if (Double.isNaN(floor)) return false;
        }
        return fit(level, lantern.getX() + 0.5, floor, lantern.getZ() + 0.5, lantern) != null;
    }

    @Override
    public void woken(BlockPos lantern, BlockState state, LivingEntity prey) {
        home = state.getValue(LanternBlock.HANGING) ? lantern.immutable() : null;
        roost = null;
        spot = null;
        idle = 0;
        slamTicks = pullTicks = -1;
        pullWait = PULL_FIRST;
        setKind(FALLING);
        if (prey != null) setTarget(prey);
    }

    /** Where it can stand near a point on a floor, the nearest first, or null. A block to leave out of it: the lantern it still is. */
    private static Vec3 fit(ServerLevel level, double x, double y, double z, BlockPos ignore) {
        for (int i = 0; i < SHIFTS.length; i += 2) {
            if (free(level, x + SHIFTS[i], y, z + SHIFTS[i + 1], ignore)) return new Vec3(x + SHIFTS[i], y, z + SHIFTS[i + 1]);
        }
        return null;
    }

    private static boolean free(ServerLevel level, double x, double y, double z, BlockPos ignore) {
        AABB box = STANDING.makeBoundingBox(x, y, z).deflate(0.01, 0, 0.01).setMinY(y + 0.01);
        AABB left = ignore == null ? null : new AABB(ignore).inflate(0.001);
        for (VoxelShape shape : level.getBlockCollisions(null, box)) {
            AABB bounds = shape.bounds();
            if (left != null && left.contains(bounds.minX, bounds.minY, bounds.minZ) && left.contains(bounds.maxX, bounds.maxY, bounds.maxZ)) continue;
            return false;
        }
        return true;
    }

    private static BlockState lantern(boolean hanging) {
        return Content.chainwardenLantern().defaultBlockState().setValue(LanternBlock.HANGING, hanging);
    }

    // ---- every tick ----

    @Override
    public void tick() {
        super.tick();
        kindAge++;
        if (slamTicks >= 0 && ++slamTicks >= SLAM_TICKS) slamTicks = -1;
        // A drag lasts as long as it takes: the pull waits on its last dragging tick until the prey is in or lost.
        boolean held = pullTicks == PULL_DRAG_END - 1 && entityData.get(DRAGGING);
        if (pullTicks >= 0 && !held && ++pullTicks >= PULL_TICKS) pullTicks = -1;
        if (!(level() instanceof ServerLevel level)) {
            Entity prey = prey();
            if (prey != null) pullAt = prey.getBoundingBox().getCenter();
            return;
        }
        if (slamWait > 0) slamWait--;
        if (pullWait > 0) pullWait--;
        switch (kind()) {
            case FALLING -> {
                if (kindAge == 1) sound(Blocks.IRON_CHAIN, BlockSound.BREAK, 1, 0.8f);
                if (onGround() || kindAge > FALL_LIMIT) land(level);
            }
            case UNFOLDING -> {
                slide(0.2);
                if (kindAge >= 8 && kindAge < 32 && kindAge % 6 == 2) sound(Blocks.IRON_CHAIN, BlockSound.PLACE, 1, 0.7f + kindAge * 0.01f);
                if (kindAge == 34) playSound(SoundEvents.IRON_GOLEM_STEP, 1, 0.6f);
                if (kindAge >= UNFOLD_TICKS) setKind(NORMAL);
            }
            case THROWING -> {
                slide(0.3);
                if (kindAge == 6) sound(Blocks.IRON_CHAIN, BlockSound.HIT, 1, 1.3f);
                if (getTarget() != null || roost == null || kindAge % 2 == 0 && spotsPrey(level)) setKind(NORMAL);
                else if (kindAge >= THROW_TICKS) {
                    if (Double.isNaN(roostFloor(level, roost))) {
                        roost = null;
                        setKind(NORMAL);
                    } else {
                        setKind(HAULING);
                        playSound(SoundEvents.ANVIL_LAND, 0.3f, 1.6f);
                    }
                }
            }
            case HAULING -> {
                if (kindAge % 5 == 1) sound(Blocks.IRON_CHAIN, BlockSound.STEP, 1, 0.8f + kindAge * 0.01f);
                if (kindAge >= HAUL_TICKS) sleep(level, roost, true);
            }
            case SETTLING -> {
                slide(0.2);
                if (kindAge % 6 == 1) sound(Blocks.IRON_CHAIN, BlockSound.STEP, 1, 0.8f);
                if (kindAge >= SETTLE_TICKS) sleep(level, blockPosition(), false);
            }
            default -> awake(level);
        }
    }

    /** The lantern hits the floor. With room it unfolds; with none (broken loose in a corridor) it stays a lantern, standing there. */
    private void land(ServerLevel level) {
        spot = fit(level, getX(), getY(), getZ(), null);
        playSound(SoundEvents.ANVIL_LAND, 0.5f, 0.8f);
        sound(Blocks.LANTERN, BlockSound.FALL, 1, 0.8f);
        dust(level, position(), 12);
        if (spot == null && Lanterns.hang(level, blockPosition(), lantern(false), this)) return;
        setKind(UNFOLDING);
    }

    /** Towards where it stands up or folds down, a share of the way each tick. */
    private void slide(double share) {
        if (spot == null) return;
        setPos(Mth.lerp(share, getX(), spot.x), getY(), Mth.lerp(share, getZ(), spot.z));
    }

    /** It turns into its lantern at pos. Where it can't (something is in the way by now) it is a Chainwarden a while longer. */
    private void sleep(ServerLevel level, BlockPos pos, boolean hanging) {
        if (pos != null && Lanterns.hang(level, pos, lantern(hanging), this)) {
            sound(Blocks.LANTERN, BlockSound.PLACE, 1, 0.8f);
            return;
        }
        roost = null;
        idle = IDLE_TICKS - 100;
        setKind(NORMAL);
    }

    /** Standing: the slam and the pull run their course, and with nothing to kill it counts towards going back. */
    private void awake(ServerLevel level) {
        if (slamTicks == SLAM_HIT) slam(level);
        if (pulled != null) pull(level);
        if (getTarget() != null) {
            idle = 0;
            roost = null;
            return;
        }
        idle++;
        pullWait = Math.max(pullWait, PULL_FIRST);
        if (idle < IDLE_TICKS || roost != null || searchWait-- > 0) return;
        searchWait = 60;
        walking = 0;
        roost = findRoost(level);
        // No ceiling to go back to for a good while: a lantern on the floor, where it stands.
        if (roost == null && idle >= IDLE_TICKS + SETTLE_AFTER && onGround() && Lanterns.canHang(level, blockPosition(), lantern(false))) {
            spot = Vec3.atBottomCenterOf(blockPosition());
            setKind(SETTLING);
        }
    }

    /**
     * In peaceful it turns straight back into a lantern: on the floor where it stands, or failing that where it was
     * going to hang or did. Otherwise it never despawns: it is the lantern.
     */
    @Override
    public void checkDespawn() {
        if (!(level() instanceof ServerLevel level) || level.getDifficulty() != Difficulty.PEACEFUL || !onGround()) return;
        setTarget(null);
        if (Lanterns.hang(level, blockPosition(), lantern(false), this)) return;
        if (roost != null && Lanterns.hang(level, roost, lantern(true), this)) return;
        if (home != null && home.closerThan(blockPosition(), 16)) Lanterns.hang(level, home, lantern(true), this);
    }

    /**
     * Prey in plain sight while it throws its fist up: it goes for it at once and stays down. (Its own search for
     * prey looks only now and then, and could miss the half second it has to change its mind.)
     */
    private boolean spotsPrey(ServerLevel level) {
        LivingEntity nearest = null;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SPOT_RANGE, 3, SPOT_RANGE), Library::isLivePrey)) {
            if ((nearest == null || distanceToSqr(entity) < distanceToSqr(nearest)) && hasLineOfSight(entity)) nearest = entity;
        }
        if (nearest != null) setTarget(nearest);
        return nearest != null;
    }

    // ---- fighting ----

    private void startSlam(ServerLevel level) {
        slamTicks = 0;
        slamWait = SLAM_WAIT;
        level.broadcastEntityEvent(this, SLAM_EVENT);
        sound(Blocks.IRON_CHAIN, BlockSound.HIT, 1, 0.7f);
    }

    /** The fists land: everything foreign to the library under them (and what it is fighting, whatever that is) is hit and thrown upward. */
    private void slam(ServerLevel level) {
        LivingEntity target = getTarget();
        Vec3 forward = target != null && distanceToSqr(target) < 16 ? new Vec3(target.getX() - getX(), 0, target.getZ() - getZ()) : Vec3.ZERO;
        forward = forward.lengthSqr() > 1.0e-4 ? forward.normalize() : Vec3.directionFromRotation(0, yBodyRot);
        Vec3 at = position().add(forward.scale(SLAM_FORWARD));
        AABB box = new AABB(at.x - SLAM_RADIUS, getY() - 0.5, at.z - SLAM_RADIUS, at.x + SLAM_RADIUS, getY() + 3, at.z + SLAM_RADIUS);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive() && (e == target || Library.isLivePrey(e)))) {
            if (!hasLineOfSight(entity) || !Compat.attack(this, level, entity)) continue;
            entity.addDeltaMovement(new Vec3(0, THROW_UP * Math.max(0, 1 - entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0));
            Compat.moved(entity);
        }
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1, 0.7f);
        playSound(SoundEvents.ANVIL_LAND, 0.35f, 0.6f);
        dust(level, at, 16);
    }

    /** Dust off the floor at a point. */
    private void dust(ServerLevel level, Vec3 at, int count) {
        BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
        if (floor.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.1, at.z, count, 0.4, 0.05, 0.4, 0.1);
    }

    /** Where its chains hang from: the middle of its shoulders. */
    private Vec3 shoulders() {
        return new Vec3(getX(), getY() + 1.9, getZ());
    }

    /** Whether nothing solid is on the straight line between two points: the chain never goes through a wall. */
    private boolean clear(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean canPull(LivingEntity target) {
        Vec3 from = shoulders(), to = target.getBoundingBox().getCenter();
        double distance = from.distanceTo(to);
        return distance >= PULL_MIN && distance <= getAttributeValue(Attributes.FOLLOW_RANGE) && clear(from, to);
    }

    private void drag(boolean dragging) {
        caught = dragging;
        entityData.set(DRAGGING, dragging);
    }

    private void startPull(ServerLevel level, LivingEntity target) {
        pulled = target;
        drag(false);
        dragTicks = 0;
        pullTicks = 0;
        level.broadcastEntityEvent(this, PULL_EVENT);
        sound(Blocks.IRON_CHAIN, BlockSound.PLACE, 1, 1.4f);
    }

    /**
     * The chain pull as it runs: the fist catches its prey when it gets there (if the line is still clear) and drags
     * it to its feet, for as long as that takes; a wall between them, or DRAG_LIMIT, lets the prey go.
     */
    private void pull(ServerLevel level) {
        if (pullTicks < 0) {
            pulled = null;
            drag(false);
            pullWait = PULL_WAIT + random.nextInt(PULL_WAIT / 2);
            // It has its prey where it wants it.
            slamWait = 0;
            return;
        }
        LivingEntity prey = pulled;
        if (!prey.isAlive() || prey.level() != level) {
            drag(false);
            return;
        }
        Vec3 from = shoulders(), to = prey.getBoundingBox().getCenter();
        if (pullTicks == PULL_HIT) {
            boolean hit = from.distanceTo(to) <= getAttributeValue(Attributes.FOLLOW_RANGE) + PULL_SLACK && clear(from, to)
                && (prey == getTarget() || Library.isLivePrey(prey));
            if (!hit) return;
            drag(true);
            Compat.hurt(prey, level, damageSources().mobAttack(this), PULL_DAMAGE);
            sound(Blocks.IRON_CHAIN, BlockSound.BREAK, 1, 0.9f);
        } else if (caught && pullTicks > PULL_HIT && pullTicks < PULL_DRAG_END) {
            if (!clear(from, to) || ++dragTicks > DRAG_LIMIT) {
                drag(false);
                return;
            }
            if (dragTicks % 3 == 0) sound(Blocks.IRON_CHAIN, BlockSound.STEP, 1, 1.2f);
            Vec3 away = new Vec3(prey.getX() - getX(), 0, prey.getZ() - getZ());
            away = away.lengthSqr() > 1.0e-4 ? away.normalize() : Vec3.directionFromRotation(0, yBodyRot);
            Vec3 move = position().add(away.scale(PULL_TO)).subtract(prey.position());
            double length = move.length();
            if (length < 0.5) {
                // In: the chain comes back and the fists go up.
                drag(false);
                return;
            }
            // Along the floor: lifted only for prey that is below it, or by the small hop that keeps it from catching on the ground.
            double lift = move.y > 0.5 ? Math.min(0.5, move.y * 0.4) : prey.onGround() ? 0.12 : prey.getDeltaMovement().y;
            move = move.scale(Math.min(PULL_SPEED, length * 0.5) / length);
            prey.setDeltaMovement(move.x, lift, move.z);
            prey.resetFallDistance();
            Compat.moved(prey);
            // A player moves itself: only a velocity sent to its client moves it.
            Compat.pushed(prey);
        }
    }

    /** Turns its body to something, a share of the way each tick. */
    private void face(Entity entity) {
        float yaw = (float) (Mth.atan2(entity.getZ() - getZ(), entity.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 25));
        setYBodyRot(getYRot());
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SLAM_EVENT) slamTicks = 0;
        else if (id == PULL_EVENT) pullTicks = 0;
        else super.handleEntityEvent(id);
    }

    /** On the client: what it is fighting, if that is in sight. */
    private Entity prey() {
        int id = entityData.get(PREY);
        return id == 0 ? null : level().getEntity(id - 1);
    }

    /** On the client: the middle of what its chain pull is thrown at, or a point 4 blocks in front of it when that is not known. */
    public Vec3 pullPoint(float partial) {
        Entity prey = prey();
        if (prey != null) return prey.getPosition(partial).add(0, prey.getBbHeight() / 2, 0);
        return pullAt != null ? pullAt : position().add(Vec3.directionFromRotation(0, yBodyRot).scale(4)).add(0, 1, 0);
    }

    // ---- going back ----

    /**
     * The floor under a block it could hang in again, or NaN: the block is free with a ceiling to hang from, the
     * column under it is clear down to a floor its chain reaches from, and it has room to stand there.
     */
    private double roostFloor(ServerLevel level, BlockPos pos) {
        if (!Lanterns.canHang(level, pos, lantern(true))) return Double.NaN;
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 1; i < CEILING_REACH; i++) {
            at.setY(pos.getY() - i);
            VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
            if (shape.isEmpty()) continue;
            double floor = at.getY() + shape.max(Direction.Axis.Y);
            boolean fits = pos.getY() + 1 - floor >= HEIGHT && free(level, pos.getX() + 0.5, floor, pos.getZ() + 0.5, null);
            return fits ? floor : Double.NaN;
        }
        return Double.NaN;
    }

    /** The block to hang in over a column, looking up from about its own feet, or null. */
    private BlockPos roostOver(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, 0, z);
        for (int dy : new int[] {0, -1, 1}) {
            int y = blockPosition().getY() + dy;
            if (!level.getBlockState(at.setY(y)).getCollisionShape(level, at).isEmpty() || level.getBlockState(at.setY(y - 1)).getCollisionShape(level, at).isEmpty()) continue;
            for (int i = 1; i <= CEILING_REACH; i++) {
                if (level.getBlockState(at.setY(y + i)).getCollisionShape(level, at).isEmpty()) continue;
                BlockPos pos = new BlockPos(x, y + i - 1, z);
                return Double.isNaN(roostFloor(level, pos)) ? null : pos;
            }
        }
        return null;
    }

    /** Where to go back up: the place it hung, if its chain reaches it from the floor; otherwise the nearest ceiling that will do and that it can walk under. */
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
        if (home != null && home.closerThan(feet, 24) && !Double.isNaN(roostFloor(level, home))) found.add(0, home);
        for (int i = 0; i < found.size() && i < 6; i++) {
            BlockPos pos = found.get(i);
            if (pos.getX() == feet.getX() && pos.getZ() == feet.getZ()) return pos;
            Path path = navigation.createPath(BlockPos.containing(pos.getX() + 0.5, roostFloor(level, pos), pos.getZ() + 0.5), 0);
            if (path != null && path.canReach()) return pos;
        }
        return null;
    }

    // ---- what it is ----

    /** Hurt while it throws its fist up, it stays down. */
    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level)) return super.hurt(source, amount);
        boolean hurt = super.hurt(source, amount);
    *///?}
        if (hurt && kind() == THROWING && isAlive()) {
            idle = 0;
            roost = null;
            setKind(NORMAL);
        }
        return hurt;
    }

    /** The slam knocks a shield aside; the chain pull doesn't, or there would be no blocking the slam that follows it. */
    //? if >=1.21.5 {
    @Override
    public float getSecondsToDisableBlocking() {
        return slamTicks == SLAM_HIT ? SHIELD_DISABLE : super.getSecondsToDisableBlocking();
    }
    //?} else {
    /*@Override
    public boolean canDisableShield() {
        return slamTicks == SLAM_HIT || super.canDisableShield();
    }
    *///?}

    /** As a lantern, and half one, nothing hurts it or shoves it (as a warden digging in or out). */
    //? if >=1.21.2 {
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        byte kind = kind();
        return kind != NORMAL && kind != THROWING && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }
    //?} else {
    /*@Override
    public boolean isInvulnerableTo(DamageSource source) {
        byte kind = kind();
        return kind != NORMAL && kind != THROWING && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }
    *///?}

    @Override
    public boolean isPushable() {
        return kind() == NORMAL && super.isPushable();
    }

    /** A lantern falls any distance. */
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
        out.putFloat("Anchor", anchor());
        out.putInt("Idle", idle);
        out.storeNullable("Home", BlockPos.CODEC, home);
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
        setKind(in.getByteOr("Kind", NORMAL));
        kindAge = in.getIntOr("KindAge", 0);
        entityData.set(ANCHOR, in.getFloatOr("Anchor", 4));
        idle = in.getIntOr("Idle", 0);
        home = in.read("Home", BlockPos.CODEC).orElse(null);
        roost = in.read("Roost", BlockPos.CODEC).orElse(null);
    }

    private void sound(Block block, BlockSound which, float volume, float pitch) {
        which.of(block, level()).ifPresent(sound -> playSound(sound, volume, pitch));
    }

    /** A rattle of chain now and then. */
    @Override
    protected SoundEvent getAmbientSound() {
        if (kind() != NORMAL) return null;
        return BlockSound.HIT.of(Blocks.IRON_CHAIN, level()).orElse(null);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    public float getVoicePitch() {
        return 0.55f + random.nextFloat() * 0.15f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1, 0.6f);
    }

    /** Unfolding, going up or folding down: it does nothing else. */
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

    /**
     * It walks at what it is fighting; in reach it slams, and with a clear line to prey further off it throws its fist and
     * drags it in. It stands still for both, and where its way ends short of prey it can't get to (a corridor too narrow
     * for it), facing it: walking on from the end of such a way only turned it round and round on the spot.
     */
    private final class Fight extends Goal {
        private int repath;
        private boolean atEnd;

        Fight() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return kind() == NORMAL && target != null && target.isAlive();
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
            LivingEntity target = getTarget();
            if (target == null || !(level() instanceof ServerLevel level)) return;
            getLookControl().setLookAt(target, 30, 30);
            if (slamTicks >= 0 || pullTicks >= 0) {
                navigation.stop();
                face(target);
                return;
            }
            double dx = target.getX() - getX(), dz = target.getZ() - getZ(), reach = SLAM_REACH + target.getBbWidth() / 2;
            boolean beside = target.getY() < getY() + HEIGHT + 0.4 && target.getY() + target.getBbHeight() > getY() - 0.5;
            if (dx * dx + dz * dz < reach * reach && beside && getSensing().hasLineOfSight(target)) {
                navigation.stop();
                face(target);
                if (slamWait <= 0) startSlam(level);
                return;
            }
            if (pullWait <= 0 && canPull(target)) {
                navigation.stop();
                startPull(level, target);
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                Path path = navigation.createPath(target, 0);
                // As near as it can get, and no way on: it waits there.
                atEnd = path != null && !path.canReach() && path.getEndNode() != null
                    && path.getEndNode().asBlockPos().distToCenterSqr(getX(), path.getEndNode().y, getZ()) < 1.5 * 1.5;
                if (atEnd || path == null) navigation.stop();
                else navigation.moveTo(path, 1.0);
            }
            if (atEnd || navigation.isDone()) face(target);
        }
    }

    /** Nothing to kill for a while: it walks under the ceiling it chose and throws its fist up. */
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
            double floor = roostFloor(level, roost);
            // Can't get there, or it will no longer do: look again later.
            if (Double.isNaN(floor) || ++walking > 400) {
                roost = null;
                return;
            }
            Vec3 at = new Vec3(roost.getX() + 0.5, floor, roost.getZ() + 0.5);
            double dx = at.x - getX(), dz = at.z - getZ(), distance = dx * dx + dz * dz;
            if (distance < 0.4 * 0.4 && Math.abs(getY() - floor) < 0.6 && onGround()) {
                navigation.stop();
                spot = at;
                entityData.set(ANCHOR, (float) (roost.getY() + 1 - getY()));
                setKind(THROWING);
                sound(Blocks.IRON_CHAIN, BlockSound.PLACE, 1, 1.2f);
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
