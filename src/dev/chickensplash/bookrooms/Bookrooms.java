package dev.chickensplash.bookrooms;

import dev.chickensplash.bookrooms.mob.ArchivistEntity;
import dev.chickensplash.bookrooms.mob.Archivists;
import dev.chickensplash.bookrooms.mob.BookEntity;
import dev.chickensplash.bookrooms.mob.BookNestBlock;
import dev.chickensplash.bookrooms.mob.BookNestBlockEntity;
import dev.chickensplash.bookrooms.mob.BookNestItem;
import dev.chickensplash.bookrooms.mob.ChainwardenEntity;
import dev.chickensplash.bookrooms.mob.CopperLivingLanternBlock;
import dev.chickensplash.bookrooms.mob.LivingLanternBlock;
import dev.chickensplash.bookrooms.mob.LivingLanternBlockEntity;
import dev.chickensplash.bookrooms.mob.MarionetteEntity;
import dev.chickensplash.bookrooms.mob.SoulLivingLanternBlock;
import dev.chickensplash.bookrooms.mob.SoulwickEntity;
import dev.chickensplash.bookrooms.mob.Nests;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.IntegerArgument;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Bookrooms: registers the maze generator and zone biomes, runs the lantern portals (see
 * {@link Portals}), spawns the odd enderman near players inside, and adds /bookrooms. Loader-free:
 * the Fabric and NeoForge entry points (fabric/ and neoforge/) register the codecs under
 * {@link #GENERATOR} and {@link #BIOMES} and the block from {@link #createPortalBlock()} under
 * {@link #PORTAL}, and pass their events on to the methods here.
 */
public final class Bookrooms {
    public static final String ID = "bookrooms";
    public static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ID);
    public static final ResourceKey<Level> DIMENSION =
        ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(ID, "bookrooms"));

    /** Endermen: a try every this many ticks per player, with this chance, while fewer than MAX are within RANGE. */
    private static final int ENDERMAN_EVERY = 200;
    private static final int ENDERMAN_ONE_IN = 3;
    private static final int ENDERMAN_MAX = 2;
    private static final double ENDERMAN_RANGE = 48;

    private static volatile long seed;
    private static volatile boolean reportedBiomes;

    private final Portals portals = new Portals();

    /** The chunk generator and biome source codecs, and the ids each loader registers them under. */
    public static final Identifier GENERATOR = Identifier.fromNamespaceAndPath(ID, "maze");
    public static final Identifier BIOMES = Identifier.fromNamespaceAndPath(ID, "zones");
    /** The portal block's id. */
    public static final Identifier PORTAL = Identifier.fromNamespaceAndPath(ID, "portal");

    /** The loot function that writes a book of gibberish (see {@link GibberishFunction}) and the chests' loot table that uses it. */
    public static final Identifier GIBBERISH = Identifier.fromNamespaceAndPath(ID, "gibberish");
    /** The enchantment effect that freezes what was hit (see {@link FreezeEffect}); Frostbite uses it. */
    public static final Identifier FREEZE = Identifier.fromNamespaceAndPath(ID, "freeze");
    /** The enchantment that only an enchanted book can hold, and that turns the book into a flying one when used (see {@link #awaken}). */
    public static final ResourceKey<net.minecraft.world.item.enchantment.Enchantment> AWAKENING =
        ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(ID, "awakening"));
    public static final ResourceKey<net.minecraft.world.level.storage.loot.LootTable> CHEST_LOOT =
        ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(ID, "chests/library"));

    private static PortalBlock portalBlock;

    /** The flying book's id (see {@link BookEntity}). */
    public static final Identifier BOOK = Identifier.fromNamespaceAndPath(ID, "book");
    private static EntityType<BookEntity> bookType;

    /** Each loader calls this once, while entity types are being registered. */
    public EntityType<BookEntity> createBookType() {
        return bookType = EntityType.Builder.of(BookEntity::new, MobCategory.CREATURE)
            .sized(0.5f, 0.35f)
            .eyeHeight(0.2f)
            .clientTrackingRange(8)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, BOOK));
    }

    /** The Archivist's id (see {@link ArchivistEntity}). */
    public static final Identifier ARCHIVIST = Identifier.fromNamespaceAndPath(ID, "archivist");
    private static EntityType<ArchivistEntity> archivistType;

    /** Each loader calls this once, while entity types are being registered. */
    public EntityType<ArchivistEntity> createArchivistType() {
        return archivistType = EntityType.Builder.of(ArchivistEntity::new, MobCategory.MONSTER)
            .sized(ArchivistEntity.WIDTH, ArchivistEntity.HEIGHT)
            .eyeHeight(2.55f)
            .clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, ARCHIVIST));
    }

    public static EntityType<ArchivistEntity> archivistType() {
        return archivistType;
    }

    /**
     * The living lanterns (see {@link LivingLanternBlock}): three mobs, the Chainwarden, the Marionette and the
     * Soulwick, each with the lantern it sleeps as, a block with its item; one block entity type serves all three lanterns.
     */
    public static final Identifier CHAINWARDEN = Identifier.fromNamespaceAndPath(ID, "chainwarden");
    public static final Identifier MARIONETTE = Identifier.fromNamespaceAndPath(ID, "marionette");
    public static final Identifier CHAINWARDEN_LANTERN = Identifier.fromNamespaceAndPath(ID, "chainwarden_lantern");
    public static final Identifier MARIONETTE_LANTERN = Identifier.fromNamespaceAndPath(ID, "marionette_lantern");
    public static final Identifier SOULWICK = Identifier.fromNamespaceAndPath(ID, "soulwick");
    public static final Identifier SOULWICK_LANTERN = Identifier.fromNamespaceAndPath(ID, "soulwick_lantern");
    public static final Identifier SOULWICK_EGG = Identifier.fromNamespaceAndPath(ID, "soulwick_spawn_egg");
    public static final Identifier LIVING_LANTERN = Identifier.fromNamespaceAndPath(ID, "living_lantern");
    public static final Identifier CHAINWARDEN_EGG = Identifier.fromNamespaceAndPath(ID, "chainwarden_spawn_egg");
    public static final Identifier MARIONETTE_EGG = Identifier.fromNamespaceAndPath(ID, "marionette_spawn_egg");
    private static EntityType<ChainwardenEntity> chainwardenType;
    private static EntityType<MarionetteEntity> marionetteType;
    private static LivingLanternBlock chainwardenLantern;
    private static CopperLivingLanternBlock marionetteLantern;
    private static EntityType<SoulwickEntity> soulwickType;
    private static SoulLivingLanternBlock soulwickLantern;
    private static BlockEntityType<LivingLanternBlockEntity> lanternType;

    /** Each loader calls these once, while entity types are being registered. */
    public EntityType<ChainwardenEntity> createChainwardenType() {
        return chainwardenType = EntityType.Builder.of(ChainwardenEntity::new, MobCategory.MONSTER)
            .sized(ChainwardenEntity.WIDTH, ChainwardenEntity.HEIGHT)
            .clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, CHAINWARDEN));
    }

    public EntityType<MarionetteEntity> createMarionetteType() {
        return marionetteType = EntityType.Builder.of(MarionetteEntity::new, MobCategory.MONSTER)
            .sized(MarionetteEntity.WIDTH, MarionetteEntity.HEIGHT)
            .eyeHeight(MarionetteEntity.EYE_HEIGHT)
            .clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, MARIONETTE));
    }

    public EntityType<SoulwickEntity> createSoulwickType() {
        return soulwickType = EntityType.Builder.of(SoulwickEntity::new, MobCategory.MONSTER)
            .sized(SoulwickEntity.WIDTH, SoulwickEntity.HEIGHT)
            .eyeHeight(SoulwickEntity.EYE_HEIGHT)
            .clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, SOULWICK));
    }

    public static EntityType<SoulwickEntity> soulwickType() {
        return soulwickType;
    }

    public static EntityType<ChainwardenEntity> chainwardenType() {
        return chainwardenType;
    }

    public static EntityType<MarionetteEntity> marionetteType() {
        return marionetteType;
    }

    /** Each loader calls these once, while blocks are being registered: each copies its lantern's properties, light and sound. */
    public LivingLanternBlock createChainwardenLantern() {
        return chainwardenLantern = new LivingLanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)
            .setId(ResourceKey.create(Registries.BLOCK, CHAINWARDEN_LANTERN)), Bookrooms::chainwardenType);
    }

    public CopperLivingLanternBlock createMarionetteLantern() {
        var copper = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("copper_lantern"));
        return marionetteLantern = new CopperLivingLanternBlock(BlockBehaviour.Properties.ofFullCopy(copper)
            .setId(ResourceKey.create(Registries.BLOCK, MARIONETTE_LANTERN)), Bookrooms::marionetteType);
    }

    public SoulLivingLanternBlock createSoulwickLantern() {
        return soulwickLantern = new SoulLivingLanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_LANTERN)
            .setId(ResourceKey.create(Registries.BLOCK, SOULWICK_LANTERN)), Bookrooms::soulwickType);
    }

    public static SoulLivingLanternBlock soulwickLantern() {
        return soulwickLantern;
    }

    public static LivingLanternBlock chainwardenLantern() {
        return chainwardenLantern;
    }

    public static CopperLivingLanternBlock marionetteLantern() {
        return marionetteLantern;
    }

    /** Each loader calls this for each of the three lanterns, while items are being registered. */
    public Item createLanternItem(Identifier id, LivingLanternBlock block) {
        Item item = new net.minecraft.world.item.BlockItem(block, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix());
        Item.BY_BLOCK.put(block, item);
        return item;
    }

    /** Each loader calls this once, while block entity types are being registered. */
    public BlockEntityType<LivingLanternBlockEntity> createLanternType() {
        return lanternType = new BlockEntityType<>(LivingLanternBlockEntity::new, Set.of(chainwardenLantern, marionetteLantern, soulwickLantern));
    }

    public static BlockEntityType<LivingLanternBlockEntity> lanternType() {
        return lanternType;
    }

    public static EntityType<BookEntity> bookType() {
        return bookType;
    }

    /** Each loader calls this once, while blocks are being registered (blocks can't be made at any other time). */
    public PortalBlock createPortalBlock() {
        return portalBlock = new PortalBlock(portals);
    }

    public static PortalBlock portalBlock() {
        return portalBlock;
    }

    /** The book nest: a block, its item, its block entity and the item component that carries its books (see {@link BookNestBlock}). */
    public static final Identifier BOOK_EGG = Identifier.fromNamespaceAndPath(ID, "book_spawn_egg");
    public static final Identifier ARCHIVIST_EGG = Identifier.fromNamespaceAndPath(ID, "archivist_spawn_egg");

    /**
     * A coloured glyph: the enchanting table's glyph particle, tinted (the client draws it with the game's own
     * glyph particle, then colours it: client/mixin/ParticleResourcesMixin). The staff shows a player's own
     * books and nests with glyphs in their ribbon colours.
     */
    public static final Identifier GLYPH = Identifier.fromNamespaceAndPath(ID, "glyph");
    private static net.minecraft.core.particles.ParticleType<net.minecraft.core.particles.ColorParticleOption> glyphType;

    /** Each loader calls this once, while particle types are being registered. */
    public net.minecraft.core.particles.ParticleType<net.minecraft.core.particles.ColorParticleOption> createGlyphType() {
        return glyphType = new net.minecraft.core.particles.ParticleType<>(false) {
            @Override
            public com.mojang.serialization.MapCodec<net.minecraft.core.particles.ColorParticleOption> codec() {
                return net.minecraft.core.particles.ColorParticleOption.codec(this);
            }

            @Override
            public net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.particles.ColorParticleOption> streamCodec() {
                return net.minecraft.core.particles.ColorParticleOption.streamCodec(this);
            }
        };
    }

    /** A glyph of this colour (RGB). */
    public static net.minecraft.core.particles.ColorParticleOption glyph(int rgb) {
        return net.minecraft.core.particles.ColorParticleOption.create(glyphType, 0xFF000000 | rgb);
    }

    /** The recipe type of a craft with the book staff (see {@link dev.chickensplash.bookrooms.mob.BookStaffRecipe}). */
    public static final Identifier STAFF_RECIPE = Identifier.fromNamespaceAndPath(ID, "book_staff");

    /** Each loader calls this once, while recipe serializers are being registered. */
    public net.minecraft.world.item.crafting.RecipeSerializer<dev.chickensplash.bookrooms.mob.BookStaffRecipe> createStaffRecipeSerializer() {
        return dev.chickensplash.bookrooms.mob.BookStaffRecipe.serializer = new net.minecraft.world.item.crafting.RecipeSerializer<>(
            dev.chickensplash.bookrooms.mob.BookStaffRecipe.MAP_CODEC, dev.chickensplash.bookrooms.mob.BookStaffRecipe.STREAM_CODEC);
    }

    /** The book staff's id (see {@link dev.chickensplash.bookrooms.mob.BookStaffItem}). */
    public static final Identifier BOOK_STAFF = Identifier.fromNamespaceAndPath(ID, "book_staff");

    /** Each loader calls this once, while items are being registered: 250 uses, as an iron tool; enchantable as one too. */
    public Item createBookStaff() {
        return new dev.chickensplash.bookrooms.mob.BookStaffItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, BOOK_STAFF))
            .durability(250).enchantable(14).rarity(net.minecraft.world.item.Rarity.RARE));
    }

    /** The book staff's menu of a player's books (see {@link dev.chickensplash.bookrooms.mob.BooksMenu}). */
    public static final Identifier BOOKS_MENU = Identifier.fromNamespaceAndPath(ID, "books");

    /**
     * The Soulwick's own sounds (assets/bookrooms/sounds.json says which files they play: for now the game's Soul
     * Speed whooshes at full volume, where the game's own soul escape plays them at a quarter). Swap the files
     * there to give it new ones, with no code change.
     */
    public static final net.minecraft.sounds.SoundEvent SOULWICK_AMBIENT = sound("entity.soulwick.ambient"),
        SOULWICK_HURT = sound("entity.soulwick.hurt"), SOULWICK_DEATH = sound("entity.soulwick.death"),
        SOULWICK_CLAW = sound("entity.soulwick.claw"), SOULWICK_STIR = sound("entity.soulwick.stir");
    /** Every sound of the mod's own, for the loaders to register. */
    public static final List<net.minecraft.sounds.SoundEvent> SOUNDS = List.of(SOULWICK_AMBIENT, SOULWICK_HURT, SOULWICK_DEATH, SOULWICK_CLAW, SOULWICK_STIR);

    private static net.minecraft.sounds.SoundEvent sound(String name) {
        return net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(ID, name));
    }
    private static net.minecraft.world.inventory.MenuType<dev.chickensplash.bookrooms.mob.BooksMenu> booksMenu;

    /**
     * Each loader calls this once, while menu types are being registered. The game keeps MenuType's constructor
     * private and its factory interface package-private, and each loader opens them its own way, so the menu
     * type is made by reflection here, which works under all three: a proxy stands in for the factory.
     */
    @SuppressWarnings("unchecked")
    public net.minecraft.world.inventory.MenuType<dev.chickensplash.bookrooms.mob.BooksMenu> createBooksMenu() {
        Class<?> type = net.minecraft.world.inventory.MenuType.class;
        try {
            Class<?> supplier = Class.forName(type.getName() + "$MenuSupplier", false, type.getClassLoader());
            Object factory = java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {supplier}, (proxy, method, args) ->
                switch (method.getName()) {
                    case "create" -> new dev.chickensplash.bookrooms.mob.BooksMenu((Integer) args[0], (net.minecraft.world.entity.player.Inventory) args[1]);
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> BOOKS_MENU.toString();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
            var constructor = type.getDeclaredConstructor(supplier, net.minecraft.world.flag.FeatureFlagSet.class);
            constructor.setAccessible(true);
            return booksMenu = (net.minecraft.world.inventory.MenuType<dev.chickensplash.bookrooms.mob.BooksMenu>)
                constructor.newInstance(factory, net.minecraft.world.flag.FeatureFlags.VANILLA_SET);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Couldn't make the book staff's menu type", e);
        }
    }

    public static net.minecraft.world.inventory.MenuType<dev.chickensplash.bookrooms.mob.BooksMenu> booksMenu() {
        return booksMenu;
    }

    /** A mob's spawn egg, made as the game makes its own. Every mob the mod adds has one (docs/development.md). */
    public Item createSpawnEgg(Identifier id, EntityType<?> type) {
        return new net.minecraft.world.item.SpawnEggItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).spawns(type));
    }

    /**
     * What the mod adds to a tab of the creative inventory (from CreativeModeTabMixin): its spawn eggs to
     * Spawn Eggs, the book staff to Tools and Utilities, and to Functional Blocks a book nest holding 3 books (an empty one would turn straight
     * back into a bookshelf) and the three living lanterns.
     */
    public static List<net.minecraft.world.item.ItemStack> creativeItems(Identifier tab) {
        if (!tab.getNamespace().equals("minecraft")) return List.of();
        var items = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        if (tab.getPath().equals("spawn_eggs")) {
            return List.of(new net.minecraft.world.item.ItemStack(items.getValue(ARCHIVIST_EGG)), new net.minecraft.world.item.ItemStack(items.getValue(BOOK_EGG)),
                new net.minecraft.world.item.ItemStack(items.getValue(CHAINWARDEN_EGG)), new net.minecraft.world.item.ItemStack(items.getValue(MARIONETTE_EGG)),
                new net.minecraft.world.item.ItemStack(items.getValue(SOULWICK_EGG)));
        }
        if (tab.getPath().equals("tools_and_utilities")) return List.of(new net.minecraft.world.item.ItemStack(items.getValue(BOOK_STAFF)));
        if (tab.getPath().equals("functional_blocks") && booksComponent != null) {
            var nest = new net.minecraft.world.item.ItemStack(items.getValue(NEST));
            nest.set(booksComponent, List.of(new net.minecraft.nbt.CompoundTag(), new net.minecraft.nbt.CompoundTag(), new net.minecraft.nbt.CompoundTag()));
            return List.of(nest, new net.minecraft.world.item.ItemStack(items.getValue(CHAINWARDEN_LANTERN)), new net.minecraft.world.item.ItemStack(items.getValue(MARIONETTE_LANTERN)),
                new net.minecraft.world.item.ItemStack(items.getValue(SOULWICK_LANTERN)));
        }
        return List.of();
    }

    public static final Identifier NEST = Identifier.fromNamespaceAndPath(ID, "book_nest");
    public static final Identifier BOOKS = Identifier.fromNamespaceAndPath(ID, "books");
    public static final com.mojang.serialization.Codec<List<net.minecraft.nbt.CompoundTag>> BOOKS_CODEC = net.minecraft.nbt.CompoundTag.CODEC.listOf();
    private static BookNestBlock nestBlock;
    private static BlockEntityType<BookNestBlockEntity> nestType;
    private static DataComponentType<List<net.minecraft.nbt.CompoundTag>> booksComponent;

    /** Each loader calls these once, each while its registry is being filled (blocks first). */
    public BookNestBlock createNestBlock() {
        return nestBlock = new BookNestBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BOOKSHELF)
            .setId(ResourceKey.create(Registries.BLOCK, NEST)));
    }

    public Item createNestItem() {
        Item item = new BookNestItem(nestBlock, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, NEST)).useBlockDescriptionPrefix());
        Item.BY_BLOCK.put(nestBlock, item);
        return item;
    }

    public BlockEntityType<BookNestBlockEntity> createNestType() {
        return nestType = new BlockEntityType<>(BookNestBlockEntity::new, Set.of(nestBlock));
    }

    public DataComponentType<List<net.minecraft.nbt.CompoundTag>> createBooksComponent() {
        return booksComponent = DataComponentType.<List<net.minecraft.nbt.CompoundTag>>builder().persistent(BOOKS_CODEC)
            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG.apply(ByteBufCodecs.list())).build();
    }

    public static BookNestBlock nestBlock() {
        return nestBlock;
    }

    public static BlockEntityType<BookNestBlockEntity> nestType() {
        return nestType;
    }

    public static DataComponentType<List<net.minecraft.nbt.CompoundTag>> booksComponent() {
        return booksComponent;
    }

    /** A bookshelf as far as portals, books and the alarm go: a plain one or a nest. */
    public static boolean isShelf(BlockState state) {
        return state.is(Blocks.BOOKSHELF) || state.is(nestBlock);
    }

    /** Whether the generator put a bookshelf at this position in the Bookrooms. */
    public static boolean generatedShelf(BlockPos pos) {
        int y = pos.getY();
        return y >= 0 && y < Layout.HEIGHT && Layout.column(seed, pos.getX(), pos.getZ())[y] == Layout.WALL;
    }

    /** Which of the Bookrooms' levels a height is on. */
    public static int levelOf(int y) {
        return Layout.levelOf(y);
    }

    static long seed() {
        return seed;
    }

    /** Levels load before any chunk is generated, and every level shares the world seed. */
    public void levelLoaded(ServerLevel level) {
        seed = level.getSeed();
    }

    /**
     * Chunks saved under another name for the mod (Backrooms, before 0.9.0) name biomes that no longer
     * exist, which load as plains and so spawn plains mobs. Give any chunk like that its zone biomes back.
     */
    public void chunkLoaded(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != DIMENSION
            || !(level.getChunkSource().getGenerator().getBiomeSource() instanceof ZoneBiomeSource zones)) return;
        Set<Holder<Biome>> ours = zones.possibleBiomes();
        for (LevelChunkSection section : chunk.getSections()) {
            if (!section.getBiomes().maybeHas(biome -> !ours.contains(biome))) continue;
            chunk.fillBiomes(zones::getNoiseBiome);
            chunk.markUnsaved();
            if (!reportedBiomes) {
                reportedBiomes = true;
                LOG.info("Giving chunks saved with other biomes their zone biomes back (first at {})", chunk.getPos());
            }
            return;
        }
    }

    public void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        var find = Commands.literal("find").requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
        for (Feature f : Feature.values()) {
            var literal = Commands.literal(f.name().toLowerCase(Locale.ROOT)).executes(c -> find(c.getSource(), f, 0));
            // /bookrooms find gallery <levels>: only galleries that many levels high.
            if (f == Feature.GALLERY) literal.then(Commands.argument("levels", IntegerArgument.integer(1, Layout.LEVELS))
                .executes(c -> find(c.getSource(), f, IntegerArgument.getInteger(c, "levels"))));
            find.then(literal);
        }
        find.then(Commands.literal("nest").executes(c -> findNest(c.getSource())));
        dispatcher.register(Commands.literal("bookrooms").executes(c -> where(c.getSource())).then(find));
    }

    /** What /bookrooms find looks for. */
    private enum Feature {
        OPENING("big opening"), GALLERY("gallery"), STAIRS("stairwell"), CORRIDOR("corridor stairs"), SPIRAL("spiral staircase"), ENCHANTING("enchanting room"), SPAWNER("cave spider spawner");

        final String title;

        Feature(String title) {
            this.title = title;
        }
    }

    /** Where to stand to see a feature, which way to face, and a few words about it. */
    private record Found(double x, double y, double z, float yaw, String about) {}

    /** Searches regions outward from the player, from the seed alone (no chunks loaded), out to this many regions. */
    private static final int FIND_RADIUS = 25;

    /** The nearest feature to the player; {@code levels} (galleries only) asks for one that many levels high, 0 for any. */
    private static int find(CommandSourceStack source, Feature feature, int levels) {
        double px = source.getPosition().x, pz = source.getPosition().z;
        int prx = Math.floorDiv((int) Math.floor(px), Layout.REGION), prz = Math.floorDiv((int) Math.floor(pz), Layout.REGION);
        Found best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int ring = 0; ring <= FIND_RADIUS; ring++) {
            // Nothing in a further ring can be closer than this.
            if (best != null && (ring - 1) * Layout.REGION > bestDistance) break;
            for (int rx = prx - ring; rx <= prx + ring; rx++) {
                for (int rz = prz - ring; rz <= prz + ring; rz++) {
                    if (Math.max(Math.abs(rx - prx), Math.abs(rz - prz)) != ring) continue;
                    for (Found f : found(feature, rx, rz, levels)) {
                        double d = Math.hypot(f.x - px, f.z - pz);
                        if (d < bestDistance) {
                            bestDistance = d;
                            best = f;
                        }
                    }
                }
            }
        }
        if (best == null) {
            source.sendFailure(Component.literal("No " + feature.title + (levels == 0 ? "" : " " + levels + (levels == 1 ? " level" : " levels") + " high") + " within " + FIND_RADIUS * Layout.REGION + " blocks."));
            return 0;
        }
        Found f = best;
        String at = String.format(Locale.ROOT, "%.1f %.0f %.1f", f.x, f.y, f.z);
        String tp = "/execute in " + DIMENSION.identifier() + " run tp @s " + at + " " + f.yaw + " 0";
        Component link = Component.literal("[" + at + "]").withStyle(style -> style.withColor(ChatFormatting.GREEN)
            .withClickEvent(new ClickEvent.RunCommand(tp)).withHoverEvent(new HoverEvent.ShowText(Component.literal("Teleport there"))));
        long away = Math.round(bestDistance);
        source.sendSuccess(() -> Component.literal("Nearest " + f.about + ", " + away + " blocks away: ").append(link), false);
        return 1;
    }

    private static List<Found> found(Feature feature, int rx, int rz, int wantLevels) {
        List<Found> out = new ArrayList<>();
        switch (feature) {
            case OPENING -> {
                // On the top level, on the walkway west of the railing, looking east across the hole.
                for (Layout.Opening o : Layout.openings(seed, rx, rz)) {
                    out.add(new Found(o.x0() - 0.5, Layout.floorY(o.top()) + 1, o.z0() + o.size() / 2.0, -90,
                        Feature.OPENING.title + " (levels " + (o.top() + 1) + " down to " + (o.gap() + 1) + ", " + o.span()
                            + (o.span() == 1 ? " floor, " : " floors, ") + o.size() + " across)"));
                }
            }
            case GALLERY -> {
                // On the top level, by the west wall (on its balcony, if it has levels), looking east across it.
                for (Layout.Gallery g : Layout.galleries(seed, rx, rz)) {
                    int levels = g.span() + 1;
                    if (wantLevels != 0 && levels != wantLevels) continue;
                    out.add(new Found(g.x0() + 1.5, Layout.floorY(g.top()) + 1, g.z0() + g.d() / 2.0, -90,
                        Feature.GALLERY.title + (levels == 1 ? " (level " : " (levels ") + (g.gap() + 1) + (levels == 1 ? "" : " to " + (g.top() + 1)) + ", "
                            + (g.w() - 2) + " x " + (g.d() - 2) + (levels == 1 ? "" : ", balconies " + g.balcony() + " wide") + ")"));
                }
            }
            case STAIRS, CORRIDOR -> {
                // At the foot of the stairs, two back, looking up them.
                int[][] step = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                float[] yaw = {180, -90, 0, 90};
                int kind = feature == Feature.STAIRS ? Layout.STAIRWELL : Layout.CORRIDOR;
                for (Layout.Stair st : Layout.stairs(seed, rx, rz)) {
                    if (st.kind() != kind) continue;
                    int d = st.dir();
                    double half = st.width() / 2.0;
                    double x = st.x0() - 2 * step[d][0] + (d == 0 || d == 2 ? half : 0.5);
                    double z = st.z0() - 2 * step[d][1] + (d == 1 || d == 3 ? half : 0.5);
                    out.add(new Found(x, Layout.floorY(st.gap()) + 1, z, yaw[d], feature.title + " (levels " + (st.gap() + 1) + " up to "
                        + (st.gap() + 2) + (kind == Layout.CORRIDOR ? ", " + st.width() + " wide" : "") + ")"));
                }
            }
            case SPIRAL -> {
                // Outside the way in, looking through it at the first flight.
                float[] yaw = {180, -90, 0, 90};
                for (Layout.Stair st : Layout.stairs(seed, rx, rz)) {
                    if (st.kind() != Layout.SPIRAL) continue;
                    int[] at = st.spiralAt(-1, st.wall() + 2);
                    out.add(new Found(at[0] + 0.5, Layout.floorY(st.gap()) + 1, at[1] + 0.5, yaw[st.spiralDir(0)],
                        feature.title + " (levels " + (st.gap() + 1) + " up to " + (st.gap() + 2) + ", flights " + st.flight() + " wide)"));
                }
            }
            case ENCHANTING -> {
                // Inside the ring, beside the table, looking at it.
                for (Layout.Library l : Layout.libraries(seed, rx, rz)) {
                    out.add(new Found(l.x0() + 1.5, Layout.floorY(l.level()) + 1, l.z0() + 0.5, 90,
                        Feature.ENCHANTING.title + " (level " + (l.level() + 1) + ")"));
                }
            }
            case SPAWNER -> {
                // Standing on it, in its cobwebs.
                for (int[] s : Layout.spawners(seed, rx, rz)) {
                    out.add(new Found(s[1] + 0.5, Layout.floorY(s[0]) + 2, s[2] + 0.5, 0,
                        Feature.SPAWNER.title + " (level " + (s[0] + 1) + ")"));
                }
            }
        }
        return out;
    }

    /**
     * An enchanted book holding Awakening, used on a block, becomes a flying book there (and is used up, except
     * in creative), as a spawn egg would. It is claimed at once: for the player it is bound to, if it came from
     * one of their books (the staff, sneaking), else for whoever used it, unless that player already has
     * BookEntity.MAX_PER_PLAYER. It keeps the book's ability (Fire Aspect, Venom, Withering or Frostbite, added
     * in an anvil), name and ribbon (see {@link BookEntity#awakened}). Called for every item used on a block
     * (ItemMixin), on both sides: null for anything else, so the click goes on as it would.
     */
    public static net.minecraft.world.InteractionResult awaken(net.minecraft.world.item.context.UseOnContext context) {
        net.minecraft.world.item.ItemStack stack = context.getItemInHand();
        if (stack.getItem() != net.minecraft.world.item.Items.ENCHANTED_BOOK) return null;
        net.minecraft.world.item.enchantment.ItemEnchantments stored = stack.get(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS);
        if (stored == null || stored.keySet().stream().noneMatch(enchantment -> enchantment.is(AWAKENING))) return null;
        if (!(context.getLevel() instanceof ServerLevel level)) return net.minecraft.world.InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        java.util.UUID owner = BookEntity.boundOwner(stack);
        if (owner == null && player != null) owner = player.getUUID();
        if (owner != null && dev.chickensplash.bookrooms.mob.BookStaffItem.full(level, owner)) {
            if (player != null) player.sendOverlayMessage(Component.translatable("bookrooms.staff.too_many", BookEntity.MAX_PER_PLAYER));
            return net.minecraft.world.InteractionResult.FAIL;
        }
        BlockPos clicked = context.getClickedPos();
        // In the block's own space when it has no shape to stand on (grass, snow), else against the face clicked.
        BlockPos at = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(context.getClickedFace());
        BookEntity book = bookType().spawn(level, at, EntitySpawnReason.SPAWN_ITEM_USE);
        if (book == null) return net.minecraft.world.InteractionResult.FAIL;
        book.awakened(stack, owner, owner != null ? level.getServer().getPlayerList().getPlayer(owner) : null);
        stack.consume(1, player);
        level.playSound(null, at, net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN.value(), net.minecraft.sounds.SoundSource.NEUTRAL, 1f, 1f);
        level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.ENTITY_PLACE, at);
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    /** A player used a block with an item in hand (before the item does anything). */
    public void used(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        portals.used(player, level, hand, hit);
    }

    /** How far /bookrooms find nest looks (among loaded chunks' nests). */
    private static final int NEST_RADIUS = 32;

    private static int findNest(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos at = BlockPos.containing(source.getPosition());
        BookNestBlockEntity nearest = null;
        for (BookNestBlockEntity n : Nests.nests(level, source.getPosition(), NEST_RADIUS)) {
            if (nearest == null || n.getBlockPos().distSqr(at) < nearest.getBlockPos().distSqr(at)) nearest = n;
        }
        if (nearest == null) {
            source.sendFailure(Component.literal("No nest within " + NEST_RADIUS + " blocks."));
            return 0;
        }
        BlockPos nest = nearest.getBlockPos();
        int books = nearest.count();
        String pos = nest.getX() + " " + nest.getY() + " " + nest.getZ();
        Component link = Component.literal("[" + pos + "]").withStyle(style -> style.withColor(ChatFormatting.GREEN)
            .withClickEvent(new ClickEvent.SuggestCommand("/tp @s " + pos)).withHoverEvent(new HoverEvent.ShowText(Component.literal("Put a teleport there in the chat box"))));
        long away = Math.round(Math.sqrt(nest.distSqr(at)));
        source.sendSuccess(() -> Component.literal("Nearest nest (" + books + " books), " + away + " blocks away, in the shelf at ").append(link), false);
        return 1;
    }

    private static int where(CommandSourceStack source) {
        if (source.getLevel().dimension() != DIMENSION) {
            source.sendSuccess(() -> Component.literal("You're not in the Bookrooms."), false);
            return 0;
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        int level = Layout.levelOf(pos.getY());
        int rx = Math.floorDiv(pos.getX(), Layout.REGION), rz = Math.floorDiv(pos.getZ(), Layout.REGION);
        Layout.Zone zone = Layout.zone(seed, rx, rz, level);
        int width = Layout.period(seed, rx, rz, level) - 1;
        String floor = Layout.stoneFloor(seed, rx, rz, level) ? "stone brick" : "sandstone";
        source.sendSuccess(() -> Component.literal("Bookrooms · level " + (level + 1) + " of " + Layout.LEVELS
            + " · " + zone.title + " · " + width + "-wide corridors · " + floor + " floor"), false);
        return 1;
    }

    /** The end of every server tick. */
    public void tick(MinecraftServer server) {
        portals.tick(server);
        Archivists.tick(server);
        if (server.getTickCount() % dev.chickensplash.bookrooms.mob.BookStaffItem.REVEAL_EVERY == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) dev.chickensplash.bookrooms.mob.BookStaffItem.reveal(player);
        }
        if (server.getTickCount() % ENDERMAN_EVERY != 0) return;
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (player.isSpectator() || player.isRemoved()) continue;
            if (player.level().dimension() == DIMENSION) endermen(player.level(), player);
        }
    }

    /** Now and then, an enderman appears somewhere on the player's level, 12 to 28 blocks away. */
    private static void endermen(ServerLevel level, ServerPlayer player) {
        RandomSource r = level.getRandom();
        if (!level.isSpawningMonsters() || r.nextInt(ENDERMAN_ONE_IN) != 0) return;
        if (level.getEntitiesOfClass(Enderman.class, player.getBoundingBox().inflate(ENDERMAN_RANGE)).size() >= ENDERMAN_MAX) return;
        int f = Layout.floorY(Layout.levelOf(player.getBlockY()));
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = r.nextDouble() * Math.PI * 2, distance = 12 + r.nextDouble() * 16;
            BlockPos feet = BlockPos.containing(player.getX() + Math.cos(angle) * distance, f + 1,
                player.getZ() + Math.sin(angle) * distance);
            if (!level.isPositionEntityTicking(feet)) continue;
            BlockState floor = level.getBlockState(feet.below());
            if (!floor.is(Blocks.SANDSTONE) && !floor.is(Blocks.STONE_BRICKS)) continue;
            if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()
                || !level.getBlockState(feet.above(2)).isAir()) continue;
            EntityTypes.ENDERMAN.spawn(level, feet, EntitySpawnReason.NATURAL);
            return;
        }
    }
}
