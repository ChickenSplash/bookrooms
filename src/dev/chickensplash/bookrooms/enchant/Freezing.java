package dev.chickensplash.bookrooms.enchant;

// 1.21.1 only: the game's Freezing effect, which 1.21.1 lacks (Frostbite's data names this in its place there).
//? if <=1.21.1 {
/*import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

// The mob effect bookrooms:freezing, the game's own Freezing (26.4) made again: while it lasts, a mob that can
// freeze stays frozen through, so it is slowed and takes 1.5 freeze damage every 2 seconds, where powder snow
// gives 1. Later in the same tick the game thaws everything by 2, and hurts what is frozen through on every
// 40th tick: so this sets the frost 2 over full, and on those ticks hurts by 1.5 first (the game's 1 then does
// nothing, as a smaller hit straight after a bigger one).
public final class Freezing extends MobEffect {
    private static final float DAMAGE = 1.5F;

    public Freezing() {
        super(MobEffectCategory.HARMFUL, 10415854, ParticleTypes.SNOWFLAKE);
    }

    @Override
    public boolean applyEffectTick(LivingEntity mob, int amplifier) {
        if (!mob.canFreeze()) return true;
        mob.setTicksFrozen(mob.getTicksRequiredToFreeze() + 2);
        if (mob.tickCount % 40 == 0 && !mob.level().isClientSide()) mob.hurt(mob.damageSources().freeze(), DAMAGE);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
*///?}
