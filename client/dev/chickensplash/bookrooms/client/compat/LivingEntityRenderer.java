package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import net.minecraft.client.renderer.texture.OverlayTexture;

// The overlay (the red flash when hurt, the white one), from a render state.
public final class LivingEntityRenderer {
    private LivingEntityRenderer() {}

    public static int getOverlayCoords(LivingEntityRenderState state, float white) {
        return OverlayTexture.pack(OverlayTexture.u(white), OverlayTexture.v(state.hasRedOverlay));
    }
}
*///?}
