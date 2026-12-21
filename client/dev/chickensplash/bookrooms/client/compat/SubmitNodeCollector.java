package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

// Where a layer draws: the game's buffers, drawn into at once (from 1.21.9 the game collects what is drawn and
// draws it later, in order).
public final class SubmitNodeCollector {
    final MultiBufferSource buffers;

    public SubmitNodeCollector(MultiBufferSource buffers) {
        this.buffers = buffers;
    }

    // Drawn at once, so there is no order to keep.
    public SubmitNodeCollector order(int order) {
        return this;
    }

    // The model as posed for this frame (its renderer posed it before the layers are drawn).
    public <S extends LivingEntityRenderState> void submitModel(EntityModel<S> model, S state, PoseStack pose,
            net.minecraft.client.renderer.RenderType type, int light, int overlay, int color, Object sprite, int outlineColor) {
        model.root().render(pose, buffers.getBuffer(type), light, overlay, color);
    }
}
*///?}
