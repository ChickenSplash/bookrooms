package dev.chickensplash.bookrooms.client;

/**
 * The Marionette's pose for one frame: where each part of its model is, how it is turned and how big, and
 * how much chain is out. Nothing of the game is used here, only sums, because the same sums are written
 * again in design/marionette.html (between its pose markers), where the movement was worked out and can be
 * played a tick at a time: the two are kept the same line for line, so what plays there is what is drawn here.
 * Everything is in the model's terms: pixels, y down, degrees.
 *
 * <p>The model hangs: {@code rig} is the point on the ceiling its chain runs from, {@code lamp} the bottom
 * centre of the lantern's block, and the puppet hangs under the lamp by a rod, with four strings from the
 * control bar under the lantern to its wrists and knees. Folded away ({@code unfold} 0) every part is
 * scaled to nothing and the lamp is all there is, exactly where the lantern's block was.
 */
final class MarionettePose {
    static final int RIG = 0, LAMP = 1, CROSS = 2, STRING_ARM_L = 3, STRING_ARM_R = 4, STRING_LEG_L = 5, STRING_LEG_R = 6, NECK = 7, HEAD = 8, JAW = 9,
        TORSO = 10, ARM_L = 11, FORE_L = 12, ARM_R = 13, FORE_R = 14, LEG_L = 15, SHIN_L = 16, FOOT_L = 17, LEG_R = 18, SHIN_R = 19, FOOT_R = 20, PARTS = 21;
    /** The model's parts by those numbers, as assets/bookrooms/entity_models/marionette.json names them. */
    static final String[] NAMES = {"rig", "lamp", "cross", "string_arm_l", "string_arm_r", "string_leg_l", "string_leg_r", "neck", "head", "jaw",
        "torso", "arm_l", "fore_l", "arm_r", "fore_r", "leg_l", "shin_l", "foot_l", "leg_r", "shin_r", "foot_r"};
    /** The states, as MarionetteEntity has them. */
    static final int NORMAL = 0, WAKING = 1, RETURNING = 2, GRABBING = 3, LIFTING = 4, HOLDING = 5, THROWING = 6;
    /** From the bottom of the lantern's block to the puppet's feet, unfolded: 31 pixels of puppet and one of air. */
    static final double HANG = 32;

    private MarionettePose() {}

    static double sat(double x) {
        return x < 0 ? 0 : x > 1 ? 1 : x;
    }

    static double ss(double a, double b, double x) {
        double t = sat((x - a) / (b - a));
        return t * t * (3 - 2 * t);
    }

    static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static void put(float[][] o, int i, double x, double y, double z, double rx, double ry, double rz, double sx, double sy, double sz) {
        float[] r = o[i];
        r[0] = (float) x; r[1] = (float) y; r[2] = (float) z; r[3] = (float) rx; r[4] = (float) ry; r[5] = (float) rz; r[6] = (float) sx; r[7] = (float) sy; r[8] = (float) sz;
    }

    /** A point in part i's own space, moved into its parent's: scaled, turned about x, then y, then z, and moved to the pivot (as ModelPart does). */
    private static void xf(float[][] o, int i, double[] v) {
        float[] r = o[i];
        double x = v[0] * r[6], y = v[1] * r[7], z = v[2] * r[8], a, c, s, n;
        a = r[3] * Math.PI / 180; c = Math.cos(a); s = Math.sin(a); n = y * c - z * s; z = y * s + z * c; y = n;
        a = r[4] * Math.PI / 180; c = Math.cos(a); s = Math.sin(a); n = x * c + z * s; z = -x * s + z * c; x = n;
        a = r[5] * Math.PI / 180; c = Math.cos(a); s = Math.sin(a); n = x * c - y * s; y = x * s + y * c; x = n;
        v[0] = x + r[0]; v[1] = y + r[1]; v[2] = z + r[2];
    }

