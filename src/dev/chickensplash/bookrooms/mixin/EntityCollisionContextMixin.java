package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.lantern.SoulwickEntity;
import net.minecraft.core.BlockPos;
//? if >1.21.1
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Soulwick goes through bookshelves: to it they have no collision shape (see {@link SoulwickEntity#passesThrough}).
 * Every block collision an entity meets asks its own collision context for the block's shape, so this is the one
 * place it takes to make shelves air for it alone: for moving, for being pushed, and for the room its way-finding
 * checks. Both sides. (1.21.1's contexts give no shapes: there the block state's shape for a context is asked instead.)
 */
//? if >1.21.1 {
@Mixin(EntityCollisionContext.class)
abstract class EntityCollisionContextMixin {
    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void bookrooms$shelves(BlockState state, CollisionGetter level, BlockPos pos, CallbackInfoReturnable<VoxelShape> cir) {
        if (((EntityCollisionContext) (Object) this).getEntity() instanceof SoulwickEntity soulwick && soulwick.passesThrough(state, pos)) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
//?} else {
/*@Mixin(net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase.class)
abstract class EntityCollisionContextMixin {
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"), cancellable = true)
    private void bookrooms$shelves(net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context,
                                   CallbackInfoReturnable<VoxelShape> cir) {
        if (context instanceof EntityCollisionContext entity && entity.getEntity() instanceof SoulwickEntity soulwick
                && soulwick.passesThrough((BlockState) (Object) this, pos)) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
*///?}
