package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;

// Something drawn over a mob's model each frame, from its render state, as the game's layers are from 1.21.2.
public abstract class RenderLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> {
    private final RenderLayerParent<S, M> parent;

    protected RenderLayer(RenderLayerParent<S, M> parent) {
        this.parent = parent;
    }

    public M getParentModel() {
        return parent.stateModel();
    }

    public abstract void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot);

    // The model again in another texture, tinted, as the game's own helper of the same name.
    protected static <S extends LivingEntityRenderState> void coloredCutoutModelCopyLayerRender(EntityModel<S> model, Identifier texture,
            PoseStack pose, SubmitNodeCollector collector, int light, S state, int color, int order) {
        if (state.isInvisible) return;
        collector.order(order).submitModel(model, state, pose, net.minecraft.client.renderer.RenderType.entityCutoutNoCull(texture), light,
            LivingEntityRenderer.getOverlayCoords(state, 0), color, null, state.outlineColor);
    }
}
*///?}
