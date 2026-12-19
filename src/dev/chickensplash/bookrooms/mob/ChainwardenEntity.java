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
 * The Chainwarden: an iron golem's build in blackened lantern iron, the lantern caged in its chest and its arms lengths of chain ending in heavy fists. It sleeps as a
 * {@link LivingLanternBlock} and hunts what the Archivist hunts ({@link Library#isPrey}).
 *
 * <p>A placeholder so far: it wakes, walks and hits, with no look of its own.
 */
public final class ChainwardenEntity extends Monster implements LanternMob {
    public static final float WIDTH = 1.4f, HEIGHT = 2.8f;
    public static final AttributeSupplier ATTRIBUTES = Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH, 80)
        .add(Attributes.ATTACK_DAMAGE, 12)
        .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
        .add(Attributes.MOVEMENT_SPEED, 0.25)
        .add(Attributes.FOLLOW_RANGE, 32)
        .build();

    public ChainwardenEntity(EntityType<? extends ChainwardenEntity> type, Level level) {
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
        targetSelector.addGoal(1, new HurtByTargetGoal(this, ChainwardenEntity.class));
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
