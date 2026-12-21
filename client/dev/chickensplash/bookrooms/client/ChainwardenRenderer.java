package dev.chickensplash.bookrooms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.lantern.ChainwardenEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the Chainwarden: an iron cage on two legs round a lantern, a helm, and a fist on a chain for each arm.
 * Its boxes are in assets/bookrooms/entity_models/chainwarden.json (see {@link ModelFile}), written with its
 * texture by tools/chainwarden.py. The lantern in its chest is the game's own lantern block, drawn where the
 * model's "lamp" part is, at full brightness, so asleep, falling and back in the ceiling it is the lantern
 * exactly; the eyes in its helm are drawn again at full brightness too (chainwarden_glow.png).
 *
 * <p>Everything it does is posed in {@link Model#setupAnim}: unfolding out of the lantern and back into it,
 * the slam, the chain thrown at prey and at the ceiling. design/chainwarden.html plays the same poses from
 * the same file with a timeline, and its movement is written there line for line as here: change one, change
 * the other. Angles are the game's own, lengths are pixels, times are ticks.
 */
public final class ChainwardenRenderer extends MobRenderer<ChainwardenEntity, ChainwardenRenderer.State, ChainwardenRenderer.Model> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Bookrooms.ID, "textures/entity/chainwarden.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(Bookrooms.ID, "textures/entity/chainwarden_glow.png");
    private static final BlockState STANDING = Blocks.LANTERN.defaultBlockState(), HANGING = STANDING.setValue(LanternBlock.HANGING, true);
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
    /** Its shadow: its own, and a lantern's. */
    private static final float SHADOW = 0.9f, LANTERN_SHADOW = 0.2f;

    private final BlockModelResolver blocks;

    public ChainwardenRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(ModelFile.load(context, "chainwarden").bakeRoot()), SHADOW);
        //? if >1.21.1
        blocks = context.getBlockModelResolver();
        //? else
        //blocks = new BlockModelResolver();
        addLayer(new Lamp(this));
        addLayer(new Glow(this));
    }

    /** What the model needs to know about one Chainwarden for one frame. */
    public static final class State extends LivingEntityRenderState {
        byte kind;
        /** Ticks into what it is doing, into the slam and into the chain pull (-1 for none). */
        float kindTime, slam = -1, pull = -1;
        /** What it pulls, from its feet, in the model's space; and the ceiling it hauls itself up to, pixels above its feet. */
        float pullX, pullY, pullZ, anchor;
        final BlockModelRenderState standing = new BlockModelRenderState(), hanging = new BlockModelRenderState();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ChainwardenEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        state.kind = entity.kind();
        state.kindTime = entity.kindAge + partial;
        state.slam = entity.slamTicks >= 0 ? entity.slamTicks + partial : -1;
        state.pull = entity.pullTicks >= 0 ? entity.pullTicks + partial : -1;
        state.anchor = entity.anchor() * 16;
        if (state.pull >= 0) {
            // Into the model's space: the game turns the model by 180 less the body's yaw and flips x and y.
            Vec3 to = entity.pullPoint(partial).subtract(entity.getPosition(partial));
            float turn = (180 - state.bodyRot) * Mth.DEG_TO_RAD, cos = Mth.cos(turn), sin = Mth.sin(turn);
            state.pullX = (float) -(to.x * cos - to.z * sin) * 16;
            state.pullY = (float) -to.y * 16;
            state.pullZ = (float) (to.x * sin + to.z * cos) * 16;
        }
        blocks.update(state.standing, STANDING, DISPLAY);
        blocks.update(state.hanging, HANGING, DISPLAY);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }

    /** A lantern's shadow while it is one. */
    @Override
    protected float getShadowRadius(State state) {
        float full = switch (state.kind) {
            case ChainwardenEntity.FALLING -> 0;
            case ChainwardenEntity.UNFOLDING -> state.kindTime / ChainwardenEntity.UNFOLD_TICKS;
            case ChainwardenEntity.HAULING -> 1 - state.kindTime / ChainwardenEntity.HAUL_TICKS;
            case ChainwardenEntity.SETTLING -> 1 - state.kindTime / ChainwardenEntity.SETTLE_TICKS;
            default -> 1;
        };
        return Mth.lerp(Math.clamp(full, 0f, 1f), LANTERN_SHADOW, SHADOW);
    }

    /** It is drawn well outside its hitbox: its fists, the chain to its prey, and all of it when it hauls itself up from a lantern-sized one. */
    @Override
    protected AABB getBoundingBoxForCulling(ChainwardenEntity entity, float partial) {
        // A thrown fist goes as far as what it is thrown at.
        double side = entity.pullTicks >= 0 ? Math.max(6, entity.pullPoint(partial).distanceTo(entity.position()) + 1.5) : 2.5, top = Math.max(3.5, entity.anchor() + 0.5);
        return new AABB(entity.getX() - side, entity.getY() - 0.5, entity.getZ() - side, entity.getX() + side, entity.getY() + top, entity.getZ() + side);
    }

    /** The lantern in its chest: the game's lantern block, where the model's lamp is, lit from inside. */
    private static final class Lamp extends RenderLayer<State, Model> {
        Lamp(RenderLayerParent<State, Model> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.isInvisible) return;
            Model model = getParentModel();
            pose.pushPose();
            model.all.translateAndRotate(pose);
            model.body.translateAndRotate(pose);
            model.lamp.translateAndRotate(pose);
            // From the model's space (y down) to a block's (y up, its corner at the origin); a lantern that hangs sits a pixel up in its block.
            pose.scale(-1, -1, 1);
            pose.translate(-0.5f, model.hangs ? -1 / 16f : 0, -0.5f);
            (model.hangs ? state.hanging : state.standing).submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
            pose.popPose();
        }
    }

    /** Its eyes, lit by the lantern: the model again from a texture that is clear everywhere else, at full brightness. */
    private static final class Glow extends RenderLayer<State, Model> {
        Glow(RenderLayerParent<State, Model> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.isInvisible) return;
            coloredCutoutModelCopyLayerRender(getParentModel(), GLOW, pose, collector, LightCoordsUtil.FULL_BRIGHT, state, 0xFFFFFFFF, 1);
        }
    }

    static final class Model extends EntityModel<State> {
        // ---- the model's measures, as tools/chainwarden.py builds it (pixels) ----
        /**
         * A piece of chain (a quarter of a block of the game's chain, whose pixels the pieces carry in turn), how many
         * the right arm has to pay out and the left has, and the length an arm hangs at.
         */
        private static final int SEGMENT = 4, SEGMENTS_R = 128, SEGMENTS_L = 5, CHAIN = 18;
        /** Leg length (the height of its hips), a fist, half a shoulder plate. */
        private static final float LEG = 16, FIST = 7, PAULDRON = 3;
        /** Above its hips: the lantern's underside and the shoulders; how far out the shoulders are; the lantern's size in its chest and its height. */
        private static final float LAMP_SEAT = 6, SHOULDER_Y = 15, SHOULDER_X = 13, LAMP_BIG = 1.3f, LAMP_HEIGHT = 9;
        /** A hanging lantern's underside is this far under the ceiling. */
        private static final float HANG_DROP = 15;
        /** Folded, the cage is this much of its size (and so inside the lantern); a lantern hangs by a link of chain this long. */
        private static final float SHELL_FOLDED = 0.26f, LINK = 6;

        private static final byte FALLING = ChainwardenEntity.FALLING, UNFOLDING = ChainwardenEntity.UNFOLDING, THROWING = ChainwardenEntity.THROWING,
            HAULING = ChainwardenEntity.HAULING, SETTLING = ChainwardenEntity.SETTLING;
        private static final int UNFOLD_TICKS = ChainwardenEntity.UNFOLD_TICKS, HAUL_TICKS = ChainwardenEntity.HAUL_TICKS, SETTLE_TICKS = ChainwardenEntity.SETTLE_TICKS,
            SLAM_TICKS = ChainwardenEntity.SLAM_TICKS, SLAM_HIT = ChainwardenEntity.SLAM_HIT, PULL_TICKS = ChainwardenEntity.PULL_TICKS,
            PULL_HIT = ChainwardenEntity.PULL_HIT, PULL_DRAG_END = ChainwardenEntity.PULL_DRAG_END;

        final ModelPart all, body, lamp;
        /** Whether the lantern is drawn as one that hangs (set by setupAnim, for the layer that draws it). */
        boolean hangs;
        private final ModelPart legR, legL, shell, head, armR, armL, pauldronR, pauldronL, chainR, chainL, fistR, fistL;
        private final ModelPart[] segR = new ModelPart[SEGMENTS_R], segL = new ModelPart[SEGMENTS_L];
        /** What aim and unturn last worked out. */
        private float outX, outY, outZ;

        Model(ModelPart root) {
            super(root);
            all = root.getChild("all");
            legR = all.getChild("leg_r");
            legL = all.getChild("leg_l");
            body = all.getChild("body");
            lamp = body.getChild("lamp");
            shell = body.getChild("shell");
            head = body.getChild("head");
            armR = body.getChild("arm_r");
            armL = body.getChild("arm_l");
            pauldronR = armR.getChild("pauldron_r");
            pauldronL = armL.getChild("pauldron_l");
            chainR = armR.getChild("chain_r");
            chainL = armL.getChild("chain_l");
            fistR = chainR.getChild("fist_r");
            fistL = chainL.getChild("fist_l");
            for (int i = 0; i < SEGMENTS_R; i++) segR[i] = chainR.getChild("seg_r" + i);
            for (int i = 0; i < SEGMENTS_L; i++) segL[i] = chainL.getChild("seg_l" + i);
        }

        private static float clamp(float t) {
            return t < 0 ? 0 : t > 1 ? 1 : t;
        }

        private static float ease(float t) {
            t = clamp(t);
            return t * t * (3 - 2 * t);
        }

        private static float rad(float degrees) {
            return degrees * Mth.DEG_TO_RAD;
        }

        private static float lerp(float a, float b, float k) {
            return a + (b - a) * k;
        }

        /** Points a part that hangs down (+y) at a point given from its own pivot: its xRot (outX), its yRot (outY) and how far away the point is (outZ). */
        private void aim(float tx, float ty, float tz) {
            float len = Math.max(0.001f, Mth.sqrt(tx * tx + ty * ty + tz * tz));
            outX = -(float) Math.acos(Math.clamp(ty / len, -1f, 1f));
            outY = Mth.sqrt(tx * tx + tz * tz) < 0.01f ? 0 : (float) Mth.atan2(-tx, -tz);
            outZ = len;
        }

        /** A point given from a part's pivot, as that part sees it once turned (its zRot, yRot and xRot undone in turn). */
        private void unturn(float x, float y, float z, float xRot, float yRot, float zRot) {
            float c = Mth.cos(zRot), n = Mth.sin(zRot);
            float x1 = c * x + n * y, y1 = -n * x + c * y;
            c = Mth.cos(yRot);
            n = Mth.sin(yRot);
            float x2 = c * x1 - n * z, z2 = n * x1 + c * z;
            c = Mth.cos(xRot);
            n = Mth.sin(xRot);
            outX = x2;
            outY = c * y1 + n * z2;
            outZ = -n * y1 + c * z2;
        }

        private static void scale(ModelPart part, float g) {
            part.visible = g > 0.02f;
            part.xScale = part.yScale = part.zScale = g;
        }

        /** A chain so long: whole pieces back from the fist, and at the shoulder one drawn short. The sheets are turned as the game's chains are. */
        private static void chain(ModelPart[] segs, ModelPart fist, float length, float fistSize) {
            int whole = Mth.floor(length / SEGMENT + 0.0001f);
            float rest = length - whole * SEGMENT;
            for (int i = 0; i < segs.length; i++) {
                ModelPart seg = segs[i];
                seg.yRot = rad(45);
                if (i < whole) {
                    seg.visible = true;
                    seg.y = length - (i + 1) * SEGMENT;
                    seg.yScale = 1;
                } else if (i == whole && rest > 0.2f) {
                    seg.visible = true;
                    seg.y = 0;
                    seg.yScale = rest / SEGMENT;
                } else {
                    seg.visible = false;
                }
            }
            fist.y = length;
            scale(fist, fistSize);
        }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            float t = s.ageInTicks / 20f, breath = Mth.sin(t * 1.8f);
            // ---- how far unfolded: 0 the lantern alone, 1 the whole Chainwarden ----
            float k = 1, hop = 0, dip = 0, haul = 0, drop = 0;
            if (s.kind == FALLING) {
                k = 0;
                drop = 1;
            } else if (s.kind == UNFOLDING) {
                float u = s.kindTime;
                k = ease((u - 8) / 26);
                // It lands with two bounces before anything moves, and sinks a little on its new legs at the end.
                hop = u < 5 ? Mth.sin(u / 5 * Mth.PI) * 2.5f : u < 8 ? Mth.sin((u - 5) / 3 * Mth.PI) * 0.8f : 0;
                dip = u > 33 ? Mth.sin(clamp((u - 33) / 7) * Mth.PI) * 1.5f : 0;
                drop = Math.max(0, 1 - u);
            } else if (s.kind == SETTLING) {
                k = 1 - ease(s.kindTime / (SETTLE_TICKS - 4));
            } else if (s.kind == HAULING) {
                haul = clamp(s.kindTime / HAUL_TICKS);
                k = 1 - ease((haul - 0.12f) / 0.8f);
            }
            // A lantern again, hanging: it is drawn as one that hangs (a link of chain on top, not a handle).
            boolean hang = s.kind == FALLING || s.kind == HAULING && k < 0.04f;
            // The parts come out of the lantern in turn: the cage from inside it, shoulders, head, fists and chain, and last the legs, which stand it up.
            float seat = ease(k * 2.4f), gShell = k > 0 ? lerp(SHELL_FOLDED, 1, seat) : 0;
            float gArm = ease(k * 2.4f - 0.5f), gHead = ease(k * 2.4f - 0.7f) + Mth.sin(clamp(k * 2.4f - 0.7f) * Mth.PI) * 0.12f;
            float gFist = ease(k * 2.4f - 0.9f), paid = ease(k * 2.4f - 1.0f), gLeg = ease(k * 2.2f - 1.1f);
            float hip = LEG * gLeg - dip, lampScale = lerp(1, LAMP_BIG, seat), lampOff = LAMP_SEAT * seat + hop + drop;

            // ---- standing and walking ----
            float walk = Math.min(1, s.walkAnimationSpeed * 2.2f) * k, phase = s.walkAnimationPos * 0.6f;
            float stride = Mth.sin(phase) * walk, bob = Math.abs(Mth.cos(phase)) * 1.2f * walk;
            float bodyX = (2 + breath * 0.8f + walk * 3) * k, bodyY = 0, bodyZ = stride * 3;
            float headX = (s.xRot - breath * 0.8f) * k, headY = Math.clamp(s.yRot, -60f, 60f) * k;
            float legRX = stride * 24, legLX = -stride * 24;
            // Each arm is a chain: where it swings from the shoulder (degrees from straight down, forward negative), how far the
            // chain bends from that as it lags behind, and how far it leans out sideways.
            float swingR = (Mth.sin(t * 1.8f + 0.5f) * 3 - stride * 18) * k, swingL = (Mth.sin(t * 1.8f + 0.9f) * 3 + stride * 18) * k;
            float bendR = Mth.sin(phase - 0.9f) * 10 * walk, bendL = -Mth.sin(phase - 0.9f) * 10 * walk;
            float spread = (4 + breath) * k, lengthR = CHAIN * paid;
            float lengthL = CHAIN * paid;

            // ---- the slam: both fists up over its head, held a beat, down on what it fights, and back ----
            if (s.slam >= 0) {
                float q = s.slam, r = ease(q / SLAM_HIT), st = ease((q - SLAM_HIT) / 2), c = ease((q - 12) / (SLAM_TICKS - 12));
                float a = q < SLAM_HIT ? -165 * r : q < SLAM_HIT + 2 ? lerp(-165, -38, st) : lerp(-38, 0, c);
                float bend = q < SLAM_HIT ? 30 * Mth.sin(r * Mth.PI) : q < SLAM_HIT + 2 ? -32 * Mth.sin(st * Mth.PI) : 9 * Mth.sin((q - 10) * 1.3f) * (float) Math.exp(-(q - 10) * 0.35f);
                swingR = swingL = a;
                bendR = bendL = bend;
                spread = 6;
                bodyX = q < SLAM_HIT ? lerp(2, -9, r) : q < SLAM_HIT + 2 ? lerp(-9, 17, st) : lerp(17, 2, c);
                headX += q < SLAM_HIT ? -12 * r : q < SLAM_HIT + 2 ? lerp(-12, 10, st) : lerp(10, 0, c);
            }
            // ---- the chain pull: it turns its right shoulder to what it pulls, and leans back as it drags ----
            float point = 0;
            if (s.pull >= 0) {
                float q = s.pull;
                point = ease(q / 6) * (1 - ease((q - 24) / (PULL_TICKS - 24)));
                bodyY = 10 * point;
                swingL = lerp(swingL, 14, point);
                if (q >= PULL_HIT && q < PULL_DRAG_END) bodyX = lerp(bodyX, -6, ease((q - PULL_HIT) / 3));
            }
            // ---- going back: it looks up and throws; then it hangs from the chain, legs dangling ----
            float raise = 0, up = 0;
            if (s.kind == THROWING) {
                raise = ease(s.kindTime / 8);
                headX = lerp(headX, -38, raise);
                headY *= 1 - raise;
                bodyX = lerp(bodyX, -5, raise);
            } else if (s.kind == HAULING) {
                // Its lantern's underside goes from its place in the chest to where a lantern hangs under that ceiling.
                up = lerp(LEG + LAMP_SEAT, s.anchor - HANG_DROP, ease(haul)) - (hip + lampOff);
                legRX = 6 + Mth.sin(t * 4) * 5;
                legLX = 6 - Mth.sin(t * 4) * 5;
                bodyX = 0;
                bodyZ = Mth.sin(t * 2.2f) * 2 * k;
                swingL = Mth.sin(t * 2.2f + 1) * 6;
                headX = -30 * k;
                headY = 0;
            }

            // ---- the whole figure, its legs and its body ----
            all.x = 0;
            all.y = 24 - bob - up;
            all.z = 0;
            legR.y = legL.y = -hip;
            scale(legR, gLeg);
            scale(legL, gLeg);
            legR.xRot = rad(legRX);
            legL.xRot = rad(legLX);
            body.y = -hip;
            body.xRot = rad(bodyX);
            body.yRot = rad(bodyY);
            body.zRot = rad(bodyZ);
            scale(shell, gShell);
            head.y = -19 * gShell;
            scale(head, gHead);
            head.xRot = rad(headX);
            head.yRot = rad(headY);

            // ---- the lantern: on the floor, then lifted into its chest. The game's own lantern block is drawn in its place (see Lamp). ----
            lamp.y = -lampOff;
            lamp.xScale = lamp.yScale = lamp.zScale = lampScale;
            lamp.visible = false;
            hangs = hang;

            // ---- the arms: each shoulder comes out of the lantern's top to its place ----
            float shoulderX = SHOULDER_X * seat, shoulderY = lerp(lampOff + LAMP_HEIGHT * lampScale, SHOULDER_Y, seat);
            float armRX = rad(swingR), armRY = 0, armRZ = rad(spread), start = PAULDRON * gArm;
            if (point > 0) {
                // The right arm comes up to point at what it pulls; the chain pays out to it, holds while it is dragged in, and comes back.
                unturn(s.pullX, s.pullY + bob + hip, s.pullZ, body.xRot, body.yRot, body.zRot);
                aim(outX + shoulderX, outY + shoulderY, outZ);
                float q = s.pull, reach = Math.min(SEGMENTS_R * SEGMENT, Math.max(CHAIN, outZ - PAULDRON - FIST));
                armRX = lerp(armRX, outX, point);
                armRY = outY * point;
                armRZ = lerp(armRZ, 0, point);
                bendR *= 1 - point;
                lengthR = q < 6 ? CHAIN : q < PULL_HIT ? lerp(CHAIN, reach, ease((q - 6) / (PULL_HIT - 6))) : q < PULL_DRAG_END ? reach : lerp(reach, CHAIN, ease((q - PULL_DRAG_END) / 4));
            }
            if (s.kind == THROWING || s.kind == HAULING) {
                // The right arm swings up and the fist flies to the ceiling; then the chain is as long as from its shoulder to the ceiling, which is
                // what hauls it up. Once it is a lantern again the chain starts above the link the lantern hangs by.
                unturn(0, -s.anchor + bob + up + hip, 0, body.xRot, body.yRot, body.zRot);
                aim(outX + shoulderX, outY + shoulderY, outZ);
                if (hang) start = LINK;
                float reach = Math.max(0, outZ - start - FIST * gFist);
                if (s.kind == THROWING) {
                    armRX = lerp(armRX, outX, raise);
                    armRY = outY * raise;
                    armRZ = lerp(armRZ, 0, raise);
                    bendR *= 1 - raise;
                    lengthR = lerp(CHAIN, reach, ease((s.kindTime - 5) / 8));
                } else {
                    armRX = outX;
                    armRY = outY;
                    armRZ = 0;
                    bendR = 0;
                    lengthR = reach;
                }
            }
            armR.x = -shoulderX;
            armL.x = shoulderX;
            armR.y = armL.y = -shoulderY;
            armR.z = armL.z = 0;
            armR.xRot = armRX;
            armR.yRot = armRY;
            armR.zRot = armRZ;
            armL.xRot = rad(swingL);
            armL.zRot = -rad(spread);
            scale(pauldronR, gArm);
            scale(pauldronL, gArm);
            chainR.y = start;
            chainL.y = PAULDRON * gArm;
            chainR.xRot = rad(bendR);
            chainL.xRot = rad(bendL);
            chain(segR, fistR, lengthR, gFist);
            chain(segL, fistL, lengthL, gFist);
        }
    }
}
