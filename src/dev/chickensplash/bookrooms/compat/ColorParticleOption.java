package dev.chickensplash.bookrooms.compat;

// Before 1.20.5 only: the game's ColorParticleOption came in 1.20.5. The mod's glyph particle takes this in its
// place there (stonecutter.gradle.kts swaps the import): a particle type's options of one colour.
//? if <1.20.5 {
/*import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

public record ColorParticleOption(ParticleType<ColorParticleOption> type, int argb) implements ParticleOptions {
    public static ColorParticleOption create(ParticleType<ColorParticleOption> type, int argb) {
        return new ColorParticleOption(type, argb);
    }

    public static Codec<ColorParticleOption> codec(ParticleType<ColorParticleOption> type) {
        return Codec.INT.xmap(argb -> new ColorParticleOption(type, argb), ColorParticleOption::argb).fieldOf("color").codec();
    }

    // How the particle command and the network read it: the colour as one number.
    public static final ParticleOptions.Deserializer<ColorParticleOption> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public ColorParticleOption fromCommand(ParticleType<ColorParticleOption> type, StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            return new ColorParticleOption(type, reader.readInt());
        }

        @Override
        public ColorParticleOption fromNetwork(ParticleType<ColorParticleOption> type, FriendlyByteBuf buf) {
            return new ColorParticleOption(type, buf.readInt());
        }
    };

    @Override
    public ParticleType<ColorParticleOption> getType() {
        return type;
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeInt(argb);
    }

    @Override
    public String writeToString() {
        return BuiltInRegistries.PARTICLE_TYPE.getKey(type) + " " + argb;
    }

    public float getAlpha() {
        return (argb >>> 24) / 255f;
    }

    public float getRed() {
        return (argb >> 16 & 255) / 255f;
    }

    public float getGreen() {
        return (argb >> 8 & 255) / 255f;
    }

    public float getBlue() {
        return (argb & 255) / 255f;
    }
}
*///?}
