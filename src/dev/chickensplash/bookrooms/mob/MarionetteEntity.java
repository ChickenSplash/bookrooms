package dev.chickensplash.bookrooms.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Marionette: a copper puppet that unfolds under its lantern and never lets go of the ceiling. It sleeps as a
 * {@link LivingLanternBlock} and hunts what the Archivist hunts ({@link Library#isPrey}).
 *
 * <p>A placeholder so far: it wakes, walks and hits, with no look of its own.
 */
public final class MarionetteEntity extends Monster implements LanternMob {
    public static final float WIDTH = 1.1f, HEIGHT = 2.6f;
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 50)
        .add(Attributes.ATTACK_DAMAGE, 8)
        .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
        .add(Attributes.MOVEMENT_SPEED, 0.27)
        .add(Attributes.FOLLOW_RANGE, 32)
        .build();

    public MarionetteEntity(EntityType<? extends MarionetteEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // The library's own it leaves alone, and fights back when they hurt it; never its own kind.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MarionetteEntity.class));
        targetSelector.addGoal(2, Library.seek(this, entity -> true));
    }

    @Override
    public void woken(BlockPos lantern, BlockState state, LivingEntity prey) {
        if (prey != null) setTarget(prey);
    }

    /** It is its lantern: it never despawns. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
