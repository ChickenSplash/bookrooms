package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.lantern.CopperLivingLanternBlock;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With shaders (Iris, which may not be installed: hence Pseudo, and nothing here is required), a pack tells
 * blocks apart by a number it gives each in its block.properties, and lights a lantern by that number. No
 * pack lists the living lanterns, so they would be lit as nothing in particular and stand out. Each state of
 * a living lantern is given the number of the lantern it copies, whenever a pack's numbers are set.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings", remap = false)
abstract class IrisBlockIdsMixin {
    private static final String[] COPPER = {"copper_lantern", "exposed_copper_lantern", "weathered_copper_lantern", "oxidized_copper_lantern"};

    @Inject(method = "setBlockStateIds", at = @At("HEAD"), require = 0, remap = false)
    private void bookrooms$lanterns(Object2IntMap<BlockState> ids, CallbackInfo ci) {
        if (ids == null) return;
        try {
            for (BlockState state : Content.chainwardenLantern().getStateDefinition().getPossibleStates()) bookrooms$same(ids, state, Blocks.LANTERN);
            for (BlockState state : Content.soulwickLantern().getStateDefinition().getPossibleStates()) bookrooms$same(ids, state, Blocks.SOUL_LANTERN);
            for (BlockState state : Content.marionetteLantern().getStateDefinition().getPossibleStates()) {
                //? if >=1.21.9 {
                bookrooms$same(ids, state, BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace((state.getValue(CopperLivingLanternBlock.WAXED) ? "waxed_" : "") + COPPER[state.getValue(CopperLivingLanternBlock.STAGE)])));
                //?} else
                //bookrooms$same(ids, state, Blocks.LANTERN);
            }
        } catch (RuntimeException e) {
            // A map that can't be added to, or a block not there: the lanterns are lit as before.
        }
    }

    /** Gives a living lantern's state the number of the same state (hanging or standing, in water or not) of the lantern it copies. */
    private static void bookrooms$same(Object2IntMap<BlockState> ids, BlockState living, Block lantern) {
        BlockState copied = lantern.defaultBlockState().setValue(LanternBlock.HANGING, living.getValue(LanternBlock.HANGING))
            .setValue(LanternBlock.WATERLOGGED, living.getValue(LanternBlock.WATERLOGGED));
        if (ids.containsKey(copied)) ids.put(living, ids.getInt(copied));
    }
}
