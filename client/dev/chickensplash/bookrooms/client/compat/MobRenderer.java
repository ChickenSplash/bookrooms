package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

// A mob renderer as the game's are from 1.21.2, on a game that has none: each frame it makes a render state
// (createRenderState, extractRenderState), poses the model from it alone (EntityModel.setupAnim) and draws its
// layers from it (RenderLayer.submit), so the mod's renderers are the same code on every version. The game sees
// one of its own renderers, with a model (Bridge) that passes the state on.
public abstract class MobRenderer<T extends Mob, S extends LivingEntityRenderState, M extends EntityModel<S>>
        extends net.minecraft.client.renderer.entity.MobRenderer<T, MobRenderer.Bridge<T, S, M>> implements RenderLayerParent<S, M> {
    private final float shadow;
    private S current;

    protected MobRenderer(EntityRendererProvider.Context context, M model, float shadow) {
        super(context, new Bridge<>(model), shadow);
        this.shadow = shadow;
        this.model.renderer = this;
    }

    public abstract S createRenderState();

    public abstract Identifier getTextureLocation(S state);

    public void extractRenderState(T entity, S state, float partial) {
        state.extract(entity, partial, isEntityUpsideDown(entity));
    }

    @Override
    public M stateModel() {
        return model.model;
    }

    @Override
    public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        current = stateOf(entity, partial);
        model.state = current;
        shadowRadius = getShadowRadius(current);
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    private S stateOf(T entity, float partial) {
        S state = createRenderState();
        extractRenderState(entity, state, partial);
        return state;
    }

    @Override
    public final Identifier getTextureLocation(T entity) {
        return getTextureLocation(current != null ? current : stateOf(entity, 1));
    }

    protected float getShadowRadius(S state) {
        return shadow;
    }

    protected boolean shouldRenderLayers(S state) {
        return true;
    }

    // The colour the model is drawn in (white: as its texture is).
    protected int getModelTint(S state) {
        return -1;
    }

    // As the game's: the texture, see-through for a spectator's view of an invisible one, an outline for a glowing one.
    protected RenderType getRenderType(S state, boolean bodyVisible, boolean translucent, boolean glowing) {
        Identifier texture = getTextureLocation(state);
        if (translucent) return RenderType.itemEntityTranslucentCull(texture);
        if (bodyVisible) return model.renderType(texture);
        return glowing ? RenderType.outline(texture) : null;
    }

    @Override
    protected final RenderType getRenderType(T entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return getRenderType(current, bodyVisible, translucent, glowing);
    }

    // How far over it tips when it dies.
    protected float getFlipDegrees() {
        return 90;
    }

    @Override
    protected final float getFlipDegrees(T entity) {
        return getFlipDegrees();
    }

    // The space it is drawn in, for culling (the game asks the entity for its own before 1.21.2).
    protected AABB getBoundingBoxForCulling(T entity, float partial) {
        return entity.getBoundingBoxForCulling();
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(entity, frustum, x, y, z)) return true;
        return entity.shouldRender(x, y, z) && frustum.isVisible(getBoundingBoxForCulling(entity, 1).inflate(0.5));
    }

    public final void addLayer(RenderLayer<S, M> layer) {
        super.addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<T, Bridge<T, S, M>>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float walkPos, float walkSpeed,
                    float partial, float age, float yRot, float xRot) {
                if (shouldRenderLayers(current)) layer.submit(pose, new SubmitNodeCollector(buffers), light, current, current.yRot, current.xRot);
            }
        });
    }

    // The game's model for the mod's: it poses the mod's from the frame's state and draws it in the renderer's tint.
    public static final class Bridge<T extends Mob, S extends LivingEntityRenderState, M extends EntityModel<S>>
            extends net.minecraft.client.model.EntityModel<T> {
        final M model;
        S state;
        MobRenderer<T, S, M> renderer;

        Bridge(M model) {
            this.model = model;
        }

        @Override
        public void setupAnim(T entity, float walkPos, float walkSpeed, float age, float yRot, float xRot) {
            model.setupAnim(state);
        }

        @Override
        //? if >=1.21 {
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        //?} else {
        /^public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            int color = Math.round(alpha * 255) << 24 | Math.round(red * 255) << 16 | Math.round(green * 255) << 8 | Math.round(blue * 255);
        ^///?}
            SubmitNodeCollector.draw(model.root(), pose, buffer, light, overlay, ARGB.multiply(color, renderer.getModelTint(state)));
        }
    }
}
*///?}
