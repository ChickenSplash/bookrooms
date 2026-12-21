package dev.chickensplash.bookrooms.lantern;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * The Soulwick's way-finding: a walker's, for which bookshelves (and chiseled ones, and book nests) are no
 * more than air, as they are to its body ({@link SoulwickEntity#passesThrough}). So its way goes straight through
 * the library's walls, but it still walks on floors, climbs stairs and goes round everything else. A place up
 * inside a wall, a bookshelf standing on a bookshelf, is none: it goes through walls at the height of their floor,
 * and never climbs them.
 */
final class ShelfWalkNodeEvaluator extends WalkNodeEvaluator {
    @Override
    //? if >1.20.1 {
    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
    //?} else {
    /*public net.minecraft.world.level.pathfinder.BlockPathTypes getBlockPathType(net.minecraft.world.level.BlockGetter level, int x, int y, int z, Mob mob) {
        PathfindingContext context = new PathfindingContext(level);
    *///?}
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        boolean shelves = false;
        for (int dy = 0; dy < entityHeight && !shelves; dy++) shelves = SoulwickEntity.isShelf(context.getBlockState(at.set(x, y + dy, z)));
        if (!shelves) return super.getPathTypeOfMob(context, x, y, z, mob);
        if (SoulwickEntity.isShelf(context.getBlockState(at.set(x, y, z))) && SoulwickEntity.isShelf(context.getBlockState(at.set(x, y - 1, z)))) {
            return PathType.BLOCKED;
        }
        // Whatever else is where its body would be must be open, as for any walker.
        for (int dy = 0; dy < entityHeight; dy++) {
            if (SoulwickEntity.isShelf(context.getBlockState(at.set(x, y + dy, z)))) continue;
            if (context.getPathTypeFromState(x, y + dy, z) != PathType.OPEN) return PathType.BLOCKED;
        }
        // What it would stand on, as the game judges a place of open air.
        //? if >1.21.1 {
        return switch (context.getPathTypeFromState(x, y - 1, z)) {
            case OPEN, WATER, LAVA, WALKABLE -> PathType.OPEN;
            case FIRE -> PathType.FIRE;
            case DAMAGING -> PathType.DAMAGING;
            case STICKY -> PathType.STICKY;
            case POWDER_SNOW -> PathType.ON_TOP_OF_POWDER_SNOW;
            case DAMAGE_CAUTIOUS -> PathType.DAMAGE_CAUTIOUS;
            case DROP_DOWN -> PathType.ON_TOP_OF_DROP_DOWN;
            default -> PathType.WALKABLE;
        };
        //?} else if >1.20.1 {
        /*return switch (context.getPathTypeFromState(x, y - 1, z)) {
            case OPEN, WATER, LAVA, WALKABLE -> PathType.OPEN;
            case DAMAGE_FIRE -> PathType.DAMAGE_FIRE;
            case DAMAGE_OTHER -> PathType.DAMAGE_OTHER;
            case STICKY_HONEY -> PathType.STICKY_HONEY;
            case POWDER_SNOW -> PathType.DANGER_POWDER_SNOW;
            case DAMAGE_CAUTIOUS -> PathType.DAMAGE_CAUTIOUS;
            case TRAPDOOR -> PathType.DANGER_TRAPDOOR;
            default -> PathType.WALKABLE;
        };
        *///?} else {
        /*return switch (context.getPathTypeFromState(x, y - 1, z)) {
            case OPEN, WATER, LAVA, WALKABLE -> PathType.OPEN;
            case DAMAGE_FIRE -> PathType.DAMAGE_FIRE;
            case DAMAGE_OTHER -> PathType.DAMAGE_OTHER;
            case STICKY_HONEY -> PathType.STICKY_HONEY;
            case POWDER_SNOW -> PathType.DANGER_POWDER_SNOW;
            case DAMAGE_CAUTIOUS -> PathType.DAMAGE_CAUTIOUS;
            default -> PathType.WALKABLE;
        };
        *///?}
    }
}
