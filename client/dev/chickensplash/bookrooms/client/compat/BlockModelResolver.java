package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import net.minecraft.world.level.block.state.BlockState;

// Sets which block a BlockModelRenderState draws.
public final class BlockModelResolver {
    public void update(BlockModelRenderState state, BlockState block, BlockDisplayContext context) {
        state.block = block;
    }
}
*///?}
