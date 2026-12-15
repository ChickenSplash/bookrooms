package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Archivist: a tall, hunched figure in a robe of pages with a closed book for a face. One comes out
 * of a bookshelf for every {@link Archivists#SHELVES_EACH} generated shelves broken in the Bookrooms.
 * It kills everything it sees except its own kind, flying books and endermen. About 3 blocks tall, it
 * drops onto all fours wherever there is less headroom, so a 2-high gap doesn't stop it (its hitbox
 * keeps its width and only gets lower). With nothing to kill for IDLE_TICKS it walks back into a
 * bookshelf; with none in reach it wanders until it finds one.
 */
public final class ArchivistEntity extends Monster {
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 60)
        .add(Attributes.ATTACK_DAMAGE, 8)
        .add(Attributes.ATTACK_KNOCKBACK, 1)
        .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
        .add(Attributes.MOVEMENT_SPEED, 0.27)
        .add(Attributes.FOLLOW_RANGE, 32)
        .build();

    public static final float HEIGHT = 2.9f, CRAWL_HEIGHT = 1.9f, WIDTH = 0.6f;
    private static final EntityDimensions STANDING = EntityDimensions.scalable(WIDTH, HEIGHT).withEyeHeight(2.55f);
    private static final EntityDimensions CRAWL = EntityDimensions.scalable(WIDTH, CRAWL_HEIGHT).withEyeHeight(1.3f);

    /** What it is doing besides living: coming out of a shelf, or going back into one. */
    public static final byte NORMAL = 0, EMERGING = 1, LEAVING = 2;
    public static final int EMERGE_TICKS = 70, LEAVE_TICKS = 40;
    /** The entity event that starts the strike on the client. */
    private static final byte STRIKE_EVENT = 4;
    public static final int STRIKE_TICKS = 12;
    /** Nothing to kill for this long (30 seconds) and it goes back into a shelf. */
    private static final int IDLE_TICKS = 600;
    private static final int SHELF_RANGE = 16;

    private static final EntityDataAccessor<Boolean> CRAWLING = SynchedEntityData.defineId(ArchivistEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(ArchivistEntity.class, EntityDataSerializers.BYTE);

    /** Ticks since the state last changed (counted on both sides). */
    public int stateAge;
    /** For the renderer: how far down on all fours it is, how far open the cover is (each 0 to 1, with last tick's value), and the strike's ticks left. */
    public float crawlAnim, crawlAnimO, openAnim, openAnimO;
    public int strikeTicks;

    private int idle, standWait, searchWait;
    private Archivists.Spot shelf;
    private final boolean ready;

    public ArchivistEntity(EntityType<? extends ArchivistEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
        ready = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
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
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(3, new GoIn());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, ArchivistEntity.class, BookEntity.class, Enderman.class, Creeper.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (entity, level) -> prey(entity)));
    }

    /** Everything alive, except its own kind, flying books and endermen. */
    private static boolean prey(LivingEntity entity) {
        return !(entity instanceof ArchivistEntity || entity instanceof BookEntity || entity instanceof Enderman || entity instanceof Creeper || entity instanceof ArmorStand);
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
            return;
        }
        ServerLevel level = (ServerLevel) level();
        headroom(level);
        byte state = state();
        if (state == EMERGING) {
            if (stateAge % 5 == 0) pages(level, 6);
            if (stateAge >= EMERGE_TICKS) setState(NORMAL);
        } else if (state == LEAVING) {
            if (stateAge % 5 == 0) pages(level, 6);
            if (stateAge >= LEAVE_TICKS) discard();
        } else if (getTarget() != null) {
            idle = 0;
            shelf = null;
        } else {
            idle++;
        }
    }

    /** Down on all fours where it can't stand, or where the way ahead is too low to walk into; up again once there has been room for a moment. */
    private void headroom(ServerLevel level) {
        Vec3 at = position();
        AABB standing = STANDING.makeBoundingBox(at).deflate(0.05, 0, 0.05).setMinY(at.y + 0.1);
        boolean low = !level.noCollision(this, standing);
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
        snapTo(spot.front().getX() + 0.5, spot.front().getY(), spot.front().getZ() + 0.5, yaw, 0);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, STRIKE_EVENT);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STRIKE_EVENT) strikeTicks = STRIKE_TICKS;
        else super.handleEntityEvent(id);
    }

    /** Its arms are long, and on all fours its hands are well ahead of its body: it reaches as far as they do. */
    @Override
    protected AABB getAttackBoundingBox(double reach) {
        return super.getAttackBoundingBox(reach).inflate(0.6, 0, 0.6);
    }

    /** Half in the shelf, it can't be hurt or shoved (as a warden digging in or out). */
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return state() != NORMAL && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }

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
        return SoundEvents.BOOK_PAGE_TURN.value();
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

    /** Nothing to kill for a while: walk to a bookshelf and back into it. */
    private final class GoIn extends Goal {
        private int walking;

        GoIn() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (state() != NORMAL || idle < IDLE_TICKS || !(level() instanceof ServerLevel level)) return false;
            if (shelf == null && searchWait-- <= 0) {
                searchWait = 100;
                shelf = Archivists.findSpot(level, blockPosition(), SHELF_RANGE, isCrawling() ? 2 : 3);
                walking = 0;
            }
            return shelf != null;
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
            // Can't get there: forget it and look again later, wandering meanwhile.
            if (++walking > 400) {
                shelf = null;
                return;
            }
            if (walking % 20 == 1 || navigation.isDone()) navigation.moveTo(at.x, at.y, at.z, 0.8);
        }
    }
}
