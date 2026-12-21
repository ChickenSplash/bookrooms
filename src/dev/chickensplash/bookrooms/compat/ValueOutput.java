package dev.chickensplash.bookrooms.compat;

//? if <1.21.6 {
/*import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;

// Before 1.21.6, what the game's ValueOutput is for the mod's saving code, over a CompoundTag, so that code
// saves the same way on every version (the build points its imports here on those versions).
public final class ValueOutput {
    private final CompoundTag tag;
    private final DynamicOps<Tag> ops;

    public ValueOutput(CompoundTag tag, HolderLookup.Provider registries) {
        this.tag = tag;
        this.ops = RegistryOps.create(NbtOps.INSTANCE, registries);
    }

    public CompoundTag tag() {
        return tag;
    }

    public void putInt(String key, int value) {
        tag.putInt(key, value);
    }

    public void putByte(String key, byte value) {
        tag.putByte(key, value);
    }

    public void putFloat(String key, float value) {
        tag.putFloat(key, value);
    }

    public void putDouble(String key, double value) {
        tag.putDouble(key, value);
    }

    public void putBoolean(String key, boolean value) {
        tag.putBoolean(key, value);
    }

    public void putString(String key, String value) {
        tag.putString(key, value);
    }

    public <T> void store(String key, Codec<T> codec, T value) {
        codec.encodeStart(ops, value).result().ifPresent(encoded -> tag.put(key, encoded));
    }

    public <T> void storeNullable(String key, Codec<T> codec, T value) {
        if (value != null) store(key, codec, value);
    }
}
*///?}
