package dev.chickensplash.bookrooms;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A flying book: one of a flock that bursts out of a bookshelf nest when it hears a noise (see
 * {@link Nests}). It finds its way round the maze with flying pathfinding (as a bee or an allay does),
 * darts in to peck at its flock's target once close (half a heart, then a short wait), and when its
 * flock gives up it flies to a bookshelf's open face and slips in. Never saved: a book whose chunk
 * unloads goes back into a shelf instead (see {@link #onRemoval}).
 */
public final class BookEntity extends Monster {
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 2)
        .add(Attributes.ATTACK_DAMAGE, 1)
        .add(Attributes.FOLLOW_RANGE, 32)
        .add(Attributes.FLYING_SPEED, 0.6)
        .add(Attributes.MOVEMENT_SPEED, 0.3)
        .build();

    /** Ticks between pecks, at least, plus up to as many again at random so a flock's pecks spread out. */
    private static final int PECK_WAIT = 20;
    /** Close enough, with a clear line, to stop pathfinding and fly straight at the target. */
    private static final double DART_RANGE = 4;
    /** A retreating book that hasn't reached its shelf by now slips into the wall where it is. */
    private static final int RETREAT_TICKS = 300;

    Nests.Flock flock;
    private int peckWait;
    /** Ticks since this book last had a path to its target: its flock gives up when all of them are stuck. */
    int pathless;
    private int retreatTicks;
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
    public void tick() {
        super.tick();
        if (peckWait > 0) peckWait--;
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

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Retreat());
        goalSelector.addGoal(2, new Peck());
        goalSelector.addGoal(3, new Swirl());
    }

    @Override
    public LivingEntity getTarget() {
        return flock == null || flock.retreating() ? null : flock.target();
    }

    /** Books never wander off and despawn: their flock decides when they go home. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        // A chunk unloading under a live book: it slips back into the shelf its flock was heading for, or came from.
        if (flock != null && (reason == RemovalReason.UNLOADED_TO_CHUNK || reason == RemovalReason.UNLOADED_WITH_PLAYER)) {
            flock.home(this);
        }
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

    /** Where the flock swirls: round its target's chest, or round the flock's middle when it has none. */
    private Vec3 swirlCentre() {
        LivingEntity target = getTarget();
        if (target != null) return target.position().add(0, target.getBbHeight() * 0.6, 0);
        return flock != null ? flock.centre() : position();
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

    /** Between pecks: swirl round the target when it can see it close by, each book on its own wobbling orbit; otherwise find a way to it. */
    private final class Swirl extends Goal {
        Swirl() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null && !(distanceToSqr(target) < 6 * 6 && hasLineOfSight(target))) {
                chase(target, 1.0);
                return;
            }
            if (target != null) pathless = 0;
            navigation.stop();
            Vec3 centre = swirlCentre();
            float t = tickCount * 0.12f + wobble;
            double radius = 1.8 + 0.6 * Mth.sin(t * 0.7f);
            moveControl.setWantedPosition(centre.x + radius * Mth.cos(t), centre.y + 0.8 + 0.5 * Mth.sin(t * 1.3f),
                centre.z + radius * Mth.sin(t), target != null ? 0.8 : 0.4);
        }
    }

    /** The flock has given up: fly to its shelf's open face, slip in, and be gone. */
    private final class Retreat extends Goal {
        Retreat() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return flock != null && flock.retreating();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Vec3 door = flock.doorCentre();
            if (distanceToSqr(door) < 1.2 * 1.2 || ++retreatTicks > RETREAT_TICKS) {
                flock.home(BookEntity.this);
                discard();
                return;
            }
            if (distanceToSqr(door) < 3 * 3) moveControl.setWantedPosition(door.x, door.y, door.z, 0.8);
            else if (tickCount % 10 == 0 || navigation.isDone()) navigation.moveTo(door.x, door.y, door.z, 1.0);
        }
    }
}
