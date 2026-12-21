package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*// Colours as ARGB ints, as the game's own ARGB has them from 1.21.2.
public final class ARGB {
    private ARGB() {}

    // White, this opaque (0 to 1).
    public static int white(float alpha) {
        return Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24 | 0xFFFFFF;
    }

    // Each channel of one times the other's, as fractions of 255.
    public static int multiply(int a, int b) {
        if (a == -1) return b;
        if (b == -1) return a;
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) out |= ((a >>> shift & 0xFF) * (b >>> shift & 0xFF) / 255) << shift;
        return out;
    }
}
*///?}
