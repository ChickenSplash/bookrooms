package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A flying book. It lives in a {@link BookNestBlock} and is neutral, as a bee is: it comes out now and
 * then to wander, up to ROAM_RANGE from its nest, and flies back in afterwards. If the nest has gone,
 * is full or can't be reached it keeps wandering and moves into another bookshelf with an open face
 * (which becomes a nest); with none in reach it wanders on. Books only ever go into bookshelves.
 *
 * <p>It goes for whoever sets off the alarm near it (see {@link Nests}): it finds its way with flying
 * pathfinding (as a bee or an allay does), swirls round its target and darts in to peck (half a heart,
 * then a short wait). Each book gives up by itself, when its target stays GIVE_UP_RANGE away for
 * GIVE_UP_TICKS or it has had no way to them for PATHLESS_TICKS. Saved with the world like any mob.
 */
public final class BookEntity extends PathfinderMob {
    public static final AttributeSupplier ATTRIBUTES = Mob.createMobAttributes()
        .add(Attributes.MAX_HEALTH, 2)
        .add(Attributes.ATTACK_DAMAGE, 1)
        .add(Attributes.FOLLOW_RANGE, 32)
        .add(Attributes.FLYING_SPEED, 0.6)
        .add(Attributes.MOVEMENT_SPEED, 0.3)
        .build();

    /** Ticks between pecks, at least, plus up to as many again at random so several books' pecks spread out. */
    private static final int PECK_WAIT = 20;
    /** Close enough, with a clear line, to stop pathfinding and fly straight at the target. */
    private static final double DART_RANGE = 4;
    private static final double GIVE_UP_RANGE = 24;
    private static final int GIVE_UP_TICKS = 100;
    private static final int PATHLESS_TICKS = 200;
    /** How far from its nest a book wanders. */
    private static final double ROAM_RANGE = 24;
    /** How long a wander lasts, at least, plus up to as long again. */
    private static final int OUTING_TICKS = 400;
    /** A book that hasn't reached its shelf by now wanders again and looks for another. */
    private static final int HOMING_TICKS = 300;

    /** The shelf it lives in or is moving into; null when it has none. */
    private BlockPos nest;
    /** A shelf it couldn't get to, not to be picked again straight away. */
    private BlockPos unreachable;
    /** Ticks of wandering left before it wants to go in. */
    private int outing = OUTING_TICKS / 2;
    private int homing, searchWait, roamWait;
    private Vec3 roam;
    private int peckWait;
    /** Ticks since it last had a path to its target, and ticks its target has been too far away. */
    private int pathless, away;
    private final float wobble;

