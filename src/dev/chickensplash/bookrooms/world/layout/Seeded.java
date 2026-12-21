package dev.chickensplash.bookrooms.world.layout;

import java.util.SplittableRandom;

/** The randomness everything is worked out from: the same numbers from the same seed and position every time. */
public final class Seeded {
    private Seeded() {}

    record Key(long seed, int a, int b, int c) {}

    // ---- Randomness ----

    public static SplittableRandom random(long seed, int a, int b, int c, int salt) {
        long h = seed;
        h = mix(h ^ (a * 0x9E3779B97F4A7C15L));
        h = mix(h ^ (b * 0xC2B2AE3D27D4EB4FL));
        h = mix(h ^ (c * 0x165667B19E3779F9L));
        h = mix(h ^ (salt * 0xD6E8FEB86659FD93L));
        return new SplittableRandom(h);
    }

    static int pick(SplittableRandom r, int[] weights) {
        int total = 0;
        for (int w : weights) total += w;
        int roll = r.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    static double sq(double d) {
        return d * d;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
