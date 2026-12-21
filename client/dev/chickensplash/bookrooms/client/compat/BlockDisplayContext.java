package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*// How a block model is drawn (from 26.1); there is nothing to choose before.
public final class BlockDisplayContext {
    private static final BlockDisplayContext ONE = new BlockDisplayContext();

    private BlockDisplayContext() {}

    public static BlockDisplayContext create() {
        return ONE;
    }
}
*///?}
