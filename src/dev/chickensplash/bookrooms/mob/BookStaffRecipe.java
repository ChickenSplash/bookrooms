package dev.chickensplash.bookrooms.mob;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A shapeless craft of a book staff and one other item (the ingredient) that gives the result and hands the
 * staff back one use the worse; a worn-out staff (see {@link BookStaffItem#usesLeft}) won't do. The library's
 * one: a book and the staff make an enchanted book of Awakening (data/bookrooms/recipe/awakening_book.json).
 * A special recipe, as the game's own book cloning is, so it isn't shown in the recipe book.
 */
public final class BookStaffRecipe extends CustomRecipe {
    public static final MapCodec<BookStaffRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Ingredient.CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
        ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result)
    ).apply(i, BookStaffRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BookStaffRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
        ItemStackTemplate.STREAM_CODEC, r -> r.result,
        BookStaffRecipe::new);
    /** Set by each loader's registration (Bookrooms.createStaffRecipeSerializer). */
    public static RecipeSerializer<BookStaffRecipe> serializer;

    private final Ingredient ingredient;
    private final ItemStackTemplate result;

    public BookStaffRecipe(Ingredient ingredient, ItemStackTemplate result) {
        this.ingredient = ingredient;
        this.result = result;
    }

    /** Exactly a usable staff and one of the ingredient, anywhere in the grid. */
    @Override
    public boolean matches(CraftingInput input, Level level) {
        int staffs = 0, others = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof BookStaffItem) {
                if (BookStaffItem.usesLeft(stack) <= 0) return false;
                staffs++;
            } else if (ingredient.test(stack)) others++;
            else return false;
        }
        return staffs == 1 && others == 1;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return result.create();
    }

    /** The staff stays, one use the worse. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!(stack.getItem() instanceof BookStaffItem)) continue;
            ItemStack staff = stack.copyWithCount(1);
            staff.setDamageValue(staff.getDamageValue() + 1);
            left.set(i, staff);
        }
        return left;
    }

    @Override
    public RecipeSerializer<BookStaffRecipe> getSerializer() {
        return serializer;
    }
}
