package dev.chickensplash.bookrooms.mixin;

import dev.chickensplash.bookrooms.Bookrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
//? if >1.21.1
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//? if >1.21.1
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Bats spawn in the Bookrooms by the game's own rules, except that the block under them is checked
 * against {@code #bookrooms:bats_spawnable_on} (the game's list plus the library's floors) instead of
 * {@code #minecraft:bats_spawnable_on}. Everywhere else nothing changes.
 */
@Mixin(Bat.class)
abstract class BatMixin {
    @Unique
    private static final TagKey<Block> BOOKROOMS_BATS_SPAWNABLE_ON =
        TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Bookrooms.ID, "bats_spawnable_on"));

    //? if >1.21.1 {
    @Redirect(method = "checkBatSpawnRules", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean bookrooms$floor(BlockState below, TagKey<Block> tag, EntityType<Bat> type, LevelAccessor level,
                                           EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        boolean inside = level instanceof ServerLevelAccessor server && server.getLevel().dimension() == Bookrooms.DIMENSION;
        return below.is(inside ? BOOKROOMS_BATS_SPAWNABLE_ON : tag);
    }
    //?} else {
    /*// 1.21.1's rule has no floor list: bats spawn only below sea level (which the Bookrooms has at 0, so none
    // would), a little more at Halloween. In the Bookrooms this is 26.4's rule instead, the library's floors and all.
    @org.spongepowered.asm.mixin.injection.Inject(method = "checkBatSpawnRules", at = @At("HEAD"), cancellable = true)
    private static void bookrooms$floor(EntityType<Bat> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random,
                                        org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (!(level instanceof ServerLevelAccessor server && server.getLevel().dimension() == Bookrooms.DIMENSION)) return;
        cir.setReturnValue(pos.getY() < level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, pos).getY()
            && !random.nextBoolean()
            && level.getMaxLocalRawBrightness(pos) <= random.nextInt(4)
            && level.getBlockState(pos.below()).is(BOOKROOMS_BATS_SPAWNABLE_ON)
            && net.minecraft.world.entity.Mob.checkMobSpawnRules(type, level, reason, pos, random));
    }
    *///?}
}
