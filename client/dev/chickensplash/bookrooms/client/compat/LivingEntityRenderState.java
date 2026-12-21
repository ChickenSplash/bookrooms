package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

// What the mod's renderers read of a living entity for one frame, as the game's own render state gives it from
// 1.21.2. Filled by MobRenderer.extractRenderState the way the game fills its own.
public class LivingEntityRenderState {
    public double x, y, z;
    public float ageInTicks, bodyRot, yRot, xRot, walkAnimationPos, walkAnimationSpeed, deathTime;
    public boolean isInvisible, hasRedOverlay;
    public int outlineColor;

    void extract(LivingEntity entity, float partial, boolean upsideDown) {
        x = Mth.lerp(partial, entity.xOld, entity.getX());
        y = Mth.lerp(partial, entity.yOld, entity.getY());
        z = Mth.lerp(partial, entity.zOld, entity.getZ());
        ageInTicks = entity.tickCount + partial;
        isInvisible = entity.isInvisible();
        bodyRot = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        yRot = Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - bodyRot);
        xRot = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        if (upsideDown) {
            xRot = -xRot;
            yRot = -yRot;
        }
        boolean still = entity.isPassenger() || !entity.isAlive();
        walkAnimationPos = still ? 0 : entity.walkAnimation.position(partial);
        walkAnimationSpeed = still ? 0 : entity.walkAnimation.speed(partial);
        deathTime = entity.deathTime > 0 ? entity.deathTime + partial : 0;
        hasRedOverlay = entity.hurtTime > 0 || entity.deathTime > 0;
    }
}
*///?}
