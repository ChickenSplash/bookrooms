package dev.chickensplash.bookrooms.world;

import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.world.layout.Zone;
import dev.chickensplash.bookrooms.world.layout.Zones;
import dev.chickensplash.bookrooms.world.layout.Layout;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.level.ServerLevel;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

/**
 * One biome per {@link Zone}, listed in the zones' order, so F3, /locate biome and
 * /execute if biome all name the zone. Needs the world seed, which a biome source isn't given,
 * so it reads the one {@link Generated} keeps as the server starts.
 */
public final class ZoneBiomeSource extends BiomeSource implements NoiseBiomeResolver {
    private static volatile boolean reportedBiomes;

    public static final MapCodec<ZoneBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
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
        return zones.get(Zones.zone(Generated.seed(), rx, rz, level).ordinal());
    }

    /**
     * Chunks saved under another name for the mod (Backrooms, before 0.9.0) name biomes that no longer
     * exist, which load as plains and so spawn plains mobs. Give any chunk like that its zone biomes back.
     */
    public static void restoreBiomes(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != Bookrooms.DIMENSION
            || !(level.getChunkSource().getGenerator().getBiomeSource() instanceof ZoneBiomeSource zones)) return;
        Set<Holder<Biome>> ours = zones.possibleBiomes();
        for (LevelChunkSection section : chunk.getSections()) {
            if (!section.getBiomes().maybeHas(biome -> !ours.contains(biome))) continue;
            chunk.fillBiomes(zones::getNoiseBiome);
            chunk.markUnsaved();
            if (!reportedBiomes) {
                reportedBiomes = true;
                Bookrooms.LOG.info("Giving chunks saved with other biomes their zone biomes back (first at {})", chunk.getPos());
            }
            return;
        }
    }
}
