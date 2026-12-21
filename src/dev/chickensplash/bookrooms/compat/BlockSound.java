package dev.chickensplash.bookrooms.compat;

import java.util.Optional;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.sounds.BlockSoundCollection;
//?} else
//import net.minecraft.world.level.block.SoundType;

/** One of a block's sounds, by kind: data-driven sound sets from 26.4, the block's SoundType before. */
public enum BlockSound {
    BREAK, STEP, PLACE, HIT, FALL;

    /** This sound of the block's default state, if it has one. */
    public Optional<SoundEvent> of(Block block, Level level) {
        //? if >=26.4 {
        var set = block.defaultBlockState().getSounds(level);
        return pick(new BlockSoundCollection<>(set.breakSound(), set.stepSound(), set.placeSound(), set.hitSound(), set.fallSound()));
        //?} else
        //return pick(block.defaultBlockState().getSoundType());
    }

    /** This sound of the chain's set. */
    public Optional<SoundEvent> chain() {
        //? if >=26.4
        return pick(SoundEvents.CHAIN);
        //? else
        //return pick(SoundType.CHAIN);
    }

    /** This sound of the lantern's set. */
    public Optional<SoundEvent> lantern() {
        //? if >=26.4
        return pick(SoundEvents.LANTERN);
        //? else
        //return pick(SoundType.LANTERN);
    }

    //? if >=26.4 {
    private Optional<SoundEvent> pick(BlockSoundCollection<Optional<Holder<SoundEvent>>> set) {
        Optional<Holder<SoundEvent>> sound = switch (this) {
            case BREAK -> set.breakSound();
            case STEP -> set.stepSound();
            case PLACE -> set.placeSound();
            case HIT -> set.hitSound();
            case FALL -> set.fallSound();
        };
        return sound.map(Holder::value);
    }
    //?} else {
    /*private Optional<SoundEvent> pick(SoundType type) {
        return Optional.of(switch (this) {
            case BREAK -> type.getBreakSound();
            case STEP -> type.getStepSound();
            case PLACE -> type.getPlaceSound();
            case HIT -> type.getHitSound();
            case FALL -> type.getFallSound();
        });
    }
    *///?}
}
