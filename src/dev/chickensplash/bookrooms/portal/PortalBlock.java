package dev.chickensplash.bookrooms.portal;

import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.world.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
//? if >=1.21.2 {
import net.minecraft.world.level.ScheduledTickAccess;
//?} else
//import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
//? if >=26.4
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
//? if >=1.21
import net.minecraft.world.level.portal.TeleportTransition;

/**
 * The inside of a lit bookshelf portal: a nether portal in every way (sound, the wait and the screen
 * wobble) except that it looks like old paper (texture from tools/portal.mjs, paper-coloured dust
 * for particles), leads to the other side of {@link Portals}, holds together while it touches only
 * bookshelves and itself, and spawns nothing. Without the mod the blocks load as air, leaving an
 * empty bookshelf frame.
 */
public final class PortalBlock extends NetherPortalBlock {
    /** Dust colours, from the paper palette in tools/portal.mjs. */
    private static final int[] DUST = {0xA88A62, 0xD2B98C, 0xF2E2BD};

    private final Portals portals;

    public PortalBlock(Portals portals) {
        //? if >=26.4 {
        super(BlockBehaviour.Properties.of()
            .setId(ResourceKey.create(Registries.BLOCK, Content.PORTAL))
            .noCollision()
            .strength(-1f)
            .sound(BlockSoundSets.GLASS)
            .lightLevel(state -> 11)
            .pushReaction(PushReaction.IMMOVEABLE)
            .noLootTable());
        //?} else {
        /*super(BlockBehaviour.Properties.of()
            .noCollission()
            .strength(-1f)
            .sound(net.minecraft.world.level.block.SoundType.GLASS)
            .lightLevel(state -> 11)
            .pushReaction(PushReaction.BLOCK)
            .noLootTable());
        *///?}
        this.portals = portals;
    }

    /** No zombified piglins. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}

    /** Gone as soon as a neighbour in its own plane is neither a bookshelf nor more of the same portal. */
    //? if >=1.21.2 {
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
    //?} else {
    /*@Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
    *///?}
        Direction.Axis axis = state.getValue(AXIS);
        if (direction.getAxis() != axis && direction.getAxis() != Direction.Axis.Y) return state;
        boolean holds = Generated.isShelf(neighbour) || neighbour.is(this) && neighbour.getValue(AXIS) == axis;
        return holds ? state : Blocks.AIR.defaultBlockState();
    }

    /** The nether portal's hum, and paper dust drifting off both faces in place of its purple sparks. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT,
                SoundSource.BLOCKS, 0.5f, random.nextFloat() * 0.4f + 0.8f, false);
        }
        boolean alongZ = state.getValue(AXIS) == Direction.Axis.Z;
        for (int i = 0; i < 2; i++) {
            double side = random.nextBoolean() ? 1 : -1, off = side * (0.2 + random.nextDouble() * 0.4);
            double x = pos.getX() + (alongZ ? 0.5 + off : random.nextDouble());
            double z = pos.getZ() + (alongZ ? random.nextDouble() : 0.5 + off);
            double out = side * random.nextDouble() * 0.02;
            level.addParticle(Compat.dust(DUST[random.nextInt(DUST.length)], 0.8f + random.nextFloat() * 0.6f),
                x, pos.getY() + random.nextDouble(), z, alongZ ? out : 0, 0.01, alongZ ? 0 : out);
        }
    }

    //? if >=1.21 {
    @Override
    public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return portals.destination(level, entity, pos);
    }
    //?} else {
    /*// Before 1.21 the game sends whatever is in a portal to the Nether: mixin/EntityPortalMixin asks this one instead.
    public Portals portals() {
        return portals;
    }
    *///?}
}
