package dev.chickensplash.bookrooms;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

/**
 * One biome per {@link Layout.Zone}, listed in the zones' order, so F3, /locate biome and
 * /execute if biome all name the zone. Needs the world seed, which a biome source isn't given,
 * so it reads the one {@link Bookrooms} saves as the server starts.
 */
public final class ZoneBiomeSource extends BiomeSource implements NoiseBiomeResolver {
    public static final MapCodec<ZoneBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.listOf().fieldOf("zones").forGetter(s -> s.zones))
        .apply(i, ZoneBiomeSource::new));

    private final List<Holder<Biome>> zones;

    public ZoneBiomeSource(List<Holder<Biome>> zones) {
        if (zones.size() != Layout.Zone.values().length) {
            throw new IllegalArgumentException("Need " + Layout.Zone.values().length + " zone biomes, got " + zones.size());
        }
        this.zones = zones;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return zones.stream();
    }

    @Override
    public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
        return this;
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz) {
        // Biome cells are 4 high and levels 6, so a cell is given to the level its middle is in
        // (its bottom block often belongs to the level below).
        int level = Layout.levelOf((qy << 2) + 2);
        int rx = Math.floorDiv(qx << 2, Layout.REGION), rz = Math.floorDiv(qz << 2, Layout.REGION);
        return zones.get(Layout.zone(Bookrooms.seed(), rx, rz, level).ordinal());
    }
}
