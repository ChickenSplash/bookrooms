package dev.chickensplash.bookrooms.world;

import dev.chickensplash.bookrooms.Content;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.resources.ResourceKey;
import dev.chickensplash.bookrooms.loot.Gibberish;
import dev.chickensplash.bookrooms.world.layout.Codes;
import dev.chickensplash.bookrooms.world.layout.Seeded;
import dev.chickensplash.bookrooms.Bookrooms;
import dev.chickensplash.bookrooms.world.layout.Layout;
import dev.chickensplash.bookrooms.book.BookNestBlockEntity;
import dev.chickensplash.bookrooms.lantern.CopperLivingLanternBlock;
import dev.chickensplash.bookrooms.lantern.LivingLanternBlockEntity;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
//? if >1.21.1
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
//? if >=1.21 {
import net.minecraft.core.HolderSet;
import net.minecraft.tags.EnchantmentTags;
//?}
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
//? if >1.21.1
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.LecternBlock;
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
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
//? if >1.21.1
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
//? if >1.21.1
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Turns {@link Layout}'s block codes into vanilla blocks. */
public final class MazeChunkGenerator extends ChunkGenerator {
    /** The library chests' loot table (data/bookrooms/loot_table/chests/library.json). */
    //? if >=1.20.5 {
    private static final ResourceKey<LootTable> CHEST_LOOT = ResourceKey.create(Registries.LOOT_TABLE, Bookrooms.id("chests/library"));
    //?} else
    //private static final Identifier CHEST_LOOT = Bookrooms.id("chests/library");