    public BookEntity(EntityType<? extends BookEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        setNoGravity(true);
        xpReward = 1;
        wobble = random.nextFloat() * Mth.TWO_PI;
        peckWait = PECK_WAIT + random.nextInt(PECK_WAIT);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Peck());
        goalSelector.addGoal(2, new Swirl());
        goalSelector.addGoal(3, new Idle());
    }

    /** Just out of the nest at this position: after someone, or for a wander. */
    void left(BlockPos from, LivingEntity after) {
        nest = from;
        outing = OUTING_TICKS + random.nextInt(OUTING_TICKS);
        if (after != null) anger(after);
    }

    /** The alarm reached it: it goes for the culprit (never a player in creative, as vanilla's mobs). */
    void anger(LivingEntity culprit) {
        if (!Nests.prey(culprit)) return;
        setTarget(culprit);
        pathless = away = 0;
    }

    private void calm() {
        setTarget(null);
        pathless = away = 0;
        // A moment to settle, then home.
        outing = 40;
        roam = null;
    }

    @Override
    public void tick() {
        super.tick();
        if (peckWait > 0) peckWait--;
        if (level().isClientSide()) return;
        LivingEntity target = getTarget();
        if (target == null) {
            if (outing > 0) outing--;
            return;
        }
        if (!Nests.prey(target) || target.level() != level()) {
            calm();
            return;
        }
        away = distanceToSqr(target) > GIVE_UP_RANGE * GIVE_UP_RANGE ? away + 1 : 0;
        if (away >= GIVE_UP_TICKS || pathless >= PATHLESS_TICKS) calm();
    }

    /** Hurt one and every book and nest near it is after you. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && source.getEntity() instanceof LivingEntity by) Nests.alarm(level, position(), by, null);
        return hurt;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.storeNullable("nest", BlockPos.CODEC, nest);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        nest = in.read("nest", BlockPos.CODEC).orElse(null);
    }

    /** Books stay, as bees do, and don't take up room that other mobs would spawn into. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    /** Flying: no fall damage (as a bee or a parrot). */
    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Too thin to suffocate: brushing a wall in a narrow corridor shouldn't hurt it. */
    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BOOK_PAGE_TURN.value();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 60;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BOOK_PUT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BOOK_PAGE_TURN.value();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }

    /** Heads for the target by path, counting how long it has been without one. */
    private void chase(LivingEntity target, double speed) {
        if (tickCount % 10 != 0 && !navigation.isDone()) return;
        if (navigation.moveTo(target, speed)) pathless = 0;
        else pathless += 10;
    }

    private boolean dartable(LivingEntity target) {
        return distanceToSqr(target) < DART_RANGE * DART_RANGE && hasLineOfSight(target);
    }

    private void flyTo(Vec3 to, double near, double speed) {
        if (distanceToSqr(to) < near * near) moveControl.setWantedPosition(to.x, to.y, to.z, speed);
        else if (tickCount % 10 == 0 || navigation.isDone()) navigation.moveTo(to.x, to.y, to.z, speed);
    }

    /** Dart in at the target, peck on contact, then wait a little. */
    private final class Peck extends Goal {
        Peck() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && peckWait == 0 && distanceToSqr(target) < 12 * 12;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && peckWait == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            if (getBoundingBox().inflate(0.2).intersects(target.getBoundingBox())) {
                if (level() instanceof ServerLevel level) doHurtTarget(level, target);
                peckWait = PECK_WAIT + random.nextInt(PECK_WAIT);
                // Bounce off.
                setDeltaMovement(getDeltaMovement().scale(-0.6).add(0, 0.15, 0));
                return;
            }
            if (!dartable(target)) {
                chase(target, 1.2);
                return;
            }
            navigation.stop();
            pathless = 0;
            Vec3 eye = target.getEyePosition().add(0, -0.3, 0);
            moveControl.setWantedPosition(eye.x, eye.y, eye.z, 1.4);
        }
    }

    /** Between pecks: swirl round the target when it can see it close by, on its own wobbling orbit; otherwise find a way to it. */
    private final class Swirl extends Goal {
        Swirl() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            if (!(distanceToSqr(target) < 6 * 6 && hasLineOfSight(target))) {
                chase(target, 1.0);
                return;
            }
            pathless = 0;
            navigation.stop();
            Vec3 centre = target.position().add(0, target.getBbHeight() * 0.6, 0);
            float t = tickCount * 0.12f + wobble;
            double radius = 1.8 + 0.6 * Mth.sin(t * 0.7f);
            moveControl.setWantedPosition(centre.x + radius * Mth.cos(t), centre.y + 0.8 + 0.5 * Mth.sin(t * 1.3f),
                centre.z + radius * Mth.sin(t), 0.8);
        }
    }

    /** Nobody to chase: wander, and when the wander is over fly into a shelf. */
    private final class Idle extends Goal {
        Idle() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) return;
            if (outing > 0 || !goHome(level)) wander(level);
        }

        /** Flies to its shelf and in. False when it has no shelf to go to (yet). */
        private boolean goHome(ServerLevel level) {
            if (nest != null && !Nests.vacancy(level, nest)) nest = null;
            if (nest == null) {
                if (searchWait-- > 0) return false;
                searchWait = 100;
                nest = Nests.findShelf(level, blockPosition(), unreachable);
                homing = 0;
                if (nest == null) return false;
            }
            BlockPos door = Nests.door(level, nest);
            if (door == null) {
                nest = null;
                return false;
            }
            Vec3 at = Vec3.atCenterOf(door);
            if (distanceToSqr(at) < 1.2 * 1.2) {
                if (Nests.enter(level, nest, BookEntity.this)) discard();
                else nest = null;
                return true;
            }
            if (++homing > HOMING_TICKS) {
                // Can't get there: wander a while, then try another.
                unreachable = nest;
                nest = null;
                outing = OUTING_TICKS / 2;
                return false;
            }
            flyTo(at, 3, 0.8);
            return true;
        }

        private void wander(ServerLevel level) {
            if (roam == null || roamWait-- <= 0) {
                roamWait = 60 + random.nextInt(80);
                for (int i = 0; i < 8; i++) {
                    BlockPos p = blockPosition().offset(random.nextInt(13) - 6, random.nextInt(4) - 1, random.nextInt(13) - 6);
                    if (!level.isLoaded(p) || !level.getBlockState(p).isAir()) continue;
                    if (nest != null && p.distSqr(nest) > ROAM_RANGE * ROAM_RANGE && p.distSqr(nest) >= blockPosition().distSqr(nest)) continue;
                    roam = Vec3.atCenterOf(p);
                    break;
                }
                if (roam == null) roam = position();
            }
            if (distanceToSqr(roam) > 2 * 2) {
                flyTo(roam, 0, 0.6);
                return;
            }
            navigation.stop();
            float t = tickCount * 0.08f + wobble;
            moveControl.setWantedPosition(roam.x + 0.8 * Mth.cos(t), roam.y + 0.3 * Mth.sin(t * 1.3f), roam.z + 0.8 * Mth.sin(t), 0.4);
        }
    }
}
