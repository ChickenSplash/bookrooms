package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.Content;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.lantern.CopperLivingLanternBlock;
import dev.chickensplash.bookrooms.lantern.MarionetteEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/**
 * Draws the Marionette: a copper puppet hanging by a rod under a copper lantern, with a control bar under the
 * lantern and strings from it to the puppet's wrists and knees, and the lantern's chain running up to the
 * ceiling. The puppet, the bar and the strings are the mod's model (assets/bookrooms/entity_models/marionette.json,
 * see {@link ModelFile}; tools/marionette.py writes it and paints its four textures, one for each age of copper).
 * The lantern and the chain are not: they are the game's own blocks, the lantern it sleeps as and the copper
 * chain of the same age, drawn by the game's block models at full brightness, the lantern upright and
 * square to the world whichever way the puppet under it faces. So folded away, when nothing else of it shows,
 * what is drawn is the lantern block it came out of, where that was. Before 1.21.9, which has no copper
 * lanterns or chains, that is a plain lantern on a plain chain; the puppet keeps its copper.
 *
 * <p>Every pose is {@link MarionettePose}'s, worked out in design/marionette.html.
 */
public final class MarionetteRenderer extends MobRenderer<MarionetteEntity, MarionetteRenderer.State, MarionetteRenderer.Model> {
    private static final String[] COPPER = {"", "exposed_", "weathered_", "oxidized_"};
    private static final Identifier[] TEXTURES = {texture("marionette"), texture("marionette_exposed"), texture("marionette_weathered"), texture("marionette_oxidized")};
    private static final BlockDisplayContext BLOCK_CONTEXT = BlockDisplayContext.create();
    /** The puppet is lit by its own lantern at least this much, wherever it is. */
    private static final int LANTERN_LIGHT = 12;

    private final BlockModelResolver blocks;
    private final BlockState[] lanterns = new BlockState[4], chains = new BlockState[4];

