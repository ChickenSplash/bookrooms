package dev.chickensplash.bookrooms.compat;

// 1.20.1 only: a mob's reach as the game judges it from 1.20.5, by boxes (its own grown by a little over half a
// block each way, against its target's) where 1.20.1 measures from centre to centre. The mod's mobs that fight
// in melee judge it this way on every version.
//? if <=1.20.1 {
/*import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

public final class Melee {
    private Melee() {}

    private static final double REACH = Math.sqrt(2.04f) - 0.6f;

    // The space the mob reaches into: its box (with its mount's, riding), grown sideways.
    public static AABB attackBox(Mob mob) {
        AABB box = mob.getBoundingBox();
        Entity vehicle = mob.getVehicle();
        if (vehicle != null) {
            AABB under = vehicle.getBoundingBox();
            box = new AABB(Math.min(box.minX, under.minX), box.minY, Math.min(box.minZ, under.minZ),
                Math.max(box.maxX, under.maxX), box.maxY, Math.max(box.maxZ, under.maxZ));
        }
        return box.inflate(REACH, 0, REACH);
    }

    public static boolean reaches(AABB attackBox, LivingEntity target) {
        return attackBox.intersects(target.getBoundingBox());
    }
}
*///?}
