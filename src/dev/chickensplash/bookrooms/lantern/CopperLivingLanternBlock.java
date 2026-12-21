package dev.chickensplash.bookrooms.lantern;

import dev.chickensplash.bookrooms.compat.Compat;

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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The living lantern made of copper: one block for the copper lantern's four looks, with how weathered it
 * is in {@link #STAGE} (0 copper, 1 exposed, 2 weathered, 3 oxidized). It weathers as a copper lantern
 * standing by itself does, so time doesn't give it away, and its mob wears the same copper. Honeycomb waxes
 * it ({@link #WAXED}: it weathers no more, and looks no different, as a waxed copper lantern) and an axe
 * takes the wax off or scrapes it back a stage, as with a copper lantern; the axe wakes it.
 * <p>
 * Before 1.21.9 there are no copper lanterns, so it looks like a plain lantern (its models say so), keeps the
 * stage it was made with (for its Marionette's copper) and neither weathers nor takes wax or an axe.
 */
public final class CopperLivingLanternBlock extends LivingLanternBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    public static final BooleanProperty WAXED = BooleanProperty.create("waxed");
    /** The game's own odds for copper: this chance each random tick, times 0.75 while it is still clean. */
    private static final float WEATHER_CHANCE = 0.05688889f, CLEAN_MODIFIER = 0.75f;

    public CopperLivingLanternBlock(Properties properties, Supplier<? extends EntityType<? extends Mob>> mob) {
        super(properties, mob);
        registerDefaultState(defaultBlockState().setValue(STAGE, 0).setValue(WAXED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STAGE, WAXED);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        //? if >=1.21.9
        return state.getValue(STAGE) < 3 && !state.getValue(WAXED);
        //? else
        //return false;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        // Changing only the state keeps the block entity, and with it the mob's saved data.
        if (stage < 3 && random.nextFloat() < WEATHER_CHANCE * (stage == 0 ? CLEAN_MODIFIER : 1)) level.setBlockAndUpdate(pos, state.setValue(STAGE, stage + 1));
    }

    //? if >=1.21.9 {
    /**
     * Honeycomb waxes it and an axe takes the wax off, or with none scrapes a stage of weathering off, each
     * with the game's own sound, flakes and cost (a honeycomb, a point of the axe), as with a copper lantern;
     * clean unwaxed copper gives an axe nothing to do, as there. Waxing leaves it asleep. The axe wakes it,
     * after whoever did it, in the copper it is left in; with no room to come out it stays a lantern.
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int stage = state.getValue(STAGE);
        boolean waxed = state.getValue(WAXED), wax = stack.is(Items.HONEYCOMB) && !waxed, axe = stack.is(ItemTags.AXES) && (waxed || stage > 0);
        if (!wax && !axe) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server) {
            if (wax) {
                server.setBlockAndUpdate(pos, state.setValue(WAXED, true));
                server.levelEvent(null, LevelEvent.PARTICLES_WAX_ON, pos, 0);
                server.playSound(null, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS);
                Compat.consume(stack, 1, player);
                return InteractionResult.SUCCESS;
            }
            BlockState scraped = waxed ? state.setValue(WAXED, false) : state.setValue(STAGE, stage - 1);
            server.setBlockAndUpdate(pos, scraped);
            server.playSound(null, pos, waxed ? SoundEvents.AXE_WAX_OFF : SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1, 1);
            server.levelEvent(null, waxed ? LevelEvent.PARTICLES_WAX_OFF : LevelEvent.PARTICLES_SCRAPE, pos, 0);
            stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
            Lanterns.wake(server, pos, scraped, player, true);
        }
        return InteractionResult.SUCCESS;
    }
    //?}
}
