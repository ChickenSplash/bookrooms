package dev.chickensplash.bookrooms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.lantern.SoulwickEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * Draws the Soulwick: a hooded wraith in a cloak worn to rags, bone claws, and a soul lantern hung in its hood for a
 * face. Its boxes are in assets/bookrooms/entity_models/soulwick.json (see {@link ModelFile}), written with its
 * textures by tools/soulwick.py.
 *
 * <p>A ghost: it is drawn see-through, faintly, and only to a player within {@link SoulwickEntity#VISIBLE_RANGE}
 * blocks of it, fading in over the last {@link SoulwickEntity#FADE_FROM}; further off, nothing of it is drawn, its
 * shadow neither. The lantern's glass and its light on the hood's lining glow (soulwick_glow.png) as faintly as the
 * rest is seen, guttering as it burns.
 *
 * <p>Everything it does is posed in {@link Model#setupAnim}: the cloak coming out of the lantern and going back into it
 * (what is left at the end is a lantern the size of the block it turns into), hovering, hunting, the claw, being hit
 * and dying. design/soulwick.html plays the same poses from the same file with a timeline, and its movement is written
 * there line for line as here: change one, change the other. Angles are degrees until they are set on a part, lengths
 * are pixels, times are ticks.
 */
public final class SoulwickRenderer extends MobRenderer<SoulwickEntity, SoulwickRenderer.State, SoulwickRenderer.Model> {
    private static final Identifier TEXTURE = Bookrooms.id("textures/entity/soulwick.png");
    private static final Identifier GLOW = Bookrooms.id("textures/entity/soulwick_glow.png");
    /** How solid it looks at its clearest, of 1. */
    private static final float GHOST = 0.7f;
    /** It is lit by its own lantern at least this much, wherever it is. */
    private static final int LANTERN_LIGHT = 10;

    public SoulwickRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(ModelFile.load(context, "soulwick").bakeRoot()), 0);
        addLayer(new Glow(this));
    }

    /** What the model needs to know about one Soulwick for one frame. */
    public static final class State extends LivingEntityRenderState {
        /** How much of it is seen, 0 to 1 (the fade with distance, and its death). */
        float seen;
        /** What it is doing and for how many ticks; and ticks into its claw, or -1. */
        byte kind;
        float kindTime, slash = -1;
        /** How far roused to a hunt, 0 to 1; and 1 just hit, down to 0. */
        float aggro, hurt;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SoulwickEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        double distance = viewer == null ? 0 : Math.sqrt(viewer.getPosition(partial).distanceToSqr(entity.getPosition(partial)));
        float seen = (float) Math.clamp((SoulwickEntity.VISIBLE_RANGE - distance) / SoulwickEntity.FADE_FROM, 0.0, 1.0);
        // Dying, it only fades once the cloak has dropped.
        state.seen = seen * (1 - Model.ease((state.deathTime - 11) / 9));
        state.kind = entity.kind();
        state.kindTime = entity.kindAge + partial;
        state.slash = entity.slashTicks >= 0 ? entity.slashTicks + partial : -1;
        state.aggro = Mth.lerp(partial, entity.aggroAnimO, entity.aggroAnim);
        state.hurt = entity.hurtTime > 0 ? Math.clamp((entity.hurtTime - partial) / 10, 0f, 1f) : 0;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }

    /** See-through, and not drawn at all when not seen. */
    @Override
    protected RenderType getRenderType(State state, boolean bodyVisible, boolean forceTransparent, boolean glowing) {
        if (state.seen <= 0) return glowing ? RenderTypes.outline(TEXTURE) : null;
        return RenderTypes.entityTranslucent(TEXTURE);
    }

    @Override
    protected int getModelTint(State state) {
        return ARGB.white(GHOST * state.seen);
    }

    @Override
    protected boolean shouldRenderLayers(State state) {
        return state.seen > 0 && super.shouldRenderLayers(state);
    }

    @Override
    protected int getBlockLightLevel(SoulwickEntity entity, BlockPos pos) {
        return Math.max(super.getBlockLightLevel(entity, pos), LANTERN_LIGHT);
    }

    /** Its arms and its cloak go well outside its hitbox, which is only a lantern's while it comes out and goes back. */
    @Override
    protected AABB getBoundingBoxForCulling(SoulwickEntity entity, float partial) {
        return new AABB(entity.getX() - 1.5, entity.getY() - 1.5, entity.getZ() - 1.5, entity.getX() + 1.5, entity.getY() + 3.2, entity.getZ() + 1.5);
    }

    /** It doesn't tip over dead: its cloak drops round the lantern, and it fades. */
    @Override
    protected float getFlipDegrees() {
        return 0;
    }

    /** A ghost has no shadow. */
    @Override
    protected float getShadowRadius(State state) {
        return 0;
    }

    /** The lantern's glass and its light in the hood, at full brightness, as faint as the rest and as bright as it burns. */
    private static final class Glow extends RenderLayer<State, Model> {
        Glow(RenderLayerParent<State, Model> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.isInvisible || state.seen <= 0) return;
            collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucentEmissive(GLOW), LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, ARGB.white(state.seen * Model.burn(state)), null, state.outlineColor);
        }
    }

    static final class Model extends EntityModel<State> {
        private static final int SLASH_TICKS = SoulwickEntity.SLASH_TICKS, SLASH_HIT = SoulwickEntity.SLASH_HIT;
        /**
         * Above its feet: the bottom of its chest, where the body hangs from. Above that: the neck. The lantern's height,
         * its size in the hood, and its hook there above the neck.
         */
        private static final float CHEST = 17, NECK = 6, LAMP_HEIGHT = 9, LAMP_SMALL = 0.8f, HOOK = 8.3f;

        private final ModelPart all, body, chest, cape, cape1, mantle, hood, cowl, peak, peak1, hook, lamp, loop, links;
        private final ModelPart armRight, foreRight, handRight, armLeft, foreLeft, handLeft;
        private final ModelPart[] robes = new ModelPart[4], rags = new ModelPart[4];
        /** Its fingers and their last joints: the right hand's four, then the left's, the thumb last of each. */
        private final ModelPart[] fingers = new ModelPart[8], claws = new ModelPart[8];

        Model(ModelPart root) {
            super(root);
            all = root.getChild("all");
            body = all.getChild("body");
            chest = body.getChild("chest");
            cape = body.getChild("cape");
            cape1 = cape.getChild("cape_1");
            mantle = body.getChild("mantle");
            hood = body.getChild("hood");
            cowl = hood.getChild("cowl");
            peak = cowl.getChild("peak");
            peak1 = peak.getChild("peak_1");
            hook = hood.getChild("hook");
            lamp = hook.getChild("lamp");
            loop = lamp.getChild("loop");
            links = lamp.getChild("links");
            armRight = body.getChild("arm_r");
            foreRight = armRight.getChild("fore_r");
            handRight = foreRight.getChild("hand_r");
            armLeft = body.getChild("arm_l");
            foreLeft = armLeft.getChild("fore_l");
            handLeft = foreLeft.getChild("hand_l");
            for (int i = 0; i < 4; i++) {
                robes[i] = (i == 0 ? body : robes[i - 1]).getChild("robe_" + i);
                fingers[i] = handRight.getChild("finger_r" + i);
                fingers[4 + i] = handLeft.getChild("finger_l" + i);
                claws[i] = fingers[i].getChild("claw_r" + i);
                claws[4 + i] = fingers[4 + i].getChild("claw_l" + i);
            }
            for (int i = 0; i < 4; i++) rags[i] = robes[0].getChild("rag_" + i);
        }

        private static float rad(float degrees) {
            return degrees * Mth.DEG_TO_RAD;
        }

        private static float clamp(float t) {
            return clamp(t, 0, 1);
        }

        private static float clamp(float t, float from, float to) {
            return t < from ? from : t > to ? to : t;
        }

        static float ease(float t) {
            t = clamp(t);
            return t * t * (3 - 2 * t);
        }

        private static float lerp(float a, float b, float k) {
            return a + (b - a) * k;
        }

        /** Up to 1 and a little past it before it rests there: cloth thrown open. */
        private static float over(float t) {
            t = clamp(t);
            return ease(t) + Mth.sin(t * Mth.PI) * 0.16f * t;
        }

        /** 0 to 1 to 0: rises from a to b, holds, falls from c to d. */
        private static float swell(float t, float a, float b, float c, float d) {
            return ease((t - a) / (b - a)) * (1 - ease((t - c) / (d - c)));
        }

        /** One angle through the claw: from rest up as it rears, down as it cuts, and back. */
        private static float claw(float rear, float back, float rest, float up, float down, float cut) {
            return lerp(lerp(lerp(rest, up, rear), down, cut), rest, back);
        }

        private static void scale(ModelPart part, float g) {
            part.visible = g > 0.02f;
            part.xScale = part.yScale = part.zScale = g;
        }

        /** One arm: out is away from the body; side is -1 for its right. */
        private static void limb(ModelPart upper, ModelPart fore, ModelPart hand, int side, float armX, float out, float foreX, float handX, float size, float seat) {
            scale(upper, size);
            upper.x = side * 6 * seat;
            upper.y = 1.5f * seat - NECK;
            upper.xRot = rad(armX);
            upper.zRot = rad(-side * out);
            fore.xRot = rad(foreX);
            hand.xRot = rad(handX);
        }

        /** How bright its lantern burns, 0 to 1: it gutters a little always, flares as it strikes, and goes out as it dies. */
        static float burn(State s) {
            float t = s.ageInTicks / 20, gutter = 0.88f + Mth.sin(t * 7.3f) * 0.05f + Mth.sin(t * 11.9f + 1) * 0.05f;
            if (s.deathTime > 0) return Math.max(0, 1 - s.deathTime / 14) * (Mth.sin(s.deathTime * 2.1f) > -0.3f ? 1 : 0.35f);
            return clamp(gutter - s.hurt * 0.5f * Math.abs(Mth.sin(s.ageInTicks * 1.9f)) + (s.slash >= 0 ? 0.12f : 0));
        }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            float t = s.ageInTicks / 20;
            // ---- how far out of the lantern each piece is: 0 none of it, 1 all of it ----
            float lift = 1, cowl = 1, robe = 1, arms = 1, unfurl = 1;
            // bow: its hooded head bent down; reach: its arms thrown up at the ceiling; pour: how far the robe is drawn out long and thin; pool: how far it spreads on the floor.
            float bow = 0, reach = 0, pour = 0, pool = 0, shake = 0, drop = 0;
            boolean hang = false;
            if (s.kind == SoulwickEntity.DRIFTING) {
                lift = cowl = robe = arms = unfurl = 0;
                drop = 1; hang = true;
            } else if (s.kind == SoulwickEntity.EMERGING) {
                // The lantern rattles; the hood opens out of it and lifts it off the floor, the robe pouring down under it; then the arms, and last the head comes up.
                float u = s.kindTime / SoulwickEntity.EMERGE_TICKS;
                shake = Mth.sin(s.kindTime * 2.6f) * 9 * swell(u, 0, 0.06f, 0.12f, 0.3f);
                cowl = over((u - 0.1f) / 0.32f);
                lift = over((u - 0.14f) / 0.5f);
                robe = ease((u - 0.18f) / 0.4f);
                arms = ease((u - 0.4f) / 0.22f);
                unfurl = over((u - 0.52f) / 0.44f);
                bow = swell(u, 0.12f, 0.35f, 0.62f, 0.96f);
                pour = swell(u, 0.2f, 0.4f, 0.55f, 0.9f);
                drop = Math.max(0, 1 - s.kindTime);
            } else if (s.kind == SoulwickEntity.RISING) {
                // It gathers itself and throws its arms up; the lantern goes and drags the cloak up after it, thinner and thinner, into itself.
                float u = s.kindTime / SoulwickEntity.RISE_TICKS;
                reach = swell(u, 0, 0.26f, 0.5f, 0.66f);
                arms = 1 - ease((u - 0.44f) / 0.24f);
                robe = 1 - ease((u - 0.5f) / 0.42f);
                cowl = 1 - ease((u - 0.62f) / 0.32f);
                lift = 1 - ease((u - 0.3f) / 0.66f);
                pour = swell(u, 0.16f, 0.5f, 0.95f, 1.2f);
                hang = u > 0.94f;
                drop = ease((u - 0.85f) / 0.13f);
            } else if (s.kind == SoulwickEntity.SETTLING) {
                // Its arms fold in and its head goes down; it sinks, the robe spreading on the floor, and the last of it is drawn in under the lantern.
                float u = s.kindTime / SoulwickEntity.SETTLE_TICKS;
                unfurl = 1 - ease(u / 0.36f);
                arms = 1 - ease((u - 0.3f) / 0.28f);
                lift = 1 - ease((u - 0.12f) / 0.72f);
                robe = 1 - ease((u - 0.62f) / 0.3f);
                cowl = 1 - ease((u - 0.68f) / 0.31f);
                bow = swell(u, 0, 0.36f, 0.6f, 0.9f);
                pool = swell(u, 0.18f, 0.56f, 0.7f, 0.94f);
            }
            float live = Math.min(lift, 1) * Math.min(robe, 1) * (s.deathTime > 0 ? Math.max(0, 1 - s.deathTime / 4) : 1);

            // ---- hovering ----
            float walk = Math.min(1, s.walkAnimationSpeed * 2.2f) * live, aggro = s.aggro * live;
            // Two slow waves out of step, so it never quite repeats.
            float waft = (Mth.sin(t * 1.7f) * 0.9f + Mth.sin(t * 0.73f + 1) * 0.5f) * live, breath = Mth.sin(t * 1.7f - 0.7f) * live;
            float sway = Mth.sin(t * 0.9f) * live, glide = Mth.sin(s.walkAnimationPos * 0.35f) * walk;
            float hover = 1.2f * live + waft, lean = 5 + walk * 13 + aggro * 7 + breath * 1.2f, roll = sway * 1.5f + glide * 3.5f, twist = glide * 4, ahead = 0;
            float headX = -5 + s.xRot * 0.7f - walk * 9 - aggro * 5 + breath * 1.5f, headY = clamp(s.yRot, -55, 55);
            // Now and then its head tips slowly to one side and back, as if listening.
            float headZ = sway * 2 + Mth.sin(t * 0.31f) * 13 * ease(Math.abs(Mth.sin(t * 0.31f)) * 2.6f - 1.4f) * (1 - aggro) * live - glide * 3;

            // ---- the arms: carried bent in front of it, hands hanging; hunting, they come up and reach. Degrees, forward negative, for the right (R) and the left (L). ----
            float wave = Mth.sin(t * 1.7f - 1.2f) * live, waveL = Mth.sin(t * 1.7f - 1.9f) * live;
            float armR = -14 + wave * 3 + walk * 18 * (1 - aggro) - aggro * 62 + glide * 7, armL = -14 + waveL * 3 + walk * 18 * (1 - aggro) - aggro * 52 - glide * 7;
            float outR = 9 + breath * 2 + aggro * 5, outL = 9 + breath * 2 + aggro * 5;
            float foreR = -58 + wave * 5 + walk * 26 * (1 - aggro) + aggro * 28, foreL = -58 + waveL * 5 + walk * 26 * (1 - aggro) + aggro * 16;
            float handR = 46 - wave * 7 - walk * 20 * (1 - aggro) - aggro * 62, handL = 46 - waveL * 7 - walk * 20 * (1 - aggro) - aggro * 62;
            // How far the fingers are hooked in towards the palm (degrees a joint), and spread.
            float curl = 20 + aggro * 12, splay = 5 + aggro * 9;

            // ---- the robe: how far it trails (degrees a length), and how hard the ripple runs down it ----
            float trail = walk * 14 + aggro * 2, ripple = 3.5f + walk * 3, whip = 0, flare = 0;

            // ---- the claw: it rears up with both arms wide, holds a moment, and tears down and across, the right a moment before the left ----
            if (s.slash >= 0) {
                float q = s.slash, rear = ease(q / (SLASH_HIT - 2)), back = ease((q - SLASH_HIT - 2) / (SLASH_TICKS - SLASH_HIT - 2));
                float cutR = ease((q - SLASH_HIT + 2) / 2.4f), cutL = ease((q - SLASH_HIT + 1.2f) / 2.4f), cut = (cutR + cutL) / 2;
                armR = claw(rear, back, armR, -158, -34, cutR); armL = claw(rear, back, armL, -158, -40, cutL);
                // (Over its head, a negative angle is the one that leans outwards.)
                outR = claw(rear, back, outR, -36, -26, cutR); outL = claw(rear, back, outL, -36, -26, cutL);
                foreR = claw(rear, back, foreR, -48, -14, cutR); foreL = claw(rear, back, foreL, -48, -14, cutL);
                handR = claw(rear, back, handR, -38, 12, cutR); handL = claw(rear, back, handL, -38, 12, cutL);
                curl = claw(rear, back, curl, 16, 30, cut); splay = claw(rear, back, splay, 20, 6, cut);
                lean = claw(rear, back, lean, -13, 27, cut); headX = claw(rear, back, headX, 12, -20, cut); headZ *= 1 - rear;
                hover = claw(rear, back, hover, hover + 3, hover - 1.5f, cut); ahead = claw(rear, back, 0, -2, 5, cut);
                twist = claw(rear, back, twist, 0, 0, cut) + 11 * Mth.sin(clamp((q - SLASH_HIT + 2) / 4) * Mth.PI);
                // The robe swings forward under it as it rears, and is flung out behind by the lunge.
                trail = claw(rear, back, trail, -7, 15, ease((q - SLASH_HIT + 1) / 3)); whip = 7 * Mth.sin((q - SLASH_HIT) * 0.9f) * back * (1 - back) * 4;
            }
            // ---- hit: thrown back, arms flung open ----
            if (s.hurt > 0) {
                float h = s.hurt * s.hurt * live;
                lean -= 20 * h; headX -= 16 * h; headZ += 12 * h; ahead -= 2.5f * h;
                outR += 24 * h; outL += 24 * h; foreR += 22 * h; foreL += 22 * h; splay += 12 * h; trail -= 9 * h; flare += 0.12f * h;
            }

            // ---- coming out, going back in ----
            float fold = 1 - unfurl;
            // Tucked: arms crossed over its chest, elbows shut, fingers closed.
            armR = lerp(armR, -26, fold); armL = lerp(armL, -20, fold); foreR = lerp(foreR, -98, fold); foreL = lerp(foreL, -104, fold);
            outR = lerp(outR, -24, fold); outL = lerp(outL, -24, fold); handR = lerp(handR, 40, fold); handL = lerp(handL, 40, fold); curl = lerp(curl, 55, clamp(fold));
            headX += 34 * bow; lean += 9 * bow;
            if (reach > 0) {
                armR = lerp(armR, -168, reach); armL = lerp(armL, -168, reach); foreR = lerp(foreR, -10, reach); foreL = lerp(foreL, -10, reach);
                outR = lerp(outR, -20, reach); outL = lerp(outL, -20, reach); handR = lerp(handR, -8, reach); handL = lerp(handL, -8, reach); splay += 10 * reach; curl *= 1 - reach;
                headX = lerp(headX, -30, reach); lean = lerp(lean, -4, reach);
            }
            float dead = 0, fall = 0;
            if (s.deathTime > 0) {
                // It throws its head back and its arms wide; then nothing holds the cloak up any more, and it drops round the lantern.
                float q = s.deathTime, gasp = swell(q, 0, 4, 6, 12);
                dead = ease(q / 4); fall = clamp((q - 5) / 9); fall *= fall;
                lean = lerp(lean, -14 * gasp + 4 * fall, dead); headX = lerp(headX, -26 * gasp + 38 * fall, dead); headZ = lerp(headZ, 9 * fall, dead);
                armR = lerp(armR, -70 * gasp - 10 - 62 * fall, dead); armL = lerp(armL, -64 * gasp - 10 - 66 * fall, dead); outR = lerp(outR, 62 * gasp + 26 * fall, dead); outL = lerp(outL, 62 * gasp + 26 * fall, dead);
                foreR = lerp(foreR, -20, dead); foreL = lerp(foreL, -20, dead); handR = lerp(handR, -20 * gasp + 30 * fall, dead); handL = lerp(handL, -20 * gasp + 30 * fall, dead);
                curl = lerp(curl, 8, dead); splay = lerp(splay, 16 * gasp + 4, dead); hover += 2.5f * gasp * (1 - fall); pool = fall; trail *= 1 - dead;
            }
            // Nothing may be turned while only the lantern is left: it stands straight, as the block does.
            float turned = Math.min(1, Math.min(lift, cowl) * 3);
            lean *= turned; roll *= turned; twist *= turned; headX *= turned; headY *= turned; headZ *= turned;

            // ---- the figure: its body hangs at its chest's height, or low enough that the lantern in its hood stands on the floor ----
            float high = lerp(lerp(-NECK, CHEST, lift), 4, fall) + hover;
            // No robe below the floor: there is none until there is room under the neck for it.
            if (s.kind != SoulwickEntity.RISING) robe *= ease((high + NECK - 1) / 7);
            float lampOff = lerp(0, LAMP_HEIGHT * LAMP_SMALL - HOOK, Math.min(1, lift)) + drop;
            all.x = 0; all.y = 24; all.z = 0;
            body.y = -high; body.z = -ahead;
            body.xRot = rad(lean); body.yRot = rad(twist); body.zRot = rad(roll);
            // Every piece grows from the neck, so the hood never parts from the rest.
            scale(chest, robe); chest.y = -NECK * (1 - robe);
            // ---- the hood, and the lantern swinging from its hook a little behind every move ----
            hood.xRot = rad(headX - lean * 0.6f); hood.yRot = rad(headY); hood.zRot = rad(headZ);
            scale(this.cowl, lerp(0.3f, 1, cowl)); this.cowl.visible = cowl > 0.15f;
            peak.xRot = rad(-6 + breath * 3 + walk * 14 + bow * 22 + trail * 0.6f + whip); peak.yRot = rad(-headY * 0.15f - glide * 5);
            peak1.xRot = rad(-10 + Mth.sin(t * 1.7f - 1.6f) * 5 * live + walk * 22 + bow * 26 + trail + whip * 1.5f); peak1.yRot = rad(-headY * 0.2f - glide * 8);
            float lampSize = lerp(1, LAMP_SMALL, Math.min(1, lift));
            hook.y = -(LAMP_HEIGHT * lampSize + lampOff); hook.z = -0.6f * Math.min(1, lift);
            hook.xRot = rad((-headX * 0.35f - lean * 0.25f + Mth.sin(t * 2.3f) * 3 * live + trail * 0.35f + whip) * turned);
            hook.zRot = rad((-headZ * 0.8f - roll + Mth.sin(t * 1.9f + 0.6f) * 3.5f * live - glide * 6) * turned + shake);
            lamp.y = LAMP_HEIGHT * lampSize;
            lamp.xScale = lamp.yScale = lamp.zScale = lampSize;
            loop.yRot = links.yRot = rad(45);
            // The handle goes as the lantern is taken up into the hood, which has no room for it.
            scale(loop, hang ? 0 : 1 - Math.min(1, lift * 2)); links.visible = hang;

            // ---- the robe: four lengths, each a beat behind the one above. It is only as long as there is room under it, unless it is being drawn up. ----
            float seat = -NECK + 5 * robe, room = s.kind == SoulwickEntity.RISING ? 1 : clamp((high - seat - 0.6f) / (CHEST + 0.4f), 0.05f, 1.3f), wide = (1 + 0.22f * pool + flare) * (1 - 0.3f * pour);
            float length = Math.min(room, 1.25f) * (s.kind == SoulwickEntity.RISING ? 1 + 0.3f * pour : 1);
            robes[0].visible = robe > 0.02f;
            robes[0].xScale = robes[0].zScale = Math.max(0.02f, robe * wide); robes[0].yScale = Math.max(0.02f, Math.min(1, robe * 1.4f) * length);
            robes[0].y = seat;
            // Upright under a leaning body, but for what trails.
            robes[0].xRot = rad((-lean * 0.75f + trail * 0.5f + Mth.sin(t * 1.7f) * ripple * 0.3f * live) * (1 - pool)); robes[0].zRot = rad(-roll * 0.6f + Mth.sin(t * 1.1f) * 1.5f * live);
            for (int i = 1; i < 4; i++) {
                ModelPart r = robes[i];
                float late = i * 0.85f;
                r.xRot = rad((trail + whip + Mth.sin(t * 2.1f - late) * ripple * live) * (1 - pool));
                r.zRot = rad((Mth.sin(t * 1.4f - late) * ripple * 0.9f * live - Mth.sin(s.walkAnimationPos * 0.35f - late) * 5 * walk) * (1 - pool));
            }
            for (int i = 0; i < 4; i++) {
                // The rags hang off the corners: two in front, two behind, each to its own time.
                ModelPart r = rags[i];
                float front = i < 2 ? -1 : 1;
                r.xRot = rad(front * 5 + trail * 1.2f + whip + front * 20 * pool + Mth.sin(t * 2.4f - i * 1.7f) * (4 + walk * 4) * live);
                r.yScale = 1 - 0.7f * pool;
                r.zRot = rad((i % 2 == 0 ? 1 : -1) * (4 + 12 * pool) + Mth.sin(t * 1.8f - i * 2.1f) * 4 * live);
            }
            // ---- the mantle breathes; the cape hangs down its back, and lifts as it goes ----
            scale(mantle, robe);
            mantle.yScale *= 1 + breath * 0.03f; mantle.xRot = rad(-lean * 0.15f);
            scale(cape, robe);
            cape.y = robe - NECK; cape.z = 4.2f * robe;
            cape.xRot = rad(5 - lean * 0.5f + walk * 9 + trail * 0.35f + whip + pool * 22 + Mth.sin(t * 1.7f - 0.8f) * 2.5f * live);
            cape1.xRot = rad(-2 + walk * 5 + trail * 0.5f + whip * 1.4f + pool * 30 + Mth.sin(t * 1.7f - 1.7f) * (4 + walk * 5) * live);
            cape1.zRot = rad(-glide * 5 + Mth.sin(t * 1.1f - 1) * 2 * live);

            // ---- arms and fingers ----
            limb(armRight, foreRight, handRight, -1, armR - lean * 0.5f, outR, foreR, handR, arms, robe);
            limb(armLeft, foreLeft, handLeft, 1, armL - lean * 0.5f, outL, foreL, handL, arms, robe);
            for (int side = 0; side < 2; side++) for (int i = 0; i < 4; i++) {
                boolean thumb = i == 3;
                // They stir one after another, always.
                float stir = Mth.sin(t * 2.6f - i * 0.8f - side * 1.3f) * (6 + aggro * 5) * live;
                fingers[side * 4 + i].xRot = rad(thumb ? 28 : curl * 0.6f + stir);
                fingers[side * 4 + i].zRot = rad(thumb ? (side == 0 ? -30 : 30) : (1 - i) * splay);
                claws[side * 4 + i].xRot = rad(thumb ? 14 : curl * 1.3f + stir * 0.8f);
            }
        }
    }
}
