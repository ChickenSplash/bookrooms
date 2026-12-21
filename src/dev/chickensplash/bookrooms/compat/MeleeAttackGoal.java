package dev.chickensplash.bookrooms.compat;

// 1.20.1 only: the game's melee goal as it is from 1.20.5 (stonecutter.gradle.kts swaps the import), which
// asks the mob whether its target is in reach (see Melee) instead of measuring the distance itself.
//? if <=1.20.1 {
/*import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;

public class MeleeAttackGoal extends net.minecraft.world.entity.ai.goal.MeleeAttackGoal {
    public MeleeAttackGoal(PathfinderMob mob, double speed, boolean followingTargetEvenIfNotSeen) {
        super(mob, speed, followingTargetEvenIfNotSeen);
    }

    @Override
    protected final void checkAndPerformAttack(LivingEntity target, double distanceSqr) {
        checkAndPerformAttack(target);
    }

    protected void checkAndPerformAttack(LivingEntity target) {
        if (canPerformAttack(target)) {
            resetAttackCooldown();
            mob.swing(InteractionHand.MAIN_HAND);
            mob.doHurtTarget(target);
        }
    }

    protected boolean canPerformAttack(LivingEntity target) {
        return isTimeToAttack() && mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target);
    }
}
*///?}
