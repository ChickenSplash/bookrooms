package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.Identifier;

// The render types the mod uses, where the game keeps them from 1.21.11.
public final class RenderTypes {
    private RenderTypes() {}

    public static RenderType outline(Identifier texture) {
        return RenderType.outline(texture);
    }

    public static RenderType entityTranslucent(Identifier texture) {
        return RenderType.entityTranslucent(texture);
    }

    public static RenderType entityTranslucentEmissive(Identifier texture) {
        return RenderType.entityTranslucentEmissive(texture);
    }
}
*///?}
