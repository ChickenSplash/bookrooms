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
        draw(model.root(), pose, buffers.getBuffer(type), light, overlay, color);
    }

    // A model part in an ARGB tint (before 1.21 the game takes the tint as four fractions).
    static void draw(net.minecraft.client.model.geom.ModelPart part, PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer buffer,
            int light, int overlay, int color) {
        //? if >=1.21 {
        part.render(pose, buffer, light, overlay, color);
        //?} else
        //part.render(pose, buffer, light, overlay, (color >> 16 & 0xFF) / 255f, (color >> 8 & 0xFF) / 255f, (color & 0xFF) / 255f, (color >>> 24) / 255f);
    }
}
*///?}
