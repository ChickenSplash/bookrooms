package dev.chickensplash.bookrooms.book;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
//?}
//? if >=26.1 {
import net.minecraft.world.item.ItemStackTemplate;
//?}
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?} else
//import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A shapeless craft of a book staff and one other item (the ingredient) that gives the result and hands the
 * staff back one use the worse; a worn-out staff (see {@link BookStaffItem#usesLeft}) won't do. The library's
 * one: a book and the staff make an enchanted book of Awakening (data/bookrooms/recipe/awakening_book.json).
 * A special recipe, as the game's own book cloning is, so it isn't shown in the recipe book.
 * <p>
 * Before 26.1 the result is a plain item stack (the same JSON), which assemble copies. Before 1.20.5 the
 * recipe is read from JSON and sent to clients by its own Serializer, and the result is an item stack
 * as 1.20.1 saves one (overlay/1.20.1/ has the recipe in that form).
 */
public final class BookStaffRecipe extends CustomRecipe {
    //? if >=1.20.5 {
    //? if >=26.1 {
    private static final com.mojang.serialization.Codec<ItemStackTemplate> RESULT_CODEC = ItemStackTemplate.CODEC;
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemStackTemplate> RESULT_STREAM_CODEC = ItemStackTemplate.STREAM_CODEC;
    //?} else {
    /*private static final com.mojang.serialization.Codec<ItemStack> RESULT_CODEC = ItemStack.STRICT_CODEC;
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> RESULT_STREAM_CODEC = ItemStack.STREAM_CODEC;
    *///?}
    public static final MapCodec<BookStaffRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Ingredient.CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
        RESULT_CODEC.fieldOf("result").forGetter(r -> r.result)
    ).apply(i, BookStaffRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BookStaffRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
        RESULT_STREAM_CODEC, r -> r.result,
        BookStaffRecipe::new);
    //?}
    /** Set by each loader's registration (Content.createStaffRecipeSerializer). */
    public static RecipeSerializer<BookStaffRecipe> serializer;

    private final Ingredient ingredient;
    //? if >=26.1 {
    private final ItemStackTemplate result;

    public BookStaffRecipe(Ingredient ingredient, ItemStackTemplate result) {
    //?} else {
    /*private final ItemStack result;

    //? if >=1.20.5 {
    public BookStaffRecipe(Ingredient ingredient, ItemStack result) {
        super(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
    //?} else {
    /^public BookStaffRecipe(net.minecraft.resources.Identifier id, Ingredient ingredient, ItemStack result) {
        super(id, net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
    ^///?}
    *///?}
        this.ingredient = ingredient;
        this.result = result;
    }

    /** Exactly a usable staff and one of the ingredient, anywhere in the grid. */
    @Override
    //? if >=1.21 {
    public boolean matches(CraftingInput input, Level level) {
        List<ItemStack> items = input.items();
    //?} else {
    /*public boolean matches(CraftingContainer input, Level level) {
        List<ItemStack> items = input.getItems();
    *///?}
        int staffs = 0, others = 0;
        for (ItemStack stack : items) {
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof BookStaffItem) {
                if (BookStaffItem.usesLeft(stack) <= 0) return false;
                staffs++;
            } else if (ingredient.test(stack)) others++;
            else return false;
        }
        return staffs == 1 && others == 1;
    }

    //? if >=26.1 {
    @Override
    public ItemStack assemble(CraftingInput input) {
        return result.create();
    }
    //?} else {
    /*@Override
    //? if >=1.21 {
    public ItemStack assemble(CraftingInput input, net.minecraft.core.HolderLookup.Provider registries) {
    //?} else
    //public ItemStack assemble(CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }
    *///?}

    /** The staff stays, one use the worse. */
    @Override
    //? if >=1.21 {
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        List<ItemStack> items = input.items();
    //?} else {
    /*public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        List<ItemStack> items = input.getItems();
    *///?}
        NonNullList<ItemStack> left = NonNullList.withSize(items.size(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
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
    //? if <1.20.5 {

    /*// Reads the recipe from its JSON, and sends it to clients and reads it there.
    public static final class Serializer implements RecipeSerializer<BookStaffRecipe> {
        @Override
        public BookStaffRecipe fromJson(net.minecraft.resources.Identifier id, com.google.gson.JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
            ItemStack result = ItemStack.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json.get("result"))
                .getOrThrow(false, message -> {});
            return new BookStaffRecipe(id, ingredient, result);
        }

        @Override
        public BookStaffRecipe fromNetwork(net.minecraft.resources.Identifier id, net.minecraft.network.FriendlyByteBuf buf) {
            return new BookStaffRecipe(id, Ingredient.fromNetwork(buf), buf.readItem());
        }

        @Override
        public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, BookStaffRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeItem(recipe.result);
        }
    }
    *///?}
}
