package dev.chickensplash.bookrooms.compat;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
//? if <1.21.5 {
/*import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
*///?}

/**
 * Reading and writing a CompoundTag by key with a fallback or a codec, as CompoundTag itself does from 1.21.5.
 * The mod's saved data is the same on every version: the codecs write the same NBT.
 */
public final class Tags {
    private Tags() {}

    public static <T> void store(CompoundTag tag, String key, Codec<T> codec, T value) {
        //? if >=1.21.5 {
        tag.store(key, codec, value);
        //?} else
        //tag.put(key, codec.encodeStart(NbtOps.INSTANCE, value).result().orElseThrow());
    }

    public static <T> Optional<T> read(CompoundTag tag, String key, Codec<T> codec) {
        //? if >=1.21.5 {
        return tag.read(key, codec);
        //?} else {
        /*Tag value = tag.get(key);
        return value == null ? Optional.empty() : codec.parse(NbtOps.INSTANCE, value).result();
        *///?}
    }

    public static int intOr(CompoundTag tag, String key, int fallback) {
        //? if >=1.21.5 {
        return tag.getIntOr(key, fallback);
        //?} else
        //return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getInt(key) : fallback;
    }

    public static float floatOr(CompoundTag tag, String key, float fallback) {
        //? if >=1.21.5 {
        return tag.getFloatOr(key, fallback);
        //?} else
        //return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(key) : fallback;
    }

    public static double doubleOr(CompoundTag tag, String key, double fallback) {
        //? if >=1.21.5 {
        return tag.getDoubleOr(key, fallback);
        //?} else
        //return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getDouble(key) : fallback;
    }

    public static boolean boolOr(CompoundTag tag, String key, boolean fallback) {
        //? if >=1.21.5 {
        return tag.getBooleanOr(key, fallback);
        //?} else
        //return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getBoolean(key) : fallback;
    }

    public static Optional<String> string(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        return tag.getString(key);
        //?} else
        //return tag.contains(key, Tag.TAG_STRING) ? Optional.of(tag.getString(key)) : Optional.empty();
    }

    public static Optional<CompoundTag> compound(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        return tag.getCompound(key);
        //?} else
        //return tag.contains(key, Tag.TAG_COMPOUND) ? Optional.of(tag.getCompound(key)) : Optional.empty();
    }
}
