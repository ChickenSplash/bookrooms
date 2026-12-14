package dev.chickensplash.bookrooms;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Turns {@link Layout}'s block codes into vanilla blocks. */
public final class MazeChunkGenerator extends ChunkGenerator {
    public static final MapCodec<MazeChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource))
        .apply(i, MazeChunkGenerator::new));


    private static BlockState[] states;

    public MazeChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    private static BlockState lantern(Block block) {
        return block.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static Block copper(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
    }

    static synchronized BlockState[] states() {
        if (states != null) return states;
        BlockState[] s = new BlockState[Layout.CODES];
        s[Layout.AIR] = Blocks.AIR.defaultBlockState();
        s[Layout.BEDROCK] = Blocks.BEDROCK.defaultBlockState();
        s[Layout.FLOOR] = Blocks.SANDSTONE.defaultBlockState();
        s[Layout.STONE_FLOOR] = Blocks.STONE_BRICKS.defaultBlockState();
        s[Layout.WALL] = Blocks.BOOKSHELF.defaultBlockState();
        s[Layout.CEILING] = Blocks.BIRCH_PLANKS.defaultBlockState();
        s[Layout.OAK_CEILING] = Blocks.OAK_PLANKS.defaultBlockState();
        s[Layout.ENCHANTING_TABLE] = Blocks.ENCHANTING_TABLE.defaultBlockState();
        s[Layout.SANDSTONE_RAIL] = Blocks.SANDSTONE_WALL.defaultBlockState();
        s[Layout.STONE_BRICK_RAIL] = Blocks.STONE_BRICK_WALL.defaultBlockState();
        s[Layout.LANTERN] = lantern(Blocks.LANTERN);
        s[Layout.SOUL_LANTERN] = lantern(Blocks.SOUL_LANTERN);
        s[Layout.COPPER_LANTERN] = lantern(copper("copper_lantern"));
        s[Layout.EXPOSED_COPPER_LANTERN] = lantern(copper("exposed_copper_lantern"));
        s[Layout.WEATHERED_COPPER_LANTERN] = lantern(copper("weathered_copper_lantern"));
        s[Layout.OXIDIZED_COPPER_LANTERN] = lantern(copper("oxidized_copper_lantern"));
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int d = 0; d < 4; d++) {
            s[Layout.OAK_STAIR + d] = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Layout.BIRCH_STAIR + d] = Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Layout.SANDSTONE_STAIR + d] = Blocks.SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Layout.BIRCH_STAIR_TOP + d] = Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
            s[Layout.LECTERN + d] = Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, dirs[d])
                .setValue(LecternBlock.HAS_BOOK, true);
            s[Layout.STONE_BRICK_STAIR + d] = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Layout.STONE_BRICK_STAIR_TOP + d] = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
            s[Layout.CHEST + d] = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, dirs[d]);
            s[Layout.CHISELED + d] = Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(ChiseledBookShelfBlock.FACING, dirs[d]);
            s[Layout.OAK_STAIR_TOP + d] = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
            s[Layout.SANDSTONE_STAIR_TOP + d] = Blocks.SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
        }
        states = s;
        return states;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState,
            StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes) {
        BlockState[] s = states();
        long seed = region.getSeed();
        Heightmap ocean = chunk.getHeightmap(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getHeightmap(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = baseX + dx, z = baseZ + dz;
                byte[] column = Layout.column(seed, x, z);
                int corner = Layout.openingCorner(seed, x, z);
                for (int y = 0; y < Layout.HEIGHT; y++) {
                    if (column[y] == Layout.AIR) continue;
                    BlockState state = s[column[y]];
                    if (Layout.isChiseled(column[y])) {
                        chiseled(chunk, region, seed, pos.set(x, y, z).immutable(), state);
                        state = chunk.getBlockState(pos);
                    } else {
                        chunk.setBlockState(pos.set(x, y, z), state);
                        if (corner != 0 && Layout.isTopStair(column[y])) {
                            // The stairs under a hole's railing turn its corners with only the outside quarter hanging down.
                            chunk.setBlockState(pos, state.setValue(StairBlock.SHAPE, corner == 1 ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT));
                        } else if (Layout.isRail(column[y])) {
                            // Walls join up with their neighbours once the chunk is finished, as placed ones would.
                            chunk.markPosForPostProcessing(pos.immutable());
                        } else if (column[y] == Layout.ENCHANTING_TABLE) {
                            chunk.setBlockEntity(new EnchantingTableBlockEntity(pos.immutable(), state));
                        } else if (Layout.isLectern(column[y])) {
                            LecternBlockEntity lectern = new LecternBlockEntity(pos.immutable(), state);
                            lectern.setBook(Gibberish.book(Layout.random(seed, x, z, y, 15)));
                            chunk.setBlockEntity(lectern);
                        } else if (Layout.isChest(column[y])) {
                            // A vanilla loot-table chest: it rolls the stronghold library table when first opened.
                            ChestBlockEntity chest = new ChestBlockEntity(pos.immutable(), state);
                            chest.setLootTable(BuiltInLootTables.STRONGHOLD_LIBRARY);
                            chest.setLootTableSeed(Layout.random(seed, x, z, y, 13).nextLong());
                            chunk.setBlockEntity(chest);
                        }
                    }
                    ocean.update(dx, y, dz, state);
                    surface.update(dx, y, dz, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    /** Plain book : enchanted book odds, as in a stronghold library chest (20 : 10). */
    static final int ENCHANTED_ONE_IN = 3;

    /**
     * A chiseled bookshelf with 1 to 6 books in random slots. Enchanted ones get the stronghold
     * library roll: enchanted as at level 30, from #minecraft:on_random_loot (so Mending, Frost
     * Walker and the curses can turn up). Rolled here, the same way every time for a given seed.
     */
    private static void chiseled(ChunkAccess chunk, WorldGenRegion region, long seed, BlockPos pos, BlockState state) {
        RandomSource random = RandomSource.create(Layout.random(seed, pos.getX(), pos.getZ(), pos.getY(), 10).nextLong());
        Optional<HolderSet.Named<Enchantment>> pool =
            region.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.ON_RANDOM_LOOT);
        List<Integer> slots = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
        Collections.shuffle(slots, new java.util.Random(random.nextLong()));
        int books = 1 + random.nextInt(6);
        ItemStack[] items = new ItemStack[6];
        for (int i = 0; i < books; i++) {
            ItemStack book = new ItemStack(Items.BOOK);
            if (random.nextInt(ENCHANTED_ONE_IN) == 0) {
                book = EnchantmentHelper.enchantItem(random, book, 30, region.registryAccess(), pool);
            }
            int slot = slots.get(i);
            items[slot] = book;
            state = state.setValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot), true);
        }
        chunk.setBlockState(pos, state);
        ChiseledBookShelfBlockEntity shelf = new ChiseledBookShelfBlockEntity(pos, state);
        for (int slot = 0; slot < 6; slot++) {
            if (items[slot] != null) shelf.setItemNoUpdate(slot, items[slot]);
        }
        chunk.setBlockEntity(shelf);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {}

    @Override
    public int getGenDepth() {
        return Layout.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return 0;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return 2;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        // No seed here; only structure placement asks, and there are no structures. Walls left out.
        NoiseColumn column = new NoiseColumn(0, Layout.HEIGHT);
        column.setSolid(0);
        column.setSolid(Layout.TOP);
        for (int l = 0; l < Layout.LEVELS; l++) {
            column.setSolid(Layout.floorY(l));
            column.setSolid(Layout.floorY(l) + 5);
        }
        return column;
    }

    @Override
    public void addDebugScreenInfo(BiConsumer<String, String> info, RandomState randomState, BlockPos pos,
            SamplerContext context) {
        info.accept("Bookrooms level", String.valueOf(Layout.levelOf(pos.getY()) + 1));
    }
}