    public MarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(ModelFile.load(context, "marionette").bakeRoot()), 0.4f);
        //? if >1.21.1
        blocks = context.getBlockModelResolver();
        //? else
        //blocks = new BlockModelResolver();
        for (int stage = 0; stage < 4; stage++) {
            lanterns[stage] = Content.marionetteLantern().defaultBlockState().setValue(LanternBlock.HANGING, true).setValue(CopperLivingLanternBlock.STAGE, stage);
            //? if >=1.21.9 {
            chains[stage] = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(COPPER[stage] + "copper_chain")).defaultBlockState();
            //?} else
            //chains[stage] = Blocks.IRON_CHAIN.defaultBlockState();
        }
        addLayer(new Lantern(this));
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(Bookrooms.ID, "textures/entity/" + name + ".png");
    }

    /** What the model needs to know about one Marionette for one frame. */
    public static final class State extends LivingEntityRenderState {
        /** Its parts, as {@link MarionettePose#pose} leaves them, and the pixels of chain between the ceiling and its lantern's block. */
        final float[][] pose = new float[MarionettePose.PARTS][9];
        float chain;
        /** 0 folded away to 1 out; and how weathered its copper is, 0 to 3. */
        float unfold = 1;
        int stage;
        /** The game's lantern and one block of its chain, ready to draw. */
        final BlockModelRenderState lantern = new BlockModelRenderState(), link = new BlockModelRenderState();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MarionetteEntity entity, State state, float partial) {
        super.extractRenderState(entity, state, partial);
        int anchor = entity.anchorY();
        // Before it knows its ceiling (the first moment of one from an egg) it is drawn as under one just over its lantern.
        double ceiling = anchor == Integer.MIN_VALUE ? 16 + MarionettePose.HANG : (anchor - state.y) * 16;
        state.unfold = Mth.lerp(partial, entity.unfoldAnimO, entity.unfoldAnim);
        state.stage = Math.clamp(entity.stage(), 0, 3);
        float strike = entity.strikeTicks > 0 ? 1 - (entity.strikeTicks - partial) / MarionetteEntity.STRIKE_TICKS : -1;
        state.chain = (float) MarionettePose.pose(state.pose, ceiling, state.unfold, entity.state(), entity.stateAge + partial, state.ageInTicks,
            state.walkAnimationPos, state.walkAnimationSpeed, strike, Mth.lerp(partial, entity.aggroAnimO, entity.aggroAnim),
            Math.clamp(state.yRot, -60, 60), Math.clamp(state.xRot, -40, 40), state.deathTime);
        blocks.update(state.lantern, lanterns[state.stage], BLOCK_CONTEXT);
        blocks.update(state.link, chains[state.stage], BLOCK_CONTEXT);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURES[state.stage];
    }

    /** Its chain is part of it, however long: it is drawn whenever any of the way up to its ceiling is in view. */
    @Override
    protected AABB getBoundingBoxForCulling(MarionetteEntity entity, float partial) {
        AABB box = super.getBoundingBoxForCulling(entity, partial).inflate(0.6, 0.1, 0.6);
        int anchor = entity.anchorY();
        return anchor == Integer.MIN_VALUE ? box : box.setMaxY(Math.max(box.maxY, anchor + 0.5));
    }

    @Override
    protected int getBlockLightLevel(MarionetteEntity entity, BlockPos pos) {
        return Math.max(super.getBlockLightLevel(entity, pos), LANTERN_LIGHT);
    }

    /** Dead, it doesn't tip over as other mobs do: its strings let go and it falls in a heap (in the pose). */
    @Override
    protected float getFlipDegrees() {
        return 0;
    }

    /** No shadow on the floor from a lantern up at the ceiling. */
    @Override
    protected float getShadowRadius(State state) {
        return super.getShadowRadius(state) * state.unfold;
    }

    private static float rad(float degrees) {
        return degrees * Mth.DEG_TO_RAD;
    }

    /** A part's place, as ModelPart puts it: moved to its pivot, then turned about z, y and x. */
    private static void place(PoseStack pose, float[] part) {
        pose.translate(part[0] / 16, part[1] / 16, part[2] / 16);
        if (part[3] == 0 && part[4] == 0 && part[5] == 0) return;
        //? if >1.21.1
        pose.rotate(new Quaternionf().rotationZYX(rad(part[5]), rad(part[4]), rad(part[3])));
        //? else
        //pose.mulPose(new Quaternionf().rotationZYX(rad(part[5]), rad(part[4]), rad(part[3])));
    }

    static final class Model extends EntityModel<State> {
        private final ModelPart[] parts = new ModelPart[MarionettePose.PARTS];

        Model(ModelPart root) {
            super(root);
            // Every part by its name, wherever it is in the tree.
            for (int i = 0; i < parts.length; i++) parts[i] = find(root, MarionettePose.NAMES[i]);
        }

        private static ModelPart find(ModelPart in, String name) {
            if (in.hasChild(name)) return in.getChild(name);
            //? if >1.21.1
            for (ModelPart part : in.getAllParts()) {
            //? else
            //for (ModelPart part : (Iterable<ModelPart>) in.getAllParts()::iterator) {
                if (part != in && part.hasChild(name)) return part.getChild(name);
            }
            throw new IllegalStateException("The Marionette's model has no part " + name);
        }

        @Override
        public void setupAnim(State state) {
            super.setupAnim(state);
            for (int i = 0; i < parts.length; i++) {
                float[] row = state.pose[i];
                ModelPart part = parts[i];
                part.setPos(row[0], row[1], row[2]);
                part.setRotation(rad(row[3]), rad(row[4]), rad(row[5]));
                part.xScale = row[6];
                part.yScale = row[7];
                part.zScale = row[8];
                // Not there at all yet (folded away), not there as a speck.
                part.visible = row[6] > 0.001f || row[7] > 0.001f;
            }
        }
    }

    /**
     * The lantern and its chain: the game's block models, standing on the model's lamp part (the bottom centre
     * of the lantern's block) and stacked up from there a block of chain at a time, the last one running on
     * up into the ceiling.
     */
    private static final class Lantern extends RenderLayer<State, Model> {
        Lantern(RenderLayerParent<State, Model> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.isInvisible || state.lantern.isEmpty()) return;
            pose.pushPose();
            // To the lamp, as the model gets there: its root part at the feet (24 pixels down the model), the rig, the lamp.
            pose.translate(0, 1.5f, 0);
            place(pose, state.pose[MarionettePose.RIG]);
            place(pose, state.pose[MarionettePose.LAMP]);
            // The model is drawn a hair above its feet (1.501 blocks of model for 1.5), which a lantern that has to match a block can't be.
            pose.translate(0, 0.001f, 0);
            // Square to the world whichever way the puppet faces, and the right way up (the model's space is upside down).
            //? if >1.21.1
            pose.rotateDegrees(Axis.YP, 180 - state.bodyRot);
            //? else
            //pose.mulPose(Axis.YP.rotationDegrees(180 - state.bodyRot));
            pose.scale(-1, -1, 1);
            pose.translate(-0.5f, 0, -0.5f);
            state.lantern.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
            if (!state.link.isEmpty()) {
                for (int links = Mth.ceil((state.chain - 0.01f) / 16); links > 0; links--) {
                    pose.translate(0, 1, 0);
                    state.link.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
                }
            }
            pose.popPose();
        }
    }
}
