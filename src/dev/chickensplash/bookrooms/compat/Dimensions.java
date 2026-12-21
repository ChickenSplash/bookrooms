package dev.chickensplash.bookrooms.compat;

import net.minecraft.world.entity.EntityDimensions;

/**
 * An entity's size with where its eyes are. From 1.20.5 the size carries its eye height; before, an entity said
 * it apart (getStandingEyeHeight), so the size is the mod's own kind that remembers it, and each of the mod's
 * mobs hands it back there.
 */
public final class Dimensions {
    private Dimensions() {}

    public static EntityDimensions eyed(EntityDimensions dimensions, float eyeHeight) {
        //? if >=1.20.5 {
        return dimensions.withEyeHeight(eyeHeight);
        //?} else
        //return new Eyed(dimensions.width, dimensions.height, dimensions.fixed, eyeHeight);
    }
    //? if <1.20.5 {

    /*// The eye height a size was made with, or the game's own.
    public static float eyeHeight(EntityDimensions dimensions, float fallback) {
        return dimensions instanceof Eyed eyed ? eyed.eyeHeight : fallback;
    }

    private static final class Eyed extends EntityDimensions {
        final float eyeHeight;

        Eyed(float width, float height, boolean fixed, float eyeHeight) {
            super(width, height, fixed);
            this.eyeHeight = eyeHeight;
        }
    }
    *///?}
}
