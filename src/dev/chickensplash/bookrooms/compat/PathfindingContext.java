package dev.chickensplash.bookrooms.compat;

// 1.20.1 only, whose way-finding has no PathfindingContext: the mod's own stands in (stonecutter.gradle.kts
// swaps the import), over the level being searched.
//? if <=1.20.1 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

public record PathfindingContext(BlockGetter level) {
    public BlockState getBlockState(BlockPos pos) {
        return level.getBlockState(pos);
    }

    // What a place is by its own block alone, as later versions' context gives it.
    public BlockPathTypes getPathTypeFromState(int x, int y, int z) {
        return Raw.of(level, new BlockPos(x, y, z));
    }

    // The game keeps that judgement to WalkNodeEvaluator and its kind.
    private static final class Raw extends WalkNodeEvaluator {
        static BlockPathTypes of(BlockGetter level, BlockPos pos) {
            return getBlockPathTypeRaw(level, pos);
        }
    }
}
*///?}
