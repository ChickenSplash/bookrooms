package dev.chickensplash.bookrooms.lantern;

import dev.chickensplash.bookrooms.compat.BlockSound;
import net.minecraft.nbt.CompoundTag;
import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.Library;

import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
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
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import dev.chickensplash.bookrooms.compat.Dimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Marionette: a copper puppet that unfolds under its lantern and never lets go of the ceiling. It sleeps as a
 * {@link LivingLanternBlock} (the copper one, {@link CopperLivingLanternBlock}) and hunts what the Archivist
 * hunts ({@link Library#isPrey}); it is made of the copper its lantern is made of, as weathered as that was
 * ({@link #stage}), and goes back into a lantern of the same.
 *
 * <p><b>Waking</b> it doesn't fall: its chain pays out of the ceiling and it unfolds from the lantern down, limb
 * by limb ({@link #WAKING}, the last UNFOLD_TICKS of the way down, however long the chain), and nothing can
 * hurt it until it is out.
 *
 * <p><b>Its chain</b> runs straight up from its lantern to the ceiling its lantern hung from, at that height
 * ({@link #anchorY}) wherever it goes, and slides along under it. So it can only be where there is ceiling at
 * that height with nothing between the ceiling and itself, no further down than MAX_DROP: its routes are
 * planned only through such places, and anything that moves it out of one is undone the same tick. Prey
 * that stands under a lower ceiling or a higher one, or in a doorway, is out of its reach; after GIVE_UP_AFTER
 * of that it leaves it alone and goes back up. With no ceiling over it at all (the block its chain hangs
 * from broken, or a spawn egg used under the sky) its strings are cut: it falls in a heap, dead.
 *
 * <p><b>It fights</b> with both arms, jerked up by their strings and slammed down ({@link #STRIKE_TICKS}), and
 * now and then it takes hold of its prey instead, reels itself up to the ceiling with it and throws it down
 * (the hoist: {@link #GRABBING}, {@link #LIFTING}, {@link #HOLDING}, {@link #THROWING}), which hurts as a fall
 * of that height and up to THROW_FALL blocks more (less the higher the lift: under a low ceiling the throw
 * is what hurts, under a high one the drop). What it holds is moved by its speed, a tick at a time, so walls
 * and ceilings stop it as they stop anything, and when the Marionette dies or lets go it simply falls.
 *
 * <p><b>Going back</b>, with nothing to kill for IDLE_TICKS: it moves to the middle of its block, folds and reels
 * up ({@link #RETURNING}, the wake backwards) and is the lantern block again, with all it knows kept
 * ({@link Lanterns#hang}). Prey turning up in the first RETURN_ABORT_TICKS brings it back down.
 *
 * <p>The poses are in client/MarionettePose and design/marionette.html, which use the tick counts here.
 */
public final class MarionetteEntity extends Monster implements LanternMob {
    public static final float WIDTH = 0.8f, HEIGHT = 2.6f, EYE_HEIGHT = 1.7f;
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 20)
        .add(Attributes.ATTACK_DAMAGE, 8)
        .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
        .add(Attributes.MOVEMENT_SPEED, 0.3)
        .add(Attributes.FOLLOW_RANGE, 32)
        .build();

    /** What it is doing: living, coming out of its lantern, going back into it, or one of the four parts of the hoist. */
    public static final byte NORMAL = 0, WAKING = 1, RETURNING = 2, GRABBING = 3, LIFTING = 4, HOLDING = 5, THROWING = 6;
    /** How long the puppet takes to unfold (the end of the wake, and the start of going back, played backwards). */
    public static final int UNFOLD_TICKS = 44;
    /** Going back: the ticks it takes to move to the middle of its block first, and the ticks it hangs there as a lantern before it is the block. */
    public static final int SETTLE_TICKS = 10, HANG_HOLD_TICKS = 6;
    /** The strike, and the tick of it the blow lands on. */
    public static final int STRIKE_TICKS = 16, STRIKE_HIT_TICK = 8;
    /** The hoist: taking hold, the least time the lift takes (its arms go up), the shake at the top, the throw and the tick of it its prey is let go on. */
    public static final int GRAB_TICKS = 8, LIFT_MIN_TICKS = 16, HOLD_TICKS = 10, THROW_TICKS = 10, THROW_RELEASE_TICK = 2;
    /** Blocks a tick: how fast the chain pays out and reels in at most, how fast it reels itself up with prey, and how fast it lets itself down a drop. */
    public static final double CHAIN_SPEED = 0.2, HOIST_SPEED = 0.12, FALL_SPEED = 0.3;
    /** The hoist: the most it reels itself up, how far its arms lift its prey besides, how far in front of it the prey is held, and the most fall the throw adds (after a lift of one block; a block less for every block more). */
    public static final double HOIST_MAX_RISE = 10, ARM_LIFT = 0.75, HOLD_DISTANCE = 0.9, THROW_FALL = 8;
    /** The least and the most room between the floor it is on and its ceiling: its own height (lantern and puppet), and the longest its chain gets. */
    public static final int MIN_DROP = 3, MAX_DROP = 24;
    /** Nothing to kill for this long (30 seconds) and it goes back into its lantern. */
    private static final int IDLE_TICKS = 600;
    /** Going back can still be called off this many ticks in; after that nothing hurts it. */
    private static final int RETURN_ABORT_TICKS = 20;
    /** Ticks without a way to its prey before it gives up on it, the ticks it then leaves it alone, and how soon after giving up it goes back. */
    private static final int GIVE_UP_AFTER = 160, FORGET_TICKS = 400, RETURN_AFTER_GIVING_UP = 40;
    /** The least ticks between hoists (up to twice that), and the biggest prey it can lift. */
    private static final int HOIST_WAIT = 200;
    private static final float HOIST_MAX_WIDTH = 1.3f, HOIST_MAX_HEIGHT = 2.4f;
    /** The entity event that starts the strike on the client. */
    private static final byte STRIKE_EVENT = 4;
    private static final int NO_ANCHOR = Integer.MIN_VALUE;

    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(MarionetteEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> UNFOLD = SynchedEntityData.defineId(MarionetteEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(MarionetteEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> ANCHOR_Y = SynchedEntityData.defineId(MarionetteEntity.class, EntityDataSerializers.INT);

    /** Ticks since the state last changed (counted on both sides). */
    public int stateAge;
    /** For the renderer: how far unfolded it is and how roused (each 0 to 1, with last tick's value), and the strike's ticks left. */
    public float unfoldAnim = 1, unfoldAnimO = 1, aggroAnim, aggroAnimO;
    public int strikeTicks;

    /** Whether it has been given its ceiling yet: by its lantern as it woke, or on its first tick when it came from an egg. */
    private boolean anchored;
    /** No ceiling to hang from: it falls apart on its first tick. */
    private boolean unstrung;
    /** Out of the lantern and back: where it is on the way (0 the lantern at the ceiling, reelTotal out), and how much chain is out at the end, in blocks. */
    private int reel, reelTotal = UNFOLD_TICKS;
    private double chain;
    /** Going back: where it started from, and the ticks it has hung as a lantern. */
    private Vec3 settleFrom;
    private int hung;
    /** The last place it was that its chain could reach. */
    private Vec3 lastGood;
    private int idle, returnWait, stuck, forgetTicks, hoistWait = HOIST_WAIT / 2, strikeAt;
    /** Prey it gave up on, left alone while forgetTicks runs. */
    private UUID forgotten;
    /** What it has hold of, and which way it faced as it took hold. */
    private LivingEntity held;
    /** Whether its lantern was waxed: it is again when it goes back. */
    private boolean waxed;
    private float holdYaw;
    private double hoistFrom;
    private final boolean ready;

    public MarionetteEntity(EntityType<? extends MarionetteEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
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
        builder.define(STATE, NORMAL);
        builder.define(UNFOLD, (byte) UNFOLD_TICKS);
        builder.define(STAGE, (byte) 0);
        builder.define(ANCHOR_Y, NO_ANCHOR);
    }

    public byte state() {
        return entityData.get(STATE);
    }

    private void setState(byte state) {
        entityData.set(STATE, state);
        stateAge = 0;
    }

    /** How weathered its copper is: 0 copper, 1 exposed, 2 weathered, 3 oxidized (as {@link CopperLivingLanternBlock#STAGE}). */
    public int stage() {
        return entityData.get(STAGE);
    }

    /** The height of the underside of the ceiling its chain hangs from (the y of that block). */
    public int anchorY() {
        return entityData.get(ANCHOR_Y);
    }

    /** How far unfolded it is, in ticks of UNFOLD_TICKS. */
    public int unfold() {
        return entityData.get(UNFOLD);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            stateAge = 0;
            refreshDimensions();
        }
    }

    /** Coming out and going in it is only as tall as the room it has under the ceiling, so it never sticks up into it. */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        float height = HEIGHT;
        if (ready && anchorY() != NO_ANCHOR && (state() == WAKING || state() == RETURNING)) height = (float) Math.clamp(anchorY() - getY() - 0.01, 0.9, HEIGHT);
        return Dimensions.eyed(EntityDimensions.scalable(WIDTH, height), Math.min(EYE_HEIGHT, height * 0.65f));
    }

    //? if <1.20.5 {
    /*@Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dev.chickensplash.bookrooms.compat.Dimensions.eyeHeight(dimensions, super.getStandingEyeHeight(pose, dimensions));
    }
    *///?}

    // ---------------------------------------------------------------------------------------------
    // The chain: where it can be.
    // ---------------------------------------------------------------------------------------------

    /** Whether its chain reaches a place: ceiling at its anchor's height over that column, and nothing between the ceiling and its head. */
    private boolean chainReaches(BlockGetter level, int x, double y, int z) {
        int anchor = anchorY();
        if (anchor == NO_ANCHOR || anchor - y < MIN_DROP - 0.5) return false;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, anchor, z);
        if (!level.getBlockState(at).isFaceSturdy(level, at, Direction.DOWN, SupportType.CENTER)) return false;
        for (int clear = Mth.floor(y) + MIN_DROP; clear < anchor; clear++) {
            at.setY(clear);
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) return false;
        }
        return true;
    }

    /** The y of the first ceiling over a block (what a lantern could hang from), looking up MAX_DROP blocks through the air; NO_ANCHOR if there is none. */
    private static int ceilingAbove(BlockGetter level, BlockPos from) {
        BlockPos.MutableBlockPos at = from.mutable();
        for (int i = 1; i <= MAX_DROP; i++) {
            at.setY(from.getY() + i);
            BlockState state = level.getBlockState(at);
            if (state.getCollisionShape(level, at).isEmpty()) continue;
            return state.isFaceSturdy(level, at, Direction.DOWN, SupportType.CENTER) ? at.getY() : NO_ANCHOR;
        }
        return NO_ANCHOR;
    }

    /** The height of the floor under a block, looking down as far as its chain goes from a ceiling at anchor; NaN if there is none. */
    private static double floorBelow(BlockGetter level, BlockPos from, int anchor) {
        BlockPos.MutableBlockPos at = from.mutable();
        for (int y = from.getY() - 1; y >= anchor - MAX_DROP - 1; y--) {
            at.setY(y);
            VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
            if (!shape.isEmpty()) return y + shape.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }

    /** With at least its own height between ceiling and floor under the lantern, and a floor its chain can reach. A lantern standing on a floor needs a ceiling over it to go up to. */
    @Override
    public boolean hasRoom(ServerLevel level, BlockPos lantern, BlockState state) {
        boolean hanging = state.getValue(LanternBlock.HANGING);
        int anchor = hanging ? lantern.getY() + 1 : ceilingAbove(level, lantern);
        if (anchor == NO_ANCHOR) return false;
        double floor = hanging ? floorBelow(level, lantern, anchor) : lantern.getY();
        return anchor - floor >= MIN_DROP && anchor - floor <= MAX_DROP;
    }

    /**
     * Out of its lantern: the block the lantern hung from is its ceiling from now on, and it starts folded away
     * inside a lantern that is exactly where the block was. (A lantern that stood on a floor goes up to the
     * ceiling over it first; with no ceiling, or no room under it, the puppet falls apart.)
     */
    @Override
    public void woken(BlockPos lantern, BlockState state, LivingEntity prey) {
        boolean hanging = state.getValue(LanternBlock.HANGING);
        int anchor = hanging ? lantern.getY() + 1 : ceilingAbove(level(), lantern);
        double floor = anchor == NO_ANCHOR ? Double.NaN : hanging ? floorBelow(level(), lantern, anchor) : lantern.getY();
        anchored = true;
        entityData.set(STAGE, (byte) (state.hasProperty(CopperLivingLanternBlock.STAGE) ? state.getValue(CopperLivingLanternBlock.STAGE) : 0));
        waxed = state.hasProperty(CopperLivingLanternBlock.WAXED) && state.getValue(CopperLivingLanternBlock.WAXED);
        // A hanging lantern whose ceiling has just gone (that is what broke it loose) has nothing to hang from: it dies at once, not after reeling down.
        BlockPos ceiling = new BlockPos(lantern.getX(), anchor == NO_ANCHOR ? lantern.getY() + 1 : anchor, lantern.getZ());
        boolean hung = anchor != NO_ANCHOR && level().getBlockState(ceiling).isFaceSturdy(level(), ceiling, Direction.DOWN, SupportType.CENTER);
        if (!hung || Double.isNaN(floor) || anchor - floor < MIN_DROP || anchor - floor > MAX_DROP) {
            unstrung = true;
            return;
        }
        entityData.set(ANCHOR_Y, anchor);
        chain = anchor - MIN_DROP - floor;
        reelTotal = reelTicks(chain);
        reel = 0;
        entityData.set(UNFOLD, (byte) 0);
        setState(WAKING);
        setNoGravity(true);
        Compat.snapTo(this, lantern.getX() + 0.5, anchor - 1, lantern.getZ() + 0.5, getYRot(), 0);
        refreshDimensions();
        idle = stuck = forgetTicks = strikeAt = 0;
        held = null;
        if (prey != null) setTarget(prey);
    }

    /** From an egg or a command: it appears awake under the first ceiling over it. With none in reach, or no room under it, its strings are cut. */
    private boolean anchor(ServerLevel level) {
        anchored = true;
        int anchor = unstrung ? NO_ANCHOR : ceilingAbove(level, blockPosition());
        if (anchor == NO_ANCHOR || anchor - getY() < MIN_DROP - 0.5) {
            collapse(level);
            return false;
        }
        entityData.set(ANCHOR_Y, anchor);
        lastGood = position();
        return true;
    }

    /** Its strings are cut: it dies where it is, dropping what it drops. */
    private void collapse(ServerLevel level) {
        chime(BlockSound.BREAK.chain(), 1.2f, 0.7f);
        setNoGravity(false);
        //? if >=1.21.2
        kill(level);
        //? else
        //kill();
    }

    /** How long the way out of the lantern takes with this much chain to pay out. */
    private static int reelTicks(double chain) {
        return Math.max(UNFOLD_TICKS, Mth.ceil(chain / CHAIN_SPEED));
    }

    /** How far unfolded it is this far along the way out, in ticks: the puppet unfolds over the last UNFOLD_TICKS. */
    private int unfoldAt(int reel) {
        return Math.clamp(reel - (reelTotal - UNFOLD_TICKS), 0, UNFOLD_TICKS);
    }

    /** Puts it where it is this far along the way out: two blocks of puppet unfolding under the lantern, and the chain easing out. */
    private void reelTo(int reel) {
        double way = Math.clamp(reel / (double) reelTotal, 0, 1), unfold = unfoldAt(reel) / (double) UNFOLD_TICKS;
        entityData.set(UNFOLD, (byte) unfoldAt(reel));
        setPos(getX(), anchorY() - 1 - (MIN_DROP - 1) * unfold - chain * way * way * (3 - 2 * way), getZ());
        setDeltaMovement(Vec3.ZERO);
        refreshDimensions();
    }

    private BlockState lantern() {
        return Content.marionetteLantern().defaultBlockState().setValue(LanternBlock.HANGING, true).setValue(CopperLivingLanternBlock.STAGE, stage())
            .setValue(CopperLivingLanternBlock.WAXED, waxed);
    }

    // ---------------------------------------------------------------------------------------------
    // What it does.
    // ---------------------------------------------------------------------------------------------

    //? if <=1.20.1 {
    /*// Its reach, judged as from 1.20.5 (see compat/Melee).
    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return dev.chickensplash.bookrooms.compat.Melee.reaches(dev.chickensplash.bookrooms.compat.Melee.attackBox(this), target);
    }
    *///?}

    /** Its routes go only where its chain reaches. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxNodes) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override
                    //? if >1.20.1 {
                    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
                    //?} else {
                    /*public net.minecraft.world.level.pathfinder.BlockPathTypes getBlockPathType(net.minecraft.world.level.BlockGetter level, int x, int y, int z, Mob mob) {
                        PathfindingContext context = new PathfindingContext(level);
                    *///?}
                        var type = super.getPathTypeOfMob(context, x, y, z, mob);
                        if (type == PathType.BLOCKED) return type;
                        return anchorY() - y >= MIN_DROP && anchorY() - y <= MAX_DROP && chainReaches(context.level(), x, y, z) ? type : PathType.BLOCKED;
                    }
                };
                return new PathFinder(nodeEvaluator, maxNodes);
            }
        };
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Busy());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new Fight());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // The library's own it leaves alone, and fights back when they hurt it; never its own kind.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MarionetteEntity.class));
        targetSelector.addGoal(2, Library.seek(this, this::notForgotten));
    }

    /** Prey it has just given up on is left alone for a while. */
    private boolean notForgotten(LivingEntity entity) {
        return forgetTicks <= 0 || !entity.getUUID().equals(forgotten);
    }

    @Override
    public void tick() {
        super.tick();
        stateAge++;
        byte state = state();
        if (level().isClientSide()) {
            unfoldAnimO = unfoldAnim;
            unfoldAnim = unfold() / (float) UNFOLD_TICKS;
            aggroAnimO = aggroAnim;
            aggroAnim += ((isAggressive() ? 1 : 0) - aggroAnim) * 0.25f;
            // Just seen: no easing into what it is already doing.
            if (tickCount <= 1) {
                unfoldAnimO = unfoldAnim;
                aggroAnimO = aggroAnim = isAggressive() ? 1 : 0;
            }
            if (strikeTicks > 0) strikeTicks--;
            if (state == WAKING || state == RETURNING) refreshDimensions();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (!isAlive()) return;
        if ((!anchored || unstrung) && !anchor(level)) return;
        if (hoistWait > 0) hoistWait--;
        if (forgetTicks > 0) forgetTicks--;
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
        LivingEntity target = getTarget();
        // In peaceful it kills nothing; and what it has given up on it only goes for again if that comes within its arms' reach.
        if (target != null && (peaceful || !notForgotten(target) && !isWithinMeleeAttackRange(target))) {
            setTarget(null);
            target = null;
        }
        if (state == WAKING) {
            if (stateAge == 1) chime(BlockSound.PLACE.chain(), 1.2f, 0.7f);
            else if (stateAge % 6 == 0) chime(BlockSound.STEP.chain(), 0.8f, 0.6f + random.nextFloat() * 0.3f);
            reel = Math.min(reel + 1, reelTotal);
            reelTo(reel);
            if (reel >= reelTotal) {
                setNoGravity(false);
                setState(NORMAL);
                lastGood = position();
                playSound(voiceSpin(), 1, 0.6f);
            }
        } else if (state == RETURNING) {
            returning(level, target);
        } else if (state != NORMAL) {
            hoist(level, state);
        } else {
            leash(level);
            if (!isAlive()) return;
            if (strikeAt > 0 && --strikeAt == 0) land(level, target);
            if (target != null) {
                idle = 0;
                unreachable(target);
            } else {
                idle++;
                stuck = 0;
            }
            // In peaceful it goes straight back, wherever it can; it doesn't vanish as other monsters do.
            if (peaceful) idle = Math.max(idle, IDLE_TICKS);
            if (idle >= IDLE_TICKS && --returnWait <= 0 && !goBack(level)) returnWait = 40;
        }
    }

    /**
     * Where its chain doesn't reach it can't be: it is put back where it last could. Over a drop deeper than
     * its chain is long it hangs at the end of it. And with no ceiling left where it last could be, its strings are cut.
     */
    private void leash(ServerLevel level) {
        // Its chain lets it down a drop no faster than it pays out.
        Vec3 speed = getDeltaMovement();
        if (speed.y < -FALL_SPEED) setDeltaMovement(speed.x, -FALL_SPEED, speed.z);
        double lowest = anchorY() - MAX_DROP;
        if (getY() < lowest) {
            setPos(getX(), lowest, getZ());
            setDeltaMovement(speed.x, 0, speed.z);
        }
        if (chainReaches(level, getBlockX(), getY(), getBlockZ())) {
            lastGood = position();
        } else if (lastGood != null && chainReaches(level, Mth.floor(lastGood.x), lastGood.y, Mth.floor(lastGood.z))) {
            teleportTo(lastGood.x, lastGood.y, lastGood.z);
            setDeltaMovement(Vec3.ZERO);
            navigation.stop();
        } else {
            collapse(level);
        }
    }

    /** Counts how long its prey has had no way to it, out from under its ceiling, and gives up on it. */
    private void unreachable(LivingEntity target) {
        Path path = navigation.getPath();
        boolean way = path != null && path.canReach() && path.getTarget().distSqr(target.blockPosition()) <= 9;
        if (way || isWithinMeleeAttackRange(target) && getSensing().hasLineOfSight(target)) {
            stuck = Math.max(0, stuck - 2);
            return;
        }
        if (++stuck < GIVE_UP_AFTER) return;
        forgotten = target.getUUID();
        forgetTicks = FORGET_TICKS;
        stuck = 0;
        setTarget(null);
        // Nothing it can do about it from here: it goes back up, where whatever it is can't hurt it.
        idle = IDLE_TICKS - RETURN_AFTER_GIVING_UP;
    }

    // ---------------------------------------------------------------------------------------------
    // The strike and the hoist.
    // ---------------------------------------------------------------------------------------------

    /** The blow lands, if what it was aimed at is still within reach. Nothing else is hurt by it. */
    private void land(ServerLevel level, LivingEntity target) {
        if (target == null || !target.isAlive() || !isWithinMeleeAttackRange(target)) return;
        if (Compat.attack(this, level, target)) playSound(voiceHurtBright(), 1, 0.5f);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STRIKE_EVENT) strikeTicks = STRIKE_TICKS;
        else super.handleEntityEvent(id);
    }

    /** Whether it could lift this: small enough to hold, on its feet, and with room over its head to go up into. */
    private boolean canHoist(LivingEntity target) {
        return target.getBbWidth() <= HOIST_MAX_WIDTH && target.getBbHeight() <= HOIST_MAX_HEIGHT && !target.isPassenger() && !target.isVehicle()
            && anchorY() - target.getY() - target.getBbHeight() - 0.2 >= 0.5;
    }

    /** The hoist, a tick of it: what it holds is carried to in front of its hands, wherever those have got to. */
    private void hoist(ServerLevel level, byte state) {
        setDeltaMovement(Vec3.ZERO);
        if (held != null && (!Library.isLivePrey(held) && held != getLastHurtByMob() || held.level() != level || held.distanceToSqr(this) > 5 * 5)) held = null;
        if (held == null && state != THROWING) {
            // Nothing in its hands any more: its arms come down.
            setState(THROWING);
            stateAge = THROW_RELEASE_TICK;
            return;
        }
        setYRot(holdYaw);
        setYBodyRot(holdYaw);
        setYHeadRot(holdYaw);
        if (state == GRABBING) {
            carry(0);
            if (stateAge >= GRAB_TICKS) {
                hoistFrom = getY();
                setNoGravity(true);
                setState(LIFTING);
                chime(BlockSound.HIT.chain(), 1.2f, 0.5f);
            }
        } else if (state == LIFTING) {
            double top = Math.min(anchorY() - MIN_DROP, hoistFrom + HOIST_MAX_RISE);
            if (getY() < top) setPos(getX(), Math.min(top, getY() + HOIST_SPEED), getZ());
            if (stateAge % 5 == 0) chime(BlockSound.STEP.chain(), 0.9f, 1.2f);
            carry(ARM_LIFT * smooth(stateAge / (double) LIFT_MIN_TICKS));
            if (getY() >= top - 1.0e-4 && stateAge >= LIFT_MIN_TICKS) setState(HOLDING);
        } else if (state == HOLDING) {
            carry(ARM_LIFT);
            if (stateAge >= HOLD_TICKS) setState(THROWING);
        } else {
            if (stateAge < THROW_RELEASE_TICK) {
                carry(ARM_LIFT);
            } else if (held != null) {
                // Thrown: straight down, to land as from that much higher.
                Vec3 ahead = Vec3.directionFromRotation(0, holdYaw);
                held.setDeltaMovement(ahead.x * 0.15, -1, ahead.z * 0.15);
                Compat.moved(held);
                // A player moves itself: only a velocity sent to its client moves it.
                Compat.pushed(held);
                // The higher it took them the less is added: a long drop is bad enough as it is.
                //? if >=1.21.5
                held.fallDistance += Math.clamp(THROW_FALL + 1 - (getY() - hoistFrom), 0, THROW_FALL);
                //? else
                //held.fallDistance += (float) Math.clamp(THROW_FALL + 1 - (getY() - hoistFrom), 0, THROW_FALL);
                held = null;
                playSound(voiceSpin(), 1, 1.4f);
            }
            if (stateAge >= THROW_TICKS) {
                setNoGravity(false);
                setState(NORMAL);
            }
        }
    }

    /** What it holds goes to in front of it, this far above its feet (and no higher than leaves its head clear of the ceiling), at a speed that gets it there this tick if it is near. */
    private void carry(double lift) {
        Vec3 ahead = Vec3.directionFromRotation(0, holdYaw);
        double y = Math.min(getY() + lift, anchorY() - held.getBbHeight() - 0.2);
        Vec3 to = new Vec3(getX() + ahead.x * HOLD_DISTANCE, Math.max(y, Math.min(held.getY(), getY())), getZ() + ahead.z * HOLD_DISTANCE).subtract(held.position());
        if (to.lengthSqr() > 0.6 * 0.6) to = to.normalize().scale(0.6);
        held.setDeltaMovement(to);
        Compat.moved(held);
        // A player moves itself: only a velocity sent to its client moves it.
        Compat.pushed(held);
        held.resetFallDistance();
    }

    private static double smooth(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    // ---------------------------------------------------------------------------------------------
    // Going back.
    // ---------------------------------------------------------------------------------------------

    /** Starts back up into a lantern over where it is, if one can hang there. */
    private boolean goBack(ServerLevel level) {
        BlockPos pos = new BlockPos(getBlockX(), anchorY() - 1, getBlockZ());
        if (!onGround() && getY() > anchorY() - MAX_DROP + 0.01 || !chainReaches(level, pos.getX(), getY(), pos.getZ()) || !Lanterns.canHang(level, pos, lantern())) return false;
        navigation.stop();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        chain = Math.max(0, anchorY() - MIN_DROP - getY());
        reelTotal = reelTicks(chain);
        reel = reelTotal;
        settleFrom = position();
        hung = 0;
        strikeAt = 0;
        setState(RETURNING);
        return true;
    }

    private void returning(ServerLevel level, LivingEntity target) {
        if (stateAge <= RETURN_ABORT_TICKS && target != null) {
            // Something to kill after all: back down, from as far as it had got.
            setState(WAKING);
            return;
        }
        if (stateAge <= SETTLE_TICKS) {
            // To the middle of its block, where the lantern will hang.
            double t = smooth(stateAge / (double) SETTLE_TICKS);
            if (settleFrom == null) settleFrom = position();
            setPos(Mth.lerp(t, settleFrom.x, getBlockX() + 0.5), getY(), Mth.lerp(t, settleFrom.z, getBlockZ() + 0.5));
            setDeltaMovement(Vec3.ZERO);
            if (stateAge == SETTLE_TICKS) chime(BlockSound.HIT.chain(), 1.2f, 0.6f);
            return;
        }
        if (reel > 0) {
            reelTo(--reel);
            if (stateAge % 6 == 0) chime(BlockSound.STEP.chain(), 0.8f, 0.9f + random.nextFloat() * 0.3f);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        // A lantern again to look at: a few ticks for that to be seen everywhere, and then it is the block.
        if (++hung < HANG_HOLD_TICKS) return;
        BlockPos pos = new BlockPos(getBlockX(), anchorY() - 1, getBlockZ());
        if (Lanterns.hang(level, pos, lantern(), this)) {
            //? if >1.20.1 {
            level.playSound(null, pos, BlockSound.PLACE.lantern().orElse(SoundEvents.COPPER_BULB_TURN_OFF), getSoundSource(), 1, 0.9f);
            //?} else
            //level.playSound(null, pos, BlockSound.PLACE.lantern().orElse(SoundEvents.COPPER_PLACE), getSoundSource(), 1, 0.9f);
        } else {
            // Something is in the way now: out again.
            setState(WAKING);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // The rest of what it is.
    // ---------------------------------------------------------------------------------------------

    /** It hangs by a chain: it is let down, it doesn't fall. */
    @Override
    //? if >=1.21.5
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
    //? else
    //public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Unfolding, and folding once it is too late to call that off, nothing hurts it; nor does the ceiling it hangs through. */
    //? if >=1.21.2 {
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.isInvulnerableTo(level, source);
        byte state = state();
        return state == WAKING || state == RETURNING && stateAge > RETURN_ABORT_TICKS || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(level, source);
    }
    //?} else {
    /*@Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.isInvulnerableTo(source);
        byte state = state();
        return state == WAKING || state == RETURNING && stateAge > RETURN_ABORT_TICKS || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }
    *///?}

    @Override
    public boolean isPushable() {
        return state() == NORMAL && super.isPushable();
    }

    @Override
    public void die(DamageSource source) {
        setNoGravity(false);
        held = null;
        super.die(source);
        if (level() instanceof ServerLevel level) {
            chime(BlockSound.BREAK.chain(), 1.2f, 0.7f);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, lantern()), getX(), getY() + 1.2, getZ(), 24, 0.25, 0.6, 0.25, 0.05);
        }
    }

    /** It is its lantern: it never despawns, and in peaceful it goes back up (see tick) where other monsters vanish. */
    @Override
    public void checkDespawn() {}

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
        out.putByte("Stage", (byte) stage());
        out.putBoolean("Waxed", waxed);
        if (!anchored || unstrung) return;
        out.putInt("AnchorY", anchorY());
        out.putByte("State", state());
        out.putInt("Reel", reel);
        out.putDouble("Chain", chain);
    }

    /** It loads as it was, on its way out or back in; partway through a hoist it loads having let go. */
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
        entityData.set(STAGE, (byte) Math.clamp(in.getByteOr("Stage", (byte) 0), 0, 3));
        waxed = in.getBooleanOr("Waxed", false);
        int anchor = in.getIntOr("AnchorY", NO_ANCHOR);
        anchored = anchor != NO_ANCHOR;
        if (!anchored) return;
        entityData.set(ANCHOR_Y, anchor);
        byte state = in.getByteOr("State", NORMAL);
        boolean reeling = state == WAKING || state == RETURNING;
        chain = Math.max(0, in.getDoubleOr("Chain", 0));
        reelTotal = reelTicks(chain);
        reel = reeling ? Math.clamp(in.getIntOr("Reel", 0), 0, reelTotal) : reelTotal;
        entityData.set(UNFOLD, (byte) unfoldAt(reel));
        setState(reeling ? state : NORMAL);
        // Folding had got past being called off, whatever stateAge says now.
        if (state == RETURNING) stateAge = RETURN_ABORT_TICKS + SETTLE_TICKS;
        setNoGravity(reeling);
        held = null;
    }

    private void chime(Optional<SoundEvent> sound, float volume, float pitch) {
        sound.ifPresent(s -> playSound(s, volume, pitch));
    }

    // The copper golem's voice (from 1.21.9); before it, copper blocks' sounds stand in, the same whatever its copper
    // (and in 1.20.1, which has no copper bulbs, a copper block's placing for the bulb's click).

    private SoundEvent voiceSpin() {
        //? if >=1.21.9
        return voice(SoundEvents.COPPER_GOLEM_SPIN, SoundEvents.COPPER_GOLEM_WEATHERED_SPIN, SoundEvents.COPPER_GOLEM_OXIDIZED_SPIN);
        //? else if >1.20.1
        //return SoundEvents.COPPER_BULB_TURN_ON;
        //? else
        //return SoundEvents.COPPER_PLACE;
    }

    private SoundEvent voiceHurt() {
        //? if >=1.21.9
        return voice(SoundEvents.COPPER_GOLEM_HURT, SoundEvents.COPPER_GOLEM_WEATHERED_HURT, SoundEvents.COPPER_GOLEM_OXIDIZED_HURT);
        //? else
        //return SoundEvents.COPPER_HIT;
    }

    /** Its hurt sound as clean copper, whatever its copper (the sound of its strike). */
    private SoundEvent voiceHurtBright() {
        //? if >=1.21.9
        return SoundEvents.COPPER_GOLEM_HURT;
        //? else
        //return SoundEvents.COPPER_HIT;
    }

    private SoundEvent voiceDeath() {
        //? if >=1.21.9
        return voice(SoundEvents.COPPER_GOLEM_DEATH, SoundEvents.COPPER_GOLEM_WEATHERED_DEATH, SoundEvents.COPPER_GOLEM_OXIDIZED_DEATH);
        //? else
        //return SoundEvents.COPPER_BREAK;
    }

    /** The copper golem's voice for its copper: bright, weathered or oxidized. */
    private SoundEvent voice(SoundEvent bright, SoundEvent weathered, SoundEvent oxidized) {
        return stage() >= 3 ? oxidized : stage() == 2 ? weathered : bright;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return state() == NORMAL ? BlockSound.STEP.chain().orElse(null) : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }

    @Override
    public float getVoicePitch() {
        return 0.6f + random.nextFloat() * 0.2f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voiceHurt();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return voiceDeath();
    }

    /** Its feet don't touch the floor. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    /** Coming out, going in or with something in its hands: it does nothing else. */
    private final class Busy extends Goal {
        Busy() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return state() != NORMAL;
        }

        @Override
        public void start() {
            navigation.stop();
        }
    }

    /** It goes for its prey as far as its chain lets it, and within reach strikes it, or now and then hoists it. */
    private final class Fight extends MeleeAttackGoal {
        Fight() {
            super(MarionetteEntity.this, 1.0, true);
        }

        @Override
        public boolean canUse() {
            return state() == NORMAL && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return state() == NORMAL && super.canContinueToUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (strikeAt > 0 || !canPerformAttack(target) || !(level() instanceof ServerLevel level)) return;
            resetAttackCooldown();
            if (hoistWait <= 0 && canHoist(target)) {
                hoistWait = HOIST_WAIT + random.nextInt(HOIST_WAIT);
                held = target;
                lookAt(target, 180, 0);
                holdYaw = getYRot();
                navigation.stop();
                setState(GRABBING);
                playSound(voiceSpin(), 1, 0.8f);
            } else {
                strikeAt = STRIKE_HIT_TICK;
                level.broadcastEntityEvent(MarionetteEntity.this, STRIKE_EVENT);
                chime(BlockSound.HIT.chain(), 1, 1.3f);
            }
        }
    }
}
