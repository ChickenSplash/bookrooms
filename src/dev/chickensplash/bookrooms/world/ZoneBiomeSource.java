package dev.chickensplash.bookrooms.world;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.world.layout.Zone;
import dev.chickensplash.bookrooms.world.layout.Zones;
import dev.chickensplash.bookrooms.world.layout.Layout;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
//? if >1.21.1
import net.minecraft.world.level.biome.NoiseBiomeResolver;

/**
 * One biome per {@link Zone}, listed in the zones' order, so F3, /locate biome and
 * /execute if biome all name the zone. Needs the world seed, which a biome source isn't given,
 * so it reads the one {@link Generated} keeps as the server starts.
 */
//? if >1.21.1
public final class ZoneBiomeSource extends BiomeSource implements NoiseBiomeResolver {
//? else
//public final class ZoneBiomeSource extends BiomeSource {
    // (1.20.1's registry holds a codec, which must be this same one each time the game looks it up.)
    //? if >1.20.1 {
    public static final MapCodec<ZoneBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    //?} else
    //public static final com.mojang.serialization.Codec<ZoneBiomeSource> CODEC = RecordCodecBuilder.create(i -> i.group(
            Biome.CODEC.listOf().fieldOf("zones").forGetter(s -> s.zones))
        .apply(i, ZoneBiomeSource::new));

    private final List<Holder<Biome>> zones;

    public ZoneBiomeSource(List<Holder<Biome>> zones) {
        if (zones.size() != Zone.values().length) {
            throw new IllegalArgumentException("Need " + Zone.values().length + " zone biomes, got " + zones.size());
        }
        this.zones = zones;
    }

    @Override
    //? if >1.20.1 {
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }
    //?} else {
    /*protected com.mojang.serialization.Codec<? extends BiomeSource> codec() {
        return CODEC;
    }
    *///?}

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return zones.stream();
    }

    //? if >1.21.1 {
    @Override
    public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
        return this;
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz) {
    //?} else {
    /*@Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
    *///?}
        // Biome cells are 4 high and levels 6, so a cell is given to the level its middle is in
        // (its bottom block often belongs to the level below).
        int level = Layout.levelOf((qy << 2) + 2);
        int rx = Math.floorDiv(qx << 2, Layout.REGION), rz = Math.floorDiv(qz << 2, Layout.REGION);
        return zones.get(Zones.zone(Generated.seed(), rx, rz, level).ordinal());
    }
}
