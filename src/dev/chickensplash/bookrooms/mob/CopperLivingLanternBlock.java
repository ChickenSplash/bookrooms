package dev.chickensplash.bookrooms.mob;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The living lantern made of copper: one block for the copper lantern's four looks, with how weathered it
 * is in {@link #STAGE} (0 copper, 1 exposed, 2 weathered, 3 oxidized). It weathers as a copper lantern
 * standing by itself does, so time doesn't give it away, and its mob wears the same copper. An axe scrapes
 * it back a stage as it does a copper lantern, which wakes it.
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

    /**
     * An axe scrapes a stage of weathering off, with the game's own sound, flakes and wear on the axe, as it
     * does off a copper lantern (clean copper has nothing to scrape, as there). And that wakes it, after
     * whoever did it, in the copper it has been scraped to; with no room to come out it stays a lantern.
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int stage = state.getValue(STAGE);
        if (!stack.is(ItemTags.AXES) || stage == 0) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server) {
            BlockState scraped = state.setValue(STAGE, stage - 1);
            server.setBlockAndUpdate(pos, scraped);
            server.playSound(null, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1, 1);
            server.levelEvent(null, LevelEvent.PARTICLES_SCRAPE, pos, 0);
            stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
            Lanterns.wake(server, pos, scraped, player, true);
        }
        return InteractionResult.SUCCESS;
    }
}
