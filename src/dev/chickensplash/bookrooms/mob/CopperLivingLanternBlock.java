package dev.chickensplash.bookrooms.mob;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The living lantern made of copper: one block for the copper lantern's four looks, with how weathered it
 * is in {@link #STAGE} (0 copper, 1 exposed, 2 weathered, 3 oxidized). It weathers as a copper lantern
 * standing by itself does, so time doesn't give it away, and its mob wears the same copper.
 */
public final class CopperLivingLanternBlock extends LivingLanternBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    /** The game's own odds for copper: this chance each random tick, times 0.75 while it is still clean. */
    private static final float WEATHER_CHANCE = 0.05688889f, CLEAN_MODIFIER = 0.75f;

    public CopperLivingLanternBlock(Properties properties, Supplier<? extends EntityType<? extends Mob>> mob) {
        super(properties, mob);
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STAGE);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(STAGE) < 3;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        // Changing only the state keeps the block entity, and with it the mob's saved data.
        if (stage < 3 && random.nextFloat() < WEATHER_CHANCE * (stage == 0 ? CLEAN_MODIFIER : 1)) level.setBlockAndUpdate(pos, state.setValue(STAGE, stage + 1));
    }
}
