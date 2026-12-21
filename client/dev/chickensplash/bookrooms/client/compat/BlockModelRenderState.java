package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

// A block to draw in an entity's renderer, as the game's own from 26.1: here, the block state, drawn by the game's
// block renderer.
public final class BlockModelRenderState {
    BlockState block;

    public boolean isEmpty() {
        return block == null || block.getRenderShape() != RenderShape.MODEL;
    }

    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outlineColor) {
        if (!isEmpty()) Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block, pose, collector.buffers, light, overlay);
    }
}
*///?}