    // (1.20.1's registry holds a codec, which must be this same one each time the game looks it up.)
    //? if >1.20.1 {
    public static final MapCodec<MazeChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    //?} else
    //public static final com.mojang.serialization.Codec<MazeChunkGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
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
        //? if >=1.21.9 {
        return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
        //?} else {
        /*// No copper before 1.21.9: the copper lanterns are plain ones (the rolls are the same, only the
        // block shown changes) and the iron chain is the chain (which the build names it there).
        return id.equals("iron_chain") ? Blocks.IRON_CHAIN : Blocks.LANTERN;
        *///?}
    }

    static synchronized BlockState[] states() {
        if (states != null) return states;
        BlockState[] s = new BlockState[Codes.CODES];
        s[Codes.AIR] = Blocks.AIR.defaultBlockState();
        s[Codes.BEDROCK] = Blocks.BEDROCK.defaultBlockState();
        s[Codes.FLOOR] = Blocks.SANDSTONE.defaultBlockState();
        s[Codes.STONE_FLOOR] = Blocks.STONE_BRICKS.defaultBlockState();
        s[Codes.WALL] = Blocks.BOOKSHELF.defaultBlockState();
        s[Codes.CEILING] = Blocks.BIRCH_PLANKS.defaultBlockState();
        s[Codes.OAK_CEILING] = Blocks.OAK_PLANKS.defaultBlockState();
        s[Codes.ENCHANTING_TABLE] = Blocks.ENCHANTING_TABLE.defaultBlockState();
        s[Codes.COBWEB] = Blocks.COBWEB.defaultBlockState();
        s[Codes.SPAWNER] = Blocks.SPAWNER.defaultBlockState();
        s[Codes.BIRCH_SLAB] = Blocks.BIRCH_SLAB.defaultBlockState();
        s[Codes.BIRCH_SLAB_TOP] = Blocks.BIRCH_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        s[Codes.SANDSTONE_RAIL] = Blocks.SANDSTONE_WALL.defaultBlockState();
        s[Codes.STONE_BRICK_RAIL] = Blocks.STONE_BRICK_WALL.defaultBlockState();
        s[Codes.OAK_FENCE] = Blocks.OAK_FENCE.defaultBlockState();
        s[Codes.CHAIN] = copper("iron_chain").defaultBlockState();
        s[Codes.LANTERN] = lantern(Blocks.LANTERN);
        s[Codes.SOUL_LANTERN] = lantern(Blocks.SOUL_LANTERN);
        s[Codes.COPPER_LANTERN] = lantern(copper("copper_lantern"));
        s[Codes.EXPOSED_COPPER_LANTERN] = lantern(copper("exposed_copper_lantern"));
        s[Codes.WEATHERED_COPPER_LANTERN] = lantern(copper("weathered_copper_lantern"));
        s[Codes.OXIDIZED_COPPER_LANTERN] = lantern(copper("oxidized_copper_lantern"));
        s[Codes.CHAINWARDEN_LANTERN] = lantern(Content.chainwardenLantern());
        s[Codes.SOULWICK_LANTERN] = lantern(Content.soulwickLantern());
        for (int stage = 0; stage < 4; stage++) {
            s[Codes.MARIONETTE_LANTERN + stage] = lantern(Content.marionetteLantern()).setValue(CopperLivingLanternBlock.STAGE, stage);
        }
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int d = 0; d < 4; d++) {
            s[Codes.OAK_STAIR + d] = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Codes.BIRCH_STAIR + d] = Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Codes.SANDSTONE_STAIR + d] = Blocks.SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Codes.BIRCH_STAIR_TOP + d] = Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
            s[Codes.LECTERN + d] = Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, dirs[d])
                .setValue(LecternBlock.HAS_BOOK, true);
            s[Codes.STONE_BRICK_STAIR + d] = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            s[Codes.STONE_BRICK_STAIR_TOP + d] = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
            s[Codes.CHEST + d] = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, dirs[d]);
            s[Codes.CHISELED + d] = Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dirs[d]);
            s[Codes.OAK_STAIR_TOP + d] = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
            s[Codes.SANDSTONE_STAIR_TOP + d] = Blocks.SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d])
                .setValue(StairBlock.HALF, Half.TOP);
        }
        states = s;
        return states;
    }

    /** Worn stone: cobblestone, mossy cobblestone, mossy stone bricks and cracked stone bricks, as blocks, stairs and walls. */
    private static final Block[][] WORN = {
        {Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_WALL},
        {Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_WALL},
        {Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_WALL},
        {Blocks.CRACKED_STONE_BRICKS, null, null}};

    /**
     * Stone brick blocks, stairs and walls: 2 in 10 are one of the worn kinds instead, scattered at random,
     * keeping their shape. Cracked stone bricks come as full blocks only, so a stair or wall that rolls
     * them stays stone brick.
     */
    private static BlockState worn(BlockState state, long seed, int x, int y, int z) {
        SplittableRandom r = Seeded.random(seed, x, z, y, 18);
        if (r.nextInt(10) >= 2) return state;
        int shape = state.is(Blocks.STONE_BRICK_STAIRS) ? 1 : state.is(Blocks.STONE_BRICK_WALL) ? 2 : 0;
        Block to = WORN[r.nextInt(4)][shape];
        return to == null ? state : to.withPropertiesOf(state);
    }

    @Override
    //? if >1.20.1 {
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }
    //?} else {
    /*protected com.mojang.serialization.Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }
    *///?}

    //? if >1.21.1 {
    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState,
            StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes) {
        build(chunk, region);
        return CompletableFuture.completedFuture(chunk);
    }
    //?} else {
    /*// Before 26.1 the noise step has no seed, so the maze goes in at the surface step, the next one.
    @Override
    //? if >1.20.1 {
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structures, ChunkAccess chunk) {
    //?} else
    //public CompletableFuture<ChunkAccess> fillFromNoise(java.util.concurrent.Executor executor, Blender blender, RandomState randomState, StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk) {
        build(chunk, region);
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, net.minecraft.world.level.biome.BiomeManager biomes,
            StructureManager structures, ChunkAccess chunk, net.minecraft.world.level.levelgen.GenerationStep.Carving step) {}

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        // As getBaseColumn: the bedrock roof is the top block, solid.
        return Layout.TOP + 1;
    }
    *///?}

    /** The maze in this chunk, its block entities and its heightmaps. */
    private static void build(ChunkAccess chunk, WorldGenRegion region) {
        BlockState[] s = states();
        long seed = region.getSeed();
        //? if >1.21.1 {
        Heightmap ocean = chunk.getHeightmap(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getHeightmap(Heightmap.Types.WORLD_SURFACE_WG);
        //?} else {
        /*Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        *///?}
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = baseX + dx, z = baseZ + dz;
                byte[] column = Layout.column(seed, x, z);
                int corner = Layout.openingCorner(seed, x, z);
                for (int y = 0; y < Layout.HEIGHT; y++) {
                    if (column[y] == Codes.AIR) continue;
                    BlockState state = s[column[y]];
                    if (Codes.isStoneBrick(column[y])) state = worn(state, seed, x, y, z);
                    if (Codes.isChiseled(column[y])) {
                        chiseled(chunk, region, seed, pos.set(x, y, z).immutable(), state);
                        state = chunk.getBlockState(pos);
                    } else if (column[y] == Codes.WALL && nest(chunk, seed, pos.set(x, y, z))) {
                        state = chunk.getBlockState(pos);
                    } else {
                        set(chunk, pos.set(x, y, z), state);
                        if (corner != 0 && Codes.isTopStair(column[y])) {
                            // The stairs round a hole turn its corners as inner corners: only the quarter towards the hole is open.
                            set(chunk, pos, state.setValue(StairBlock.SHAPE, corner == 1 ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT));
                        } else if (Codes.isRail(column[y]) || column[y] == Codes.OAK_FENCE) {
                            // Walls join up with their neighbours once the chunk is finished, as placed ones would.
                            chunk.markPosForPostProcessing(pos.immutable());
                        } else if (Codes.isLivingLantern(column[y])) {
                            chunk.setBlockEntity(new LivingLanternBlockEntity(pos.immutable(), state));
                        } else if (column[y] == Codes.ENCHANTING_TABLE) {
                            chunk.setBlockEntity(new EnchantingTableBlockEntity(pos.immutable(), state));
                        } else if (Codes.isLectern(column[y])) {
                            LecternBlockEntity lectern = new LecternBlockEntity(pos.immutable(), state);
                            lectern.setBook(Gibberish.book(Seeded.random(seed, x, z, y, 15)));
                            chunk.setBlockEntity(lectern);
                        } else if (Codes.isChest(column[y])) {
                            // A loot-table chest: it rolls the mod's own table when first opened (the stronghold
                            // library's books and paper, and written books of gibberish).
                            ChestBlockEntity chest = new ChestBlockEntity(pos.immutable(), state);
                            //? if >=1.20.5 {
                            chest.setLootTable(CHEST_LOOT);
                            chest.setLootTableSeed(Seeded.random(seed, x, z, y, 13).nextLong());
                            //?} else
                            //chest.setLootTable(CHEST_LOOT, Seeded.random(seed, x, z, y, 13).nextLong());
                            chunk.setBlockEntity(chest);
                        } else if (column[y] == Codes.SPAWNER) {
                            SpawnerBlockEntity spawner = new SpawnerBlockEntity(pos.immutable(), state);
                            RandomSource random = RandomSource.create(Seeded.random(seed, x, z, y, 22).nextLong());
                            //? if >1.21.1
                            spawner.setEntityId(EntityTypes.CAVE_SPIDER, random);
                            //? else
                            //spawner.setEntityId(net.minecraft.world.entity.EntityType.CAVE_SPIDER, random);
                            chunk.setBlockEntity(spawner);
                        }
                    }
                    ocean.update(dx, y, dz, state);
                    surface.update(dx, y, dz, state);
                }
            }
        }
    }

    private static void set(ChunkAccess chunk, BlockPos pos, BlockState state) {
        //? if >1.21.1
        chunk.setBlockState(pos, state);
        //? else
        //chunk.setBlockState(pos, state, false);
    }

    /** 1 in this many bookshelves with an open face is a nest of 3 to 6 flying books (see {@link BookNestBlock}). */
    static final int NEST_ONE_IN = 375;

    /** Makes the bookshelf at pos a book nest if the seed says so and it has air (or a cobweb) beside it. */
    private static boolean nest(ChunkAccess chunk, long seed, BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        SplittableRandom r = Seeded.random(seed, x, z, y, 19);
        if (r.nextInt(NEST_ONE_IN) != 0) return false;
        boolean open = Codes.isClear(Layout.column(seed, x + 1, z)[y]) || Codes.isClear(Layout.column(seed, x - 1, z)[y])
            || Codes.isClear(Layout.column(seed, x, z + 1)[y]) || Codes.isClear(Layout.column(seed, x, z - 1)[y]);
        if (!open) return false;
        BlockState state = Content.nestBlock().defaultBlockState();
        set(chunk, pos, state);
        BookNestBlockEntity nest = new BookNestBlockEntity(pos.immutable(), state);
        nest.fill(3 + r.nextInt(4));
        chunk.setBlockEntity(nest);
        return true;
    }

    /** Plain book : enchanted book odds, as in a stronghold library chest (20 : 10). */
    static final int ENCHANTED_ONE_IN = 3;

    /**
     * A chiseled bookshelf with 1 to 6 books in random slots. Enchanted ones get the stronghold
     * library roll: enchanted as at level 30, from #minecraft:on_random_loot (so Mending, Frost
     * Walker and the curses can turn up). Rolled here, the same way every time for a given seed.
     */
    private static void chiseled(ChunkAccess chunk, WorldGenRegion region, long seed, BlockPos pos, BlockState state) {
        RandomSource random = RandomSource.create(Seeded.random(seed, pos.getX(), pos.getZ(), pos.getY(), 10).nextLong());
        //? if >=1.21 {
        Optional<HolderSet.Named<Enchantment>> pool =
            region.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.ON_RANDOM_LOOT);
        //?}
        List<Integer> slots = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
        Collections.shuffle(slots, new java.util.Random(random.nextLong()));
        int books = 1 + random.nextInt(6);
        ItemStack[] items = new ItemStack[6];
        for (int i = 0; i < books; i++) {
            ItemStack book = new ItemStack(Items.BOOK);
            if (random.nextInt(ENCHANTED_ONE_IN) == 0) {
                //? if >=1.21 {
                book = EnchantmentHelper.enchantItem(random, book, 30, region.registryAccess(), pool);
                //?} else
                //book = EnchantmentHelper.enchantItem(random, book, 30, true);
            }
            int slot = slots.get(i);
            items[slot] = book;
            state = state.setValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot), true);
        }
        set(chunk, pos, state);
        ChiseledBookShelfBlockEntity shelf = new ChiseledBookShelfBlockEntity(pos, state);
        //? if >1.21.1 {
        for (int slot = 0; slot < 6; slot++) {
            if (items[slot] != null) shelf.setItemNoUpdate(slot, items[slot]);
        }
        //?} else {
        /*// Its setItem moves the block in a level, and there is none yet: it takes them as from a save.
        net.minecraft.core.NonNullList<ItemStack> stacks = net.minecraft.core.NonNullList.withSize(6, ItemStack.EMPTY);
        for (int slot = 0; slot < 6; slot++) if (items[slot] != null) stacks.set(slot, items[slot]);
        //? if >=1.20.5 {
        shelf.loadWithComponents(net.minecraft.world.ContainerHelper.saveAllItems(new net.minecraft.nbt.CompoundTag(), stacks, true,
            region.registryAccess()), region.registryAccess());
        //?} else
        //shelf.load(net.minecraft.world.ContainerHelper.saveAllItems(new net.minecraft.nbt.CompoundTag(), stacks, true));
        *///?}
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
    //? if >1.21.1
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
    //? else
    //public net.minecraft.world.level.NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        // No seed here; only structure placement asks, and there are no structures. Walls left out.
        //? if >1.21.1 {
        NoiseColumn column = new NoiseColumn(0, Layout.HEIGHT);
        column.setSolid(0);
        column.setSolid(Layout.TOP);
        for (int l = 0; l < Layout.LEVELS; l++) {
            column.setSolid(Layout.floorY(l));
            column.setSolid(Layout.floorY(l) + 5);
        }
        return column;
        //?} else {
        /*BlockState[] states = new BlockState[Layout.HEIGHT];
        java.util.Arrays.fill(states, Blocks.AIR.defaultBlockState());
        states[0] = states[Layout.TOP] = Blocks.BEDROCK.defaultBlockState();
        for (int l = 0; l < Layout.LEVELS; l++) states[Layout.floorY(l)] = states[Layout.floorY(l) + 5] = Blocks.SANDSTONE.defaultBlockState();
        return new net.minecraft.world.level.NoiseColumn(0, states);
        *///?}
    }

    //? if >1.21.1 {
    @Override
    public void addDebugScreenInfo(BiConsumer<String, String> info, RandomState randomState, BlockPos pos,
            SamplerContext context) {
        info.accept("Bookrooms level", String.valueOf(Layout.levelOf(pos.getY()) + 1));
    }
    //?} else {
    /*@Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Bookrooms level: " + (Layout.levelOf(pos.getY()) + 1));
    }
    *///?}
}
