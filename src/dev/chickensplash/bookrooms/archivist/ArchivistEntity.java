package dev.chickensplash.bookrooms.archivist;

import net.minecraft.nbt.CompoundTag;
import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Library;
import dev.chickensplash.bookrooms.book.Nests;
import dev.chickensplash.bookrooms.Bookrooms;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.Identifier;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import dev.chickensplash.bookrooms.compat.Dimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Archivist: a tall, hunched figure in a robe of pages with a closed book for a face. One comes out
 * of a bookshelf now and then when a generated shelf is broken in the Bookrooms ({@link Archivists#CHANCE}).
 * It kills everything it sees that is foreign to the library ({@link Library#isPrey}); the library's own only when they hurt it. About 3 blocks tall, it
 * drops onto all fours wherever there is less headroom, so a 2-high gap doesn't stop it (its hitbox
 * keeps its width and only gets lower). With nothing to kill for IDLE_TICKS it walks back into a
 * bookshelf; with none in reach it wanders until it finds one. Until then it looks after the library:
 * it walks to any fire it finds and puts it out by hand.
 *
 * <p>It goes for the nearest prey it sees, players and mobs alike, and once it has seen it knows where
 * it is, seen or not, until it is out of its follow range. While it has prey it calls the books on it now and then (see
 * {@link Nests#call}). Prey it can't get to (no way there, and out of its arms' reach) gets the
 * Archivist itself, which goes into the nearest shelf and comes out of the one nearest its prey a few
 * seconds later, after RELOCATE_AFTER; and after GIVE_UP_AFTER it is left alone for FORGET_TICKS.
 */
public final class ArchivistEntity extends Monster {
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 60)
        .add(Attributes.ATTACK_DAMAGE, 8)
        .add(Attributes.ATTACK_KNOCKBACK, 1)
        .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
        .add(Attributes.MOVEMENT_SPEED, 0.3)
        .add(Attributes.FOLLOW_RANGE, 32)
        .build();

    /** Added to its speed while it has prey, as an enderman's boost when it is angry (0.15 there). */
    public static final double ANGRY_SPEED = 0.05;
    //? if >=1.21 {
    private static final Identifier ANGRY_SPEED_ID = Bookrooms.id("archivist_angry");
    //?} else {
    /*// (Before 1.21 a modifier is known by a UUID.)
    private static final AttributeModifier ANGRY_SPEED_MODIFIER = new AttributeModifier(
        java.util.UUID.fromString("3f1d5a55-5689-53c4-940e-7da86cfd721a"), "bookrooms:archivist_angry", ANGRY_SPEED, AttributeModifier.Operation.ADDITION);
    *///?}

    public static final float HEIGHT = 2.9f, CRAWL_HEIGHT = 1.9f, WIDTH = 0.6f;
    private static final EntityDimensions STANDING = Dimensions.eyed(EntityDimensions.scalable(WIDTH, HEIGHT), 2.55f);
    private static final EntityDimensions CRAWL = Dimensions.eyed(EntityDimensions.scalable(WIDTH, CRAWL_HEIGHT), 1.3f);

    /** What it is doing besides living: coming out of a shelf, or going back into one. */
    public static final byte NORMAL = 0, EMERGING = 1, LEAVING = 2, HIDDEN = 3;
    public static final int EMERGE_TICKS = 70, LEAVE_TICKS = 40;
    /** How long it stays inside the shelves between going in and coming out nearer its prey. */
    private static final int HIDDEN_TICKS = 60;
    /** The entity events that start the strike and the call to the books on the client. */
    private static final byte STRIKE_EVENT = 4, SUMMON_EVENT = 61;
    public static final int STRIKE_TICKS = 12, SUMMON_TICKS = 40;
    /** Ticks without a way to its prey before it goes through the shelves, and before it gives up. */
    private static final int RELOCATE_AFTER = 100, GIVE_UP_AFTER = 400;
    /**
     * It calls the books this many ticks into a fight, then every SUMMON_WAIT to twice that (20 to 40 seconds);
     * and the ticks before it can go through the shelves again, and go for prey it gave up on again.
     */
    private static final int SUMMON_FIRST = 100, SUMMON_WAIT = 400, RELOCATE_WAIT = 600, FORGET_TICKS = 400;
    /** How many shelves near its prey a call fills with books (2 or 3 each). */
    private static final int SUMMON_SHELVES = 2;
    /** How far it looks for a shelf to come out of near its prey, and for fire to put out. */
    private static final int ARRIVE_RANGE = 12, FIRE_RANGE = 16;
    /** How far its arms reach above its head. */
    private static final double REACH_UP = 1.5;
    /** Nothing to kill for this long (30 seconds) and it goes back into a shelf. */
    private static final int IDLE_TICKS = 600;
    private static final int SHELF_RANGE = 16;

    private static final EntityDataAccessor<Boolean> CRAWLING = SynchedEntityData.defineId(ArchivistEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(ArchivistEntity.class, EntityDataSerializers.BYTE);

    /** Ticks since the state last changed (counted on both sides). */
    public int stateAge;
    /** For the renderer: how far down on all fours it is, how far open the cover is (each 0 to 1, with last tick's value), and the strike's ticks left. */
    public float crawlAnim, crawlAnimO, openAnim, openAnimO;
    public int strikeTicks, summonTicks;
    /**
     * For the renderer: how far its legs trail behind it on all fours, 0 (tucked under, as it comes out of a
     * shelf, so they stay inside the shelf) to 1 (the full crawl, once it has moved off), with last tick's value.
     */
    public float trailAnim = 1, trailAnimO = 1;

    private int idle, standWait, searchWait;
    private Archivists.Spot shelf;
    /** Ticks its prey has been out of reach with no way to it, and the waits before each answer to that can be used again. */
    private int stuck, summonWait, relocateWait, forgetTicks;
    /** Prey it gave up on, left alone while forgetTicks runs. */
    private java.util.UUID forgotten;
    /** On its way into a shelf to come out of another nearer its prey (not to leave). */
    private boolean relocating;
    /** The shelf it is in or passing through is under 3 blocks high: it stays on all fours. */
    private boolean lowShelf;
    private final boolean ready;

    public ArchivistEntity(EntityType<? extends ArchivistEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
        ready = true;
        // It never plans a route through fire: it stops beside one and puts it out.
        //? if >1.21.1
        setPathfindingMalus(PathType.FIRE, -1);
        //? else
        //setPathfindingMalus(PathType.DAMAGE_FIRE, -1);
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
        builder.define(CRAWLING, false);
        builder.define(STATE, NORMAL);
    }

    public boolean isCrawling() {
        return entityData.get(CRAWLING);
    }

    public byte state() {
        return entityData.get(STATE);
    }

    void setState(byte state) {
        entityData.set(STATE, state);
        stateAge = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (CRAWLING.equals(key)) refreshDimensions();
        if (STATE.equals(key)) stateAge = 0;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return ready && isCrawling() ? CRAWL : STANDING;
    }

    //? if <1.20.5 {
    /*@Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dev.chickensplash.bookrooms.compat.Dimensions.eyeHeight(dimensions, super.getStandingEyeHeight(pose, dimensions));
    }
    *///?}

    /** Routes are planned for a body 2 blocks high: it crawls wherever it can't stand. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxNodes) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override
                    public void prepare(PathNavigationRegion region, Mob mob) {
                        super.prepare(region, mob);
                        entityHeight = 2;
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
        goalSelector.addGoal(2, new GoIn(true));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(4, new FightFire());
        goalSelector.addGoal(5, new GoIn(false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // What it leaves alone (flying books, endermen, creepers, bats) it still fights back when they hurt it, as a claimed book might.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, ArchivistEntity.class));
        // The nearest prey it sees, player or not; once seen, followed seen or not until it is out of range.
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
        if (level().isClientSide()) {
            crawlAnimO = crawlAnim;
            openAnimO = openAnim;
            crawlAnim += ((isCrawling() ? 1 : 0) - crawlAnim) * 0.25f;
            openAnim += ((isAggressive() ? 1 : 0) - openAnim) * 0.3f;
            if (strikeTicks > 0) strikeTicks--;
            if (summonTicks > 0) summonTicks--;
            trailAnimO = trailAnim;
            // Its legs stay tucked while it is in a shelf, and stretch out behind it once it moves off.
            if (state() != NORMAL) trailAnim += (0 - trailAnim) * 0.4f;
            else if (walkAnimation.speed() > 0.15f) trailAnim = Math.min(1, trailAnim + 0.08f);
            if (state() == EMERGING && stateAge <= 2) {
                // Just come out: no easing into the pose it comes out in.
                crawlAnim = crawlAnimO = isCrawling() ? 1 : 0;
                trailAnim = trailAnimO = 0;
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        headroom(level);
        if (summonWait > 0) summonWait--;
        if (relocateWait > 0) relocateWait--;
        if (forgetTicks > 0) forgetTicks--;
        byte state = state();
        LivingEntity target = getTarget();
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        //? if >=1.21 {
        if (speed != null && (target != null) != speed.hasModifier(ANGRY_SPEED_ID)) {
            if (target == null) speed.removeModifier(ANGRY_SPEED_ID);
            else speed.addTransientModifier(new AttributeModifier(ANGRY_SPEED_ID, ANGRY_SPEED, AttributeModifier.Operation.ADD_VALUE));
        }
        //?} else {
        /*if (speed != null && (target != null) != speed.hasModifier(ANGRY_SPEED_MODIFIER)) {
            if (target == null) speed.removeModifier(ANGRY_SPEED_MODIFIER.getId());
            else speed.addTransientModifier(ANGRY_SPEED_MODIFIER);
        }
        *///?}
        if (state == EMERGING) {
            if (stateAge % 5 == 0) pages(level, 6);
            if (stateAge >= EMERGE_TICKS) setState(NORMAL);
        } else if (state == LEAVING) {
            if (stateAge % 5 == 0) pages(level, 6);
            if (stateAge < LEAVE_TICKS) return;
            if (!relocating) {
                discard();
                return;
            }
            setInvisible(true);
            setState(HIDDEN);
        } else if (state == HIDDEN) {
            if (stateAge >= HIDDEN_TICKS) reappear(level);
        } else if (target != null) {
            idle = 0;
            if (!relocating) {
                shelf = null;
                if (summonWait <= 0) summon(level, target);
                unreachable(level, target);
            }
        } else {
            idle++;
            // Not the moment it next finds something to kill: a few seconds into the fight.
            summonWait = Math.max(summonWait, SUMMON_FIRST);
            stuck = 0;
            relocating = false;
        }
    }

    /** Calls the books on its prey (see {@link Nests#call}), which it does now and then for as long as it has any. */
    private void summon(ServerLevel level, LivingEntity target) {
        summonWait = SUMMON_WAIT + random.nextInt(SUMMON_WAIT);
        level.broadcastEntityEvent(this, SUMMON_EVENT);
        playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.5f, 0.6f);
        pages(level, 30);
        Nests.call(level, target, SUMMON_SHELVES);
    }

    /**
     * Counts how long its prey has been out of reach with no way to it, and answers in turn: going
     * through the shelves, giving up.
     */
    private void unreachable(ServerLevel level, LivingEntity target) {
        Path path = navigation.getPath();
        // In reach means in sight too: against the other side of a wall its arms are long enough, and no use.
        // A way there is a route that ends at its prey (not one to wherever it is wandering meanwhile).
        boolean way = path != null && path.canReach() && path.getTarget().distSqr(target.blockPosition()) <= 9;
        if (way || isWithinMeleeAttackRange(target) && getSensing().hasLineOfSight(target)) {
            stuck = Math.max(0, stuck - 2);
            return;
        }
        stuck++;
        if (stuck == RELOCATE_AFTER && relocateWait <= 0) {
            // Only if there is a shelf to come out of that is nearer its prey than it is now, and one here to go into.
            Archivists.Spot there = Archivists.findSpot(level, target.blockPosition(), ARRIVE_RANGE, 2);
            if (there == null || there.front().distSqr(target.blockPosition()) + 9 >= blockPosition().distSqr(target.blockPosition())) return;
            shelf = Archivists.findSpot(level, blockPosition(), SHELF_RANGE, isCrawling() ? 2 : 3);
            if (shelf == null) return;
            relocating = true;
            relocateWait = RELOCATE_WAIT;
        } else if (stuck >= GIVE_UP_AFTER) {
            forgotten = target.getUUID();
            forgetTicks = FORGET_TICKS;
            stuck = 0;
            setTarget(null);
        }
    }

    /** Out of the shelf nearest its prey (or, with nothing to go for any more, the one it went into). */
    private void reappear(ServerLevel level) {
        LivingEntity target = getTarget();
        Archivists.Spot spot = target != null && target.isAlive() && target.level() == level
            ? Archivists.findSpot(level, target.blockPosition(), ARRIVE_RANGE, 2) : null;
        if (spot == null) spot = shelf;
        if (spot == null) spot = Archivists.findSpot(level, blockPosition(), SHELF_RANGE, 2);
        relocating = false;
        shelf = null;
        stuck = 0;
        setInvisible(false);
        if (spot == null) {
            setState(NORMAL);
            return;
        }
        place(spot);
        setState(EMERGING);
        level.playSound(null, spot.front(), SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.HOSTILE, 1.5f, 0.5f);
        pages(level, 30);
    }

    /** Down on all fours where it can't stand, or where the way ahead is too low to walk into; up again once there has been room for a moment. */
    private void headroom(ServerLevel level) {
        Vec3 at = position();
        AABB standing = STANDING.makeBoundingBox(at).deflate(0.05, 0, 0.05).setMinY(at.y + 0.1);
        // In a shelf under 3 blocks high it is on all fours whatever the room in front of it.
        boolean low = state() != NORMAL && lowShelf || !level.noCollision(this, standing);
        if (!low) {
            Vec3 move = getDeltaMovement().multiply(1, 0, 1);
            Vec3 ahead = (move.lengthSqr() > 1.0e-4 ? move.normalize() : Vec3.directionFromRotation(0, getYRot())).scale(0.8);
            AABB there = standing.move(ahead);
            // A gap it could crawl into: the bottom 2 blocks ahead are clear and the part above them isn't.
            low = level.noCollision(this, there.setMaxY(at.y + CRAWL_HEIGHT)) && !level.noCollision(this, there.setMinY(at.y + CRAWL_HEIGHT + 0.05));
        }
        if (low) {
            standWait = 10;
            if (!isCrawling()) entityData.set(CRAWLING, true);
        } else if (isCrawling() && --standWait <= 0) {
            entityData.set(CRAWLING, false);
        }
    }

    private void pages(ServerLevel level, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BOOKSHELF.defaultBlockState()),
            getX(), getY() + getBbHeight() * 0.5, getZ(), count, 0.3, getBbHeight() * 0.3, 0.3, 0.05);
    }

    /**
     * Whether, standing at a spot (before it is in the world), it has a walk of at most so many steps to a
     * position: used to choose where to come out (see {@link Archivists#spawnSpot}).
     */
    boolean canWalk(Archivists.Spot from, BlockPos to, int steps) {
        setPos(Vec3.atBottomCenterOf(from.front()));
        setOnGround(true);
        Path path = navigation.createPath(to, 1);
        return path != null && path.canReach() && path.getNodeCount() <= steps;
    }

    /** Comes out of the shelf behind this spot, facing away from it. */
    void emerge(ServerLevel level, Archivists.Spot spot) {
        place(spot);
        setState(EMERGING);
        setPersistenceRequired();
        level.addFreshEntity(this);
        level.playSound(null, spot.front(), SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.HOSTILE, 1.5f, 0.5f);
        pages(level, 30);
    }

    private void place(Archivists.Spot spot) {
        float yaw = spot.out().toYRot();
        Compat.snapTo(this, spot.front().getX() + 0.5, spot.front().getY(), spot.front().getZ() + 0.5, yaw, 0);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        lowShelf = !spot.tall();
        if (lowShelf && !isCrawling()) entityData.set(CRAWLING, true);
    }

    //? if >=1.21.2 {
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, STRIKE_EVENT);
        return super.doHurtTarget(level, target);
    }
    //?} else {
    /*@Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, STRIKE_EVENT);
        return super.doHurtTarget(target);
    }
    *///?}

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STRIKE_EVENT) strikeTicks = STRIKE_TICKS;
        else if (id == SUMMON_EVENT) summonTicks = SUMMON_TICKS;
        else super.handleEntityEvent(id);
    }

    /**
     * Its arms are long, and on all fours its hands are well ahead of its body: it reaches as far as they
     * do, and over its head (a spider on the top row of a wall is within reach).
     */
    //? if >1.21.1 {
    @Override
    protected AABB getAttackBoundingBox(double reach) {
        return super.getAttackBoundingBox(reach).inflate(0.6, 0, 0.6).expandTowards(0, REACH_UP, 0);
    }
    //?} else if >1.20.1 {
    /*@Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(0.6, 0, 0.6).expandTowards(0, REACH_UP, 0);
    }
    *///?} else {
    /*@Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        var box = dev.chickensplash.bookrooms.compat.Melee.attackBox(this).inflate(0.6, 0, 0.6).expandTowards(0, REACH_UP, 0);
        return dev.chickensplash.bookrooms.compat.Melee.reaches(box, target);
    }
    *///?}

    /** Inside the shelves there is nothing to hit. */
    @Override
    public boolean isPickable() {
        return state() != HIDDEN && super.isPickable();
    }

    /** What it was in the middle of isn't saved: it loads as an Archivist standing there. */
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
        setInvisible(false);
    }

    /** Half in the shelf, it can't be hurt or shoved (as a warden digging in or out). */
    //? if >=1.21.2 {
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return state() != NORMAL && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }
    //?} else {
    /*@Override
    public boolean isInvulnerableTo(DamageSource source) {
        return state() != NORMAL && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }
    *///?}

    @Override
    public boolean isPushable() {
        return state() == NORMAL && super.isPushable();
    }

    /** It stays until it goes back into a shelf, and doesn't take up room that other monsters would spawn into. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Compat.sound(SoundEvents.BOOK_PAGE_TURN);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f + random.nextFloat() * 0.1f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CHISELED_BOOKSHELF_PICKUP;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CHISELED_BOOKSHELF_PICKUP;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.BOOK_PUT, 0.5f, 0.6f);
    }

    /** Coming out or going in: it does nothing else. */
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

    /**
     * Walks to a bookshelf and back into it: to leave, with nothing to kill for a while, or (above the
     * fight) to come out of another shelf nearer prey it can't get to.
     */
    private final class GoIn extends Goal {
        private final boolean toRelocate;
        private int walking;

        GoIn(boolean toRelocate) {
            this.toRelocate = toRelocate;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (state() != NORMAL || relocating != toRelocate || !(level() instanceof ServerLevel level)) return false;
            if (toRelocate) return shelf != null;
            if (idle < IDLE_TICKS) return false;
            if (shelf == null && searchWait-- <= 0) {
                searchWait = 100;
                shelf = Archivists.findSpot(level, blockPosition(), SHELF_RANGE, isCrawling() ? 2 : 3);
                walking = 0;
            }
            return shelf != null;
        }

        @Override
        public void start() {
            walking = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (shelf == null) return;
            Vec3 at = Vec3.atBottomCenterOf(shelf.front());
            if (distanceToSqr(at) < 0.7 * 0.7) {
                navigation.stop();
                place(shelf);
                setState(LEAVING);
                playSound(SoundEvents.CHISELED_BOOKSHELF_INSERT, 1.5f, 0.5f);
                return;
            }
            // Can't get there: forget it (and look again later, wandering meanwhile, if it was leaving).
            if (++walking > (toRelocate ? 200 : 400)) {
                shelf = null;
                relocating = false;
                return;
            }
            double speed = toRelocate ? 1.0 : 0.8;
            if (distanceToSqr(at) < 1.5 * 1.5) {
                // The last step is taken straight: a route counts as finished a little short of the middle of the block.
                navigation.stop();
                getMoveControl().setWantedPosition(at.x, at.y, at.z, speed);
            } else if (walking % 20 == 1 || navigation.isDone()) {
                navigation.moveTo(at.x, at.y, at.z, speed);
            }
        }
    }

    /**
     * Nothing to kill: it looks after the library. It walks to the nearest fire and puts it out by hand,
     * one block a punch, as a player does. Fire it can't get to is left alone for a while.
     */
    private final class FightFire extends Goal {
        /** How long without getting any nearer before it leaves a fire, and how long it then leaves it alone. */
        private static final int STUCK = 60, SKIP = 600;
        private BlockPos fire;
        private int lookWait, punchWait, stuck;
        private double nearest;
        /** Fires it couldn't reach, and the game time until which it leaves each alone. */
        private final Map<BlockPos, Long> skipped = new HashMap<>();

        FightFire() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (state() != NORMAL || getTarget() != null || !(level() instanceof ServerLevel level)) return false;
            if (fire == null && lookWait-- <= 0) {
                lookWait = 40;
                pickFire(level);
            }
            return fire != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (fire == null || !(level() instanceof ServerLevel level)) return;
            idle = 0;
            if (punchWait > 0) punchWait--;
            if (!(level.getBlockState(fire).getBlock() instanceof BaseFireBlock)) {
                // Out (or burnt out): on to the next one straight away.
                pickFire(level);
                if (fire == null) return;
            }
            Vec3 at = Vec3.atCenterOf(fire);
            getLookControl().setLookAt(at.x, at.y, at.z);
            if (inReach(position(), at)) {
                navigation.stop();
                if (punchWait > 0) return;
                punchWait = 12;
                level.broadcastEntityEvent(ArchivistEntity.this, STRIKE_EVENT);
                level.levelEvent(null, LevelEvent.SOUND_EXTINGUISH_FIRE, fire, 0);
                level.removeBlock(fire, false);
                return;
            }
            // Getting no nearer (a fire too high, or a route that ran out): leave it and try another.
            double d = distanceToSqr(at);
            if (d < nearest - 0.25) {
                nearest = d;
                stuck = 0;
            } else if (++stuck > STUCK) {
                skip(level, fire);
                pickFire(level);
                return;
            }
            if (stuck % 20 == 1 || navigation.isDone()) navigation.moveTo(at.x, at.y, at.z, 1.0);
        }

        /** Whether it can punch a fire at this point from standing at that one. */
        private boolean inReach(Vec3 from, Vec3 at) {
            double dx = at.x - from.x, dz = at.z - from.z, dy = at.y - from.y;
            return dx * dx + dz * dz < 2.3 * 2.3 && dy > -1.5 && dy < getBbHeight() + REACH_UP;
        }

        private void skip(ServerLevel level, BlockPos pos) {
            skipped.put(pos, level.getGameTime() + SKIP);
        }

        /**
         * The nearest fire whose route ends somewhere it can be punched from, setting aside each one that
         * can't before trying the next (a few at most, so a library ablaze doesn't stall the server).
         */
        private void pickFire(ServerLevel level) {
            long now = level.getGameTime();
            skipped.values().removeIf(until -> until <= now);
            fire = null;
            stuck = 0;
            nearest = Double.MAX_VALUE;
            for (int tries = 0; tries < 4; tries++) {
                BlockPos found = nearestFire(level);
                if (found == null) return;
                Vec3 at = Vec3.atCenterOf(found);
                if (inReach(position(), at)) {
                    fire = found;
                    return;
                }
                Path path = navigation.createPath(found, 1);
                if (path != null && path.getEndNode() != null && inReach(Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()), at)) {
                    fire = found;
                    navigation.moveTo(path, 1.0);
                    return;
                }
                skip(level, found);
            }
        }

        private BlockPos nearestFire(ServerLevel level) {
            BlockPos around = blockPosition(), best = null;
            double bestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(around.offset(-FIRE_RANGE, -3, -FIRE_RANGE), around.offset(FIRE_RANGE, 6, FIRE_RANGE))) {
                double d = pos.distSqr(around);
                if (d >= bestDistance || !level.isLoaded(pos) || !(level.getBlockState(pos).getBlock() instanceof BaseFireBlock) || skipped.containsKey(pos)) continue;
                bestDistance = d;
                best = pos.immutable();
            }
            return best;
        }
    }
}
