package dev.chickensplash.bookrooms.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
*///?}

/** Written books full of words that look like words and mean nothing. */
public final class Gibberish {
    private static final String[] ONSETS = {"", "b", "br", "c", "ch", "d", "dr", "f", "g", "gl", "h", "k", "l", "m", "n", "p",
        "pr", "qu", "r", "s", "sh", "sk", "st", "t", "th", "tr", "v", "w", "z"};
    private static final String[] VOWELS = {"a", "e", "i", "o", "u", "ae", "ea", "ou", "y", "io", "oo"};
    private static final String[] CODAS = {"", "", "", "n", "r", "s", "th", "m", "l", "x", "nd", "rk", "st", "sh"};

    private Gibberish() {}

    public static ItemStack book(SplittableRandom r) {
        String title = capital(word(r)) + (r.nextBoolean() ? " " + capital(word(r)) : "");
        if (title.length() > 32) title = title.substring(0, 32);
        List<Component> pages = new ArrayList<>();
        int count = 1 + r.nextInt(6);
        for (int i = 0; i < count; i++) pages.add(Component.literal(page(r)));
        String author = capital(word(r));
        int generation = r.nextInt(3);
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        //? if >=1.20.5 {
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), author, generation,
            pages.stream().map(Filterable::passThrough).toList(), true));
        //?} else {
        /*// Before 1.20.5, in the book's NBT: each page as JSON text.
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", title);
        tag.putString("author", author);
        tag.putInt("generation", generation);
        ListTag lines = new ListTag();
        for (Component page : pages) lines.add(StringTag.valueOf(Component.Serializer.toJson(page)));
        tag.put("pages", lines);
        tag.putBoolean("resolved", true);
        *///?}
        return book;
    }

    /** About a page's worth: a few sentences of 3 to 10 words. */
    private static String page(SplittableRandom r) {
        StringBuilder sb = new StringBuilder();
        while (sb.length() < 140 + r.nextInt(80)) {
            int words = 3 + r.nextInt(8);
            for (int w = 0; w < words; w++) {
                String word = word(r);
                sb.append(w == 0 ? capital(word) : word);
                sb.append(w == words - 1 ? (r.nextInt(6) == 0 ? "? " : ". ") : (r.nextInt(9) == 0 ? ", " : " "));
            }
        }
        return sb.toString().trim();
    }

    private static String word(SplittableRandom r) {
        StringBuilder sb = new StringBuilder();
        int syllables = 1 + r.nextInt(3);
        for (int i = 0; i < syllables; i++) {
            sb.append(ONSETS[r.nextInt(ONSETS.length)]).append(VOWELS[r.nextInt(VOWELS.length)])
                .append(CODAS[r.nextInt(CODAS.length)]);
        }
        return sb.toString();
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
