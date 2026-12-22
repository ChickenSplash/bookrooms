//? if >=26.4 {
package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.Bookrooms;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A great open book to come back to: the game's bed turned round. In the Bookrooms using it sets your spawn,
 * for nothing and as often as you like, and anywhere else it blows up as a bed does in the Nether. Nobody lies down in it, as
 * the library has no night to sleep through. The rest (two halves, placing, breaking, where you stand when you
 * come back) is the game's bed.
 */
public final class BookBedBlock extends AbstractBedBlock {
    /** In the Bookrooms: sets the spawn, no sleeping, and says nothing about the sleeping. */
    private static final BedRule WORKS = new BedRule(BedRule.Rule.NEVER, BedRule.Rule.ALWAYS, false, false, Optional.empty());

    /** The pillow end's shape by the way the bed faces, and the foot end's by the way back: the cover, and the pages a pixel in from its three outer edges. */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(
        Shapes.or(Block.box(0, 0, 0, 16, 1, 16), Block.box(1, 1, 1, 15, 7, 16)));

    public BookBedBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(getConnectedDirection(state).getOpposite());
    }

    /** Its own rule, not the dimension's: {@link #getBedRule} decides, and this is only here because a bed must name one. */
    @Override
    protected EnvironmentAttribute<BedRule> getBedEnvironmentAttribute() {
        return EnvironmentAttributes.BED_RULE;
    }

    @Override
    public BedRule getBedRule(Level level, BlockPos pos) {
        return level.dimension() == Bookrooms.DIMENSION ? WORKS : BedRule.DESTROY_ON_USE;
    }

    /** Turns a page when it has set a new spawn. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var before = player instanceof ServerPlayer server ? server.getRespawnConfig() : null;
        InteractionResult result = super.useWithoutItem(state, level, pos, player, hit);
        if (player instanceof ServerPlayer server && server.getRespawnConfig() != null && !server.getRespawnConfig().isSamePosition(before)) {
            level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.BLOCKS, 1, 1);
        }
        return result;
    }

    /** The game's own bed explosion (BedBlock.destroyOnUse). */
    @Override
    protected InteractionResult destroyOnUse(BlockState state, Level level, BlockPos pos, Player player) {
        level.removeBlock(pos, false);
        BlockPos foot = pos.relative(state.getValue(FACING).getOpposite());
        if (level.getBlockState(foot).is(this)) level.removeBlock(foot, false);
        Vec3 middle = Vec3.atCenterOf(pos);
        level.explode(null, level.damageSources().badRespawnPointExplosion(middle), null, middle, 5, true, Level.ExplosionInteraction.BLOCK);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void destroyOnLeave(Level level, BlockPos pos) {}
}
//?}