    /** A string (a box 16 long, hanging down from its pivot) from one point of the lamp's space to another. */
    private static void aim(float[][] o, int i, double ax, double ay, double az, double[] v, double thick) {
        double dx = v[0] - ax, dy = v[1] - ay, dz = v[2] - az, length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.01 || thick <= 0) { put(o, i, ax, ay, az, 0, 0, 0, 0, 0, 0); return; }
        put(o, i, ax, ay, az, Math.asin(dz / length) * 180 / Math.PI, 0, Math.atan2(-dx, dy) * 180 / Math.PI, thick, length / 16, thick);
    }

    /**
     * Fills o (PARTS rows of 9: pivot, turn in degrees about x, y, z, scale) and returns the chain's length:
     * the pixels between the ceiling and the top of the lantern's block.
     *
     * @param ceiling pixels from its feet up to the ceiling it hangs from
     * @param unfold 0 folded away inside the lantern to 1 out
     * @param state what it is doing
     * @param t the ticks it has been at it
     * @param age its age in ticks
     * @param strike the strike from 0 to 1, or -1 for none
     * @param aggro 0 calm to 1 with something to kill
     * @param death ticks since it died, or 0
     */
    static double pose(float[][] o, double ceiling, double unfold, int state, double t, double age, double walkPos, double walkSpeed, double strike, double aggro,
            double headYaw, double headPitch, double death) {
        final double U = sat(unfold);
        // How much of its own life shows: none while it is folded or folding.
        final double live = ss(0.86, 1, U);
        // Each part grows out of the one before it, from the lantern down.
        final double gCross = ss(0, 0.12, U), gNeckW = ss(0.04, 0.1, U), gNeck = ss(0.04, 0.16, U), gHead = ss(0.16, 0.36, U);
        final double gTorsoW = ss(0.28, 0.38, U), gTorso = ss(0.28, 0.52, U);
        final double gArm = ss(0.52, 0.7, U), gFore = ss(0.7, 0.86, U), gLeg = ss(0.52, 0.72, U), gShin = ss(0.72, 0.9, U);

        // Hanging there: a slow sway, the head tilting, the hands dangling in front.
        double bob = 0.5 * Math.sin(age * 0.08) * live;
        double rigX = 1.0 * Math.sin(age * 0.037 + 1) * live, rigZ = 1.5 * Math.sin(age * 0.05) * live;
        double neckX = 0, neckZ = 2 * Math.sin(age * 0.05 - 0.6) * live, drop = 0;
        double torsoX = 0, torsoY = 4 * Math.sin(age * 0.03) * live;
        double headX = headPitch * live, headY = headYaw * live, headZ = 6 * Math.sin(age * 0.021) * live;
        double jaw = 0, crossX = 0, crossZ = 2 * Math.sin(age * 0.045) * live, strings = 1, shake = 0;
        double armXL = -20 + 3 * Math.sin(age * 0.06) * live, armXR = -20 + 3 * Math.sin(age * 0.06 + 2) * live, armZ = 6;
        double foreXL = -50 + 5 * Math.sin(age * 0.07 + 1) * live, foreXR = -50 + 5 * Math.sin(age * 0.07 + 3) * live;
        double legXL = -8, legXR = -8, shinXL = 14, shinXR = 14;

        // Something to kill: hands up, head down, the jaw clacking.
        final double a = sat(aggro) * live, clack = Math.max(0, Math.sin(age * 0.35));
        armXL -= 15 * a; armXR -= 15 * a; foreXL -= 10 * a; foreXR -= 10 * a; headX += 8 * a;
        jaw = a * clack * clack * 0.8;

        // Moving: the control bar rocks and each knee is pulled up in turn; the puppet trails behind its chain.
        final double s = sat(walkSpeed) * live, sw = Math.sin(walkPos * 0.6662);
        final double kneeL = Math.max(0, sw), kneeR = Math.max(0, -sw);
        legXL -= 42 * kneeL * s; shinXL += 55 * kneeL * s; legXR -= 42 * kneeR * s; shinXR += 55 * kneeR * s;
        armXL += 12 * sw * s; armXR -= 12 * sw * s;
        bob -= 1.2 * Math.abs(sw) * s; rigX += 2.5 * s; crossZ -= 7 * sw * s; torsoY += 6 * sw * s;

        // The strike: the strings jerk both arms up over its head, then slam them down.
        if (strike >= 0) {
            final double up = ss(0, 0.28, strike) * (1 - ss(0.42, 0.56, strike)), down = ss(0.42, 0.56, strike) * (1 - ss(0.66, 1, strike));
            armXL = mix(mix(armXL, -155, up), -48, down); armXR = mix(mix(armXR, -155, up), -48, down);
            foreXL = mix(mix(foreXL, -15, up), -12, down); foreXR = mix(mix(foreXR, -15, up), -12, down);
            armZ = mix(armZ, 3, Math.max(up, down));
            torsoX += -10 * up + 22 * down; bob += -2.5 * up + 1.5 * down;
            jaw = Math.max(jaw, ss(0.15, 0.45, strike) * (1 - ss(0.75, 1, strike)));
            legXL += -10 * up + 18 * down; legXR += -10 * up + 18 * down; shinXL += 20 * down; shinXR += 20 * down;
            crossX += -14 * up + 10 * down; headX += -18 * up + 14 * down;
        }

        // The hoist: both hands out to take hold, up over its head as it reels itself in, a shake at the top, and the throw.
        double hold = 0, hArm = -88, hFore = -6, hTorso = 10, hHead = 0, hLeg = 0, hShin = 0, hJaw = 1;
        if (state == GRABBING) {
            hold = ss(0, 6, t);
        } else if (state == LIFTING) {
            final double q = ss(0, 16, t);
            hold = 1; hArm = mix(-88, -132, q); hTorso = mix(10, -6, q); hHead = -25 * q; hLeg = 12 * q; hShin = 16 * q; hJaw = mix(1, 0.3, q);
        } else if (state == HOLDING) {
            hold = 1; hArm = -132 + 4 * Math.sin(t * 2.2); hTorso = -6; hHead = -25; hLeg = 12; hShin = 16; hJaw = 0.5 + 0.5 * Math.sin(t * 1.8);
            bob += 0.6 * Math.sin(t * 2.2); shake = 3 * Math.sin(t * 2.6);
        } else if (state == THROWING) {
            final double d = ss(0, 3, t);
            hold = 1 - ss(4, 10, t); hArm = mix(-132, -35, d); hFore = mix(-6, -10, d); hTorso = mix(-6, 26, d); hHead = mix(-25, 12, d);
            hLeg = mix(12, 20, d); hShin = mix(16, 24, d);
        }
        if (hold > 0) {
            armXL = mix(armXL, hArm, hold); armXR = mix(armXR, hArm, hold); foreXL = mix(foreXL, hFore, hold); foreXR = mix(foreXR, hFore, hold);
            armZ = mix(armZ, -5, hold);
            torsoX += hTorso * hold; headX += hHead * hold; legXL += hLeg * hold; legXR += hLeg * hold; shinXL += hShin * hold; shinXR += hShin * hold;
            jaw = Math.max(jaw, hJaw * hold);
        }

        // Folded: forearms up against its arms, knees up against its chest, swinging down as each limb comes out.
        final double fArm = ss(0.56, 0.88, U), fFore = ss(0.72, 0.98, U), fLeg = ss(0.54, 0.86, U), fShin = ss(0.74, 1, U);
        armXL = mix(12, armXL, fArm); armXR = mix(12, armXR, fArm); foreXL = mix(-160, foreXL, fFore); foreXR = mix(-160, foreXR, fFore);
        legXL = mix(-125, legXL, fLeg); legXR = mix(-125, legXR, fLeg); shinXL = mix(145, shinXL, fShin); shinXR = mix(145, shinXR, fShin);
        armZ = mix(0, armZ, fArm);
        headX += 30 * (1 - ss(0.3, 0.75, U));
        // It swings as it comes down, and bounces once on its strings as they take its weight.
        final double wobble = ss(0.2, 0.5, U) * (1 - U), bounce = sat((U - 0.86) / 0.14);
        rigZ += 4 * Math.sin(U * 38) * wobble; neckX += 6 * Math.sin(U * 29 + 1) * wobble;
        bob += 2.2 * Math.sin(bounce * Math.PI * 3) * (1 - bounce);
        jaw = Math.max(jaw, ss(0.88, 0.94, U) * (1 - ss(0.94, 1, U)));

        // Dead: the strings let go and it falls in a heap under its lantern.
        if (death > 0) {
            final double d = ss(0, 9, death);
            strings = 1 - ss(0, 2, death);
            drop = 11 * d * d; neckZ += 14 * d; torsoX += 62 * d; headX += 45 * d; headZ += 20 * d; crossZ += 25 * d;
            armXL = mix(armXL, 8, d); armXR = mix(armXR, -4, d); foreXL = mix(foreXL, -10, d); foreXR = mix(foreXR, -25, d);
            legXL = mix(legXL, -95, d); legXR = mix(legXR, -80, d); shinXL = mix(shinXL, 150, d); shinXR = mix(shinXR, 140, d);
            jaw = Math.max(jaw, d);
        }

        final double chain = Math.max(0, ceiling - 16 - HANG * U);
        put(o, RIG, 0, -ceiling, 0, rigX, 0, rigZ, 1, 1, 1);
        put(o, LAMP, 0, 16 + chain + bob, 0, 0, 0, 0, 1, 1, 1);
        put(o, CROSS, 0, 0, 0, crossX, 0, crossZ, gCross, gCross, gCross);
        put(o, NECK, 0, drop, 0, neckX, 0, neckZ, gNeckW, gNeck, gNeckW);
        put(o, HEAD, 0, 5, 0, headX, headY, headZ, gHead, gHead, gHead);
        put(o, JAW, 0, 1 + 1.6 * jaw, -2.5, 12 * jaw, 0, 0, 1, 1, 1);
        put(o, TORSO, 0, 8, 0, torsoX, torsoY, 0, gTorsoW, gTorso, gTorsoW);
        put(o, ARM_L, 6, 2, 0, armXL, 0, -armZ + shake, sat(gArm * 2.5), gArm, sat(gArm * 2.5));
        put(o, ARM_R, -6, 2, 0, armXR, 0, armZ + shake, sat(gArm * 2.5), gArm, sat(gArm * 2.5));
        put(o, FORE_L, 0, 6, 0, foreXL, 0, 0, sat(gFore * 2.5), gFore, sat(gFore * 2.5));
        put(o, FORE_R, 0, 6, 0, foreXR, 0, 0, sat(gFore * 2.5), gFore, sat(gFore * 2.5));
        put(o, LEG_L, 2, 10, 0, legXL, 0, 0, sat(gLeg * 2.5), gLeg, sat(gLeg * 2.5));
        put(o, LEG_R, -2, 10, 0, legXR, 0, 0, sat(gLeg * 2.5), gLeg, sat(gLeg * 2.5));
        put(o, SHIN_L, 0, 7, 0, shinXL, 0, 0, sat(gShin * 2.5), gShin, sat(gShin * 2.5));
        put(o, SHIN_R, 0, 7, 0, shinXR, 0, 0, sat(gShin * 2.5), gShin, sat(gShin * 2.5));
        put(o, FOOT_L, 0, 5, 0, 10 + 0.35 * (shinXL - 14), 0, 0, 1, 1, 1);
        put(o, FOOT_R, 0, 5, 0, 10 + 0.35 * (shinXR - 14), 0, 0, 1, 1, 1);

        // The four strings, from the ends of the control bar to its wrists and knees, wherever those have got to.
        final double[] from = {0, 0, 0}, to = {0, 0, 0};
        for (int side = 0; side < 2; side++) {
            final int sign = side == 0 ? 1 : -1, arm = side == 0 ? ARM_L : ARM_R, fore = side == 0 ? FORE_L : FORE_R, leg = side == 0 ? LEG_L : LEG_R;
            from[0] = 6 * sign; from[1] = -0.5; from[2] = 0; xf(o, CROSS, from);
            to[0] = 0; to[1] = 6; to[2] = 0; xf(o, fore, to); xf(o, arm, to); xf(o, TORSO, to); xf(o, NECK, to);
            aim(o, side == 0 ? STRING_ARM_L : STRING_ARM_R, from[0], from[1], from[2], to, 0.4 * strings * sat(gFore * 4));
            from[0] = 4.5 * sign; from[1] = -0.5; from[2] = -5; xf(o, CROSS, from);
            to[0] = 0; to[1] = 7; to[2] = 0; xf(o, leg, to); xf(o, TORSO, to); xf(o, NECK, to);
            aim(o, side == 0 ? STRING_LEG_L : STRING_LEG_R, from[0], from[1], from[2], to, 0.4 * strings * sat(gLeg * 4));
        }
        return chain + bob;
    }
}
