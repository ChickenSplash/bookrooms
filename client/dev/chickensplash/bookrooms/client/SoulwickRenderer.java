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

/**
 * Draws the Soulwick: a hooded wraith in a ragged cloak with a soul lantern for a face (the mod's model,
 * assets/bookrooms/entity_models/soulwick.json, see {@link ModelFile}; tools/soulwick.py writes it and paints it).
 *
 * <p>A ghost: it is drawn see-through, faintly, and only to a player within {@link SoulwickEntity#VISIBLE_RANGE}
 * blocks of it, fading in over the last {@link SoulwickEntity#FADE_FROM}; further off, nothing of it is drawn, its
 * shadow neither. The lantern's glass glows (soulwick_glow.png) as faintly as the rest is seen.
 *
 * <p>Coming out of its lantern, the lantern stands on the floor at full size and rises into the hood, shrinking,
 * as the cloak grows up round it; rising back or folding down, the other way round, so what is left at the end is
 * a lantern the size of the block it turns into.
 */
public final class SoulwickRenderer extends MobRenderer<SoulwickEntity, SoulwickRenderer.State, SoulwickRenderer.Model> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Bookrooms.ID, "textures/entity/soulwick.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(Bookrooms.ID, "textures/entity/soulwick_glow.png");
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
        /** 0 a lantern to 1 all out; what it is doing and for how long; into its claw, 0 to 1, or -1. */
        float out = 1;
        byte kind;
        float kindAge, slash = -1;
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
        state.seen = seen * (1 - Math.min(1, state.deathTime / 20f));
        state.kind = entity.kind();
        state.kindAge = entity.kindAge + partial;
        state.slash = entity.slashTicks >= 0 ? (entity.slashTicks + partial) / SoulwickEntity.SLASH_TICKS : -1;
        state.out = switch (state.kind) {
            case SoulwickEntity.DRIFTING -> 0;
            case SoulwickEntity.EMERGING -> Math.min(1, state.kindAge / SoulwickEntity.EMERGE_TICKS);
            case SoulwickEntity.RISING -> 1 - Math.min(1, state.kindAge / SoulwickEntity.RISE_TICKS);
            case SoulwickEntity.SETTLING -> 1 - Math.min(1, state.kindAge / SoulwickEntity.SETTLE_TICKS);
            default -> 1;
        };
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

    /** It doesn't tip over dead: it fades. */
    @Override
    protected float getFlipDegrees() {
        return 0;
    }

    /** A ghost has no shadow. */
    @Override
    protected float getShadowRadius(State state) {
        return 0;
    }

    /** The lantern's glass, at full brightness, as faint as the rest. */
    private static final class Glow extends RenderLayer<State, Model> {
        Glow(RenderLayerParent<State, Model> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.isInvisible || state.seen <= 0) return;
            collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucentEmissive(GLOW), LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, ARGB.white(state.seen), null, state.outlineColor);
        }
    }

    static final class Model extends EntityModel<State> {
        /** Where its lantern sits in its hood (pixels, from its feet; y down), and how big it is there. */
        private static final float LAMP_Y = -24, LAMP_Z = -1, LAMP_SMALL = 0.62f;
        private final ModelPart body, robe, torso, hood, armL, armR, handL, handR, lamp;

        Model(ModelPart root) {
            super(root);
            ModelPart all = root.getChild("all");
            body = all.getChild("body");
            robe = body.getChild("robe");
            torso = body.getChild("torso");
            hood = torso.getChild("hood");
            armL = torso.getChild("arm_l");
            armR = torso.getChild("arm_r");
            handL = armL.getChild("hand_l");
            handR = armR.getChild("hand_r");
            lamp = all.getChild("lamp");
        }

        private static float rad(float degrees) {
            return degrees * Mth.DEG_TO_RAD;
        }

        @Override
        public void setupAnim(State state) {
            super.setupAnim(state);
            float t = state.ageInTicks / 20f, out = state.out;
            float walk = Math.min(1, state.walkAnimationSpeed * 1.5f), swing = Mth.sin(state.walkAnimationPos * 0.4f);
            // It hovers: a slow bob, higher as it comes out.
            float bob = -(1.5f + Mth.sin(t * 1.5f)) * out;
            body.y = bob;
            body.xScale = body.yScale = body.zScale = Math.max(0.001f, out);
            body.visible = out > 0.02f;
            // Leaning into its way, the cloak trailing.
            robe.xRot = rad(Mth.sin(t * 1.5f) * 2 + walk * 12);
            robe.zRot = rad(Mth.sin(t * 0.9f) * 2 + swing * 3 * walk);
            torso.xRot = rad(6 + walk * 6);
            hood.yRot = rad(Math.clamp(state.yRot, -50f, 50f));
            hood.xRot = rad(-2 + Math.clamp(state.xRot, -30f, 30f) * 0.6f - walk * 6);
            float armSwing = Mth.sin(t * 1.5f);
            armL.xRot = rad(-8 + armSwing * 4 + walk * (10 - swing * 12));
            armR.xRot = rad(-8 + Mth.sin(t * 1.5f + 1) * 4 + walk * (10 + swing * 12));
            armL.zRot = rad(-5);
            armR.zRot = rad(5);
            handL.xRot = handR.xRot = rad(-10);
            if (state.slash >= 0) {
                // Both arms up behind its head, then down across in front: the claw lands a little under halfway.
                float s = state.slash, hit = (float) SoulwickEntity.SLASH_HIT / SoulwickEntity.SLASH_TICKS;
                float raise = s < hit * 0.6f ? s / (hit * 0.6f) : s < hit ? 1 - (s - hit * 0.6f) / (hit * 0.4f) * 1.6f : -0.6f * (1 - (s - hit) / (1 - hit));
                armL.xRot = armR.xRot = rad(-20 - 150 * raise);
                armL.zRot = rad(-5 - 20 * Math.max(0, raise));
                armR.zRot = rad(5 + 20 * Math.max(0, raise));
                handL.xRot = handR.xRot = rad(-30);
                torso.xRot = rad(6 - 10 * raise);
            }
            // The lantern: on the floor at a block's size, up into the hood as the cloak comes out (turning with its head there).
            float size = Mth.lerp(out, 1, LAMP_SMALL);
            lamp.xScale = lamp.yScale = lamp.zScale = size;
            lamp.x = 0;
            lamp.y = Mth.lerp(out, 0, LAMP_Y + bob);
            lamp.z = Mth.lerp(out, 0, LAMP_Z);
            lamp.yRot = hood.yRot * out;
        }
    }
}
