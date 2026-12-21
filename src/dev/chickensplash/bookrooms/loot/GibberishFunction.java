package dev.chickensplash.bookrooms.loot;

import com.mojang.serialization.MapCodec;
import java.util.SplittableRandom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
//? if <1.21.2
//import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

/**
 * The loot function {@code bookrooms:gibberish}: turns the item into a written book of {@link Gibberish},
 * a different one every roll. The chests' table (data/bookrooms/loot_table/chests/library.json) uses it.
 */
public final class GibberishFunction implements LootItemFunction {
    public static final GibberishFunction INSTANCE = new GibberishFunction();
    public static final MapCodec<GibberishFunction> CODEC = MapCodec.unit(INSTANCE);

    //? if <1.21.2
    //public static final LootItemFunctionType<GibberishFunction> TYPE = new LootItemFunctionType<>(CODEC);

    private GibberishFunction() {}

    //? if >=1.21.2 {
    @Override
    public MapCodec<GibberishFunction> codec() {
        return CODEC;
    }
    //?} else {
    /*@Override
    public LootItemFunctionType<GibberishFunction> getType() {
        return TYPE;
    }
    *///?}

    @Override
    public void validate(ValidationContext context) {}

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        return Gibberish.book(new SplittableRandom(context.getRandom().nextLong()));
    }
}
