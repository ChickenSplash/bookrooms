package dev.chickensplash.bookrooms;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import java.util.function.BiFunction;
import java.util.Arrays;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.chickensplash.bookrooms.archivist.ArchivistEntity;
import dev.chickensplash.bookrooms.book.BookArmorItem;
//? if >=26.4
import dev.chickensplash.bookrooms.book.BookBedBlock;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.book.BookNestBlock;
import dev.chickensplash.bookrooms.book.BookNestBlockEntity;
import dev.chickensplash.bookrooms.book.BookNestItem;
import dev.chickensplash.bookrooms.book.BookStaffItem;
import dev.chickensplash.bookrooms.book.HealingPaper;
import dev.chickensplash.bookrooms.book.BookStaffRecipe;
import dev.chickensplash.bookrooms.book.BooksMenu;
import dev.chickensplash.bookrooms.book.FlyingBookItem;
//? if >=1.21
import dev.chickensplash.bookrooms.enchant.FreezeEffect;
import dev.chickensplash.bookrooms.lantern.ChainwardenEntity;
import dev.chickensplash.bookrooms.lantern.CopperLivingLanternBlock;
import dev.chickensplash.bookrooms.lantern.LivingLanternBlock;
import dev.chickensplash.bookrooms.lantern.LivingLanternBlockEntity;
import dev.chickensplash.bookrooms.lantern.MarionetteEntity;
import dev.chickensplash.bookrooms.lantern.SoulLivingLanternBlock;
import dev.chickensplash.bookrooms.lantern.SoulwickEntity;
import dev.chickensplash.bookrooms.loot.GibberishFunction;
import dev.chickensplash.bookrooms.portal.PortalBlock;
import dev.chickensplash.bookrooms.portal.Portals;
import dev.chickensplash.bookrooms.world.MazeChunkGenerator;
import dev.chickensplash.bookrooms.world.ZoneBiomeSource;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
//?}
import dev.chickensplash.bookrooms.compat.ItemData;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
//?}

/**
 * Everything the mod registers, in one table ({@link #entries}) that every loader's entry point walks, and
 * the registered objects, which the rest of the mod gets from here. Adding something is an id here, an
 * entry in the table and, if other code needs it, an accessor: no loader's code changes.
 */
public final class Content {
    private Content() {}

    /** One thing to register: a registry, an id in it, and what goes there (made when the loader asks for it). */
    public record Entry<T>(ResourceKey<Registry<T>> registry, Identifier id, Supplier<? extends T> value) {}

    // ---- Ids ----

    /** The chunk generator and biome source codecs. */
    public static final Identifier GENERATOR = Bookrooms.id("maze");
    public static final Identifier BIOMES = Bookrooms.id("zones");
    /** The portal block. */
    public static final Identifier PORTAL = Bookrooms.id("portal");
    /** The loot function that writes a book of gibberish (see {@link GibberishFunction}). */
    public static final Identifier GIBBERISH = Bookrooms.id("gibberish");
    /** The enchantment effect that freezes what was hit (see {@link FreezeEffect}); Frostbite uses it. */
    public static final Identifier FREEZE = Bookrooms.id("freeze");
    /** On 1.21.1, which lacks the game's Freezing effect, the mod's own (see enchant/Freezing), for Frostbite. */
    public static final Identifier FREEZING = Bookrooms.id("freezing");

    /** The flying book (see {@link BookEntity}) and the Archivist (see {@link ArchivistEntity}). */
    public static final Identifier BOOK = Bookrooms.id("book");
    public static final Identifier HEALING_PAPER = Bookrooms.id("healing_paper");
    public static final Identifier ARCHIVIST = Bookrooms.id("archivist");

    /**
     * The living lanterns (see {@link LivingLanternBlock}): three mobs, the Chainwarden, the Marionette and the
     * Soulwick, each with the lantern it sleeps as, a block with its item; one block entity type serves all three lanterns.
     */
    public static final Identifier CHAINWARDEN = Bookrooms.id("chainwarden");
    public static final Identifier MARIONETTE = Bookrooms.id("marionette");
    public static final Identifier SOULWICK = Bookrooms.id("soulwick");
    public static final Identifier CHAINWARDEN_LANTERN = Bookrooms.id("chainwarden_lantern");
    public static final Identifier MARIONETTE_LANTERN = Bookrooms.id("marionette_lantern");
    public static final Identifier SOULWICK_LANTERN = Bookrooms.id("soulwick_lantern");
    public static final Identifier LIVING_LANTERN = Bookrooms.id("living_lantern");

    /** Every mob's spawn egg (docs/development.md, "Adding a mob"). */
    public static final Identifier BOOK_EGG = Bookrooms.id("book_spawn_egg");
    public static final Identifier ARCHIVIST_EGG = Bookrooms.id("archivist_spawn_egg");
    public static final Identifier CHAINWARDEN_EGG = Bookrooms.id("chainwarden_spawn_egg");
    public static final Identifier MARIONETTE_EGG = Bookrooms.id("marionette_spawn_egg");
    public static final Identifier SOULWICK_EGG = Bookrooms.id("soulwick_spawn_egg");

    /** The book nest: a block, its item and its block entity, and the item component that carries its books (see {@link BookNestBlock}). */
    public static final Identifier NEST = Bookrooms.id("book_nest");
    public static final Identifier BOOKS = Bookrooms.id("books");
    public static final Codec<List<CompoundTag>> BOOKS_CODEC = CompoundTag.CODEC.listOf();

    /** The book bed, the one bed that works in the Bookrooms (see {@link BookBedBlock}): a block and its item. */
    public static final Identifier BOOK_BED = Bookrooms.id("book_bed");

    /**
     * A coloured glyph: the enchanting table's glyph particle, tinted (the client draws it with the game's own
     * glyph particle, then colours it: client/.../mixin/client/GlyphParticleMixin). The staff shows a player's own
     * books and nests with glyphs in their ribbon colours.
     */
    public static final Identifier GLYPH = Bookrooms.id("glyph");
    /** The book staff (see {@link BookStaffItem}), the recipe type of a craft with it (see {@link BookStaffRecipe}) and its menu of a player's books (see {@link BooksMenu}). */
    public static final Identifier BOOK_STAFF = Bookrooms.id("book_staff");
    public static final Identifier STAFF_RECIPE = Bookrooms.id("book_staff");
    public static final Identifier BOOKS_MENU = Bookrooms.id("books");
    /** The flying book as an item (see {@link FlyingBookItem}). Its armour's ids are {@link BookArmorItem.Kind#id}. */
    public static final Identifier FLYING_BOOK = Bookrooms.id("flying_book");

    /**
     * The Soulwick's own sounds (assets/bookrooms/sounds.json says which files they play: for now the game's Soul
     * Speed whooshes at full volume, where the game's own soul escape plays them at a quarter). Swap the files
     * there to give it new ones, with no code change.
     */
    public static final SoundEvent SOULWICK_AMBIENT = sound("entity.soulwick.ambient"),
        SOULWICK_HURT = sound("entity.soulwick.hurt"), SOULWICK_DEATH = sound("entity.soulwick.death"),
        SOULWICK_CLAW = sound("entity.soulwick.claw"), SOULWICK_STIR = sound("entity.soulwick.stir");
    /** Every sound of the mod's own. */
    public static final List<SoundEvent> SOUNDS = List.of(SOULWICK_AMBIENT, SOULWICK_HURT, SOULWICK_DEATH, SOULWICK_CLAW, SOULWICK_STIR);

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(Bookrooms.id(name));
    }

    /**
     * A sound's id. Taken by reference: the build turns a key's identifier() call into location() before 1.21.11,
     * and back again, so a location() call written here would come back as identifier().
     */
    private static Identifier soundId(SoundEvent sound) {
        //? if >=1.21.2 {
        java.util.function.Function<SoundEvent, Identifier> id = SoundEvent::location;
        return id.apply(sound);
        //?} else
        //return sound.getLocation();
    }

    // ---- The table ----

    /**
     * Everything to register, in order: a loader that registers as it goes (Fabric) needs blocks before their
     * items and entity types before their eggs; one that fills each registry in its own turn (NeoForge, Forge)
     * takes the entries for that registry in this order.
     */
    public static List<Entry<?>> entries(Portals portals) {
        List<Entry<?>> out = new ArrayList<>();
        out.add(new Entry<>(Registries.CHUNK_GENERATOR, GENERATOR, () -> MazeChunkGenerator.CODEC));
        out.add(new Entry<>(Registries.BIOME_SOURCE, BIOMES, () -> ZoneBiomeSource.CODEC));
        out.add(new Entry<>(Registries.BLOCK, PORTAL, () -> portalBlock = new PortalBlock(portals)));
        out.add(new Entry<>(Registries.ENTITY_TYPE, BOOK, Content::createBookType));
        out.add(new Entry<>(Registries.ENTITY_TYPE, ARCHIVIST, Content::createArchivistType));
        out.add(new Entry<>(Registries.ENTITY_TYPE, CHAINWARDEN, Content::createChainwardenType));
        out.add(new Entry<>(Registries.ENTITY_TYPE, MARIONETTE, Content::createMarionetteType));
        out.add(new Entry<>(Registries.ENTITY_TYPE, SOULWICK, Content::createSoulwickType));
        out.add(new Entry<>(Registries.ENTITY_TYPE, HEALING_PAPER, Content::createHealingPaperType));
        out.add(new Entry<>(Registries.ITEM, BOOK_EGG, () -> spawnEgg(BOOK_EGG, bookType)));
        out.add(new Entry<>(Registries.ITEM, ARCHIVIST_EGG, () -> spawnEgg(ARCHIVIST_EGG, archivistType)));
        out.add(new Entry<>(Registries.ITEM, CHAINWARDEN_EGG, () -> spawnEgg(CHAINWARDEN_EGG, chainwardenType)));
        out.add(new Entry<>(Registries.ITEM, MARIONETTE_EGG, () -> spawnEgg(MARIONETTE_EGG, marionetteType)));
        out.add(new Entry<>(Registries.ITEM, SOULWICK_EGG, () -> spawnEgg(SOULWICK_EGG, soulwickType)));
        out.add(new Entry<>(Registries.BLOCK, NEST, Content::createNestBlock));
        out.add(new Entry<>(Registries.ITEM, NEST, Content::createNestItem));
        //? if >=26.4 {
        out.add(new Entry<>(Registries.BLOCK, BOOK_BED, Content::createBookBed));
        out.add(new Entry<>(Registries.ITEM, BOOK_BED, Content::createBookBedItem));
        //?}
        out.add(new Entry<>(Registries.ITEM, BOOK_STAFF, Content::createBookStaff));
        out.add(new Entry<>(Registries.ITEM, FLYING_BOOK, Content::createFlyingBook));
        for (BookArmorItem.Kind kind : BookArmorItem.Kind.values()) out.add(new Entry<>(Registries.ITEM, kind.id(), () -> createBookArmor(kind)));
        out.add(new Entry<>(Registries.PARTICLE_TYPE, GLYPH, Content::createGlyphType));
        out.add(new Entry<>(Registries.MENU, BOOKS_MENU, Content::createBooksMenu));
        for (SoundEvent sound : SOUNDS) out.add(new Entry<>(Registries.SOUND_EVENT, soundId(sound), () -> sound));
        out.add(new Entry<>(Registries.RECIPE_SERIALIZER, STAFF_RECIPE, Content::createStaffRecipeSerializer));
        out.add(new Entry<>(Registries.BLOCK_ENTITY_TYPE, NEST, () -> nestType = blockEntityType(BookNestBlockEntity::new, nestBlock)));
        out.add(new Entry<>(Registries.BLOCK, CHAINWARDEN_LANTERN, Content::createChainwardenLantern));
        out.add(new Entry<>(Registries.BLOCK, MARIONETTE_LANTERN, Content::createMarionetteLantern));
        out.add(new Entry<>(Registries.BLOCK, SOULWICK_LANTERN, Content::createSoulwickLantern));
        out.add(new Entry<>(Registries.ITEM, CHAINWARDEN_LANTERN, () -> blockItem(CHAINWARDEN_LANTERN, chainwardenLantern)));
        out.add(new Entry<>(Registries.ITEM, MARIONETTE_LANTERN, () -> blockItem(MARIONETTE_LANTERN, marionetteLantern)));
        out.add(new Entry<>(Registries.ITEM, SOULWICK_LANTERN, () -> blockItem(SOULWICK_LANTERN, soulwickLantern)));
        out.add(new Entry<>(Registries.BLOCK_ENTITY_TYPE, LIVING_LANTERN, () -> lanternType = blockEntityType(LivingLanternBlockEntity::new,
            chainwardenLantern, marionetteLantern, soulwickLantern)));
        //? if >=1.20.5 {
        out.add(new Entry<>(Registries.DATA_COMPONENT_TYPE, BOOKS, () -> booksComponent = DataComponentType.<List<CompoundTag>>builder()
            .persistent(BOOKS_CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG.apply(ByteBufCodecs.list())).build()));
        //?}
        //? if >=1.21.2
        out.add(new Entry<>(Registries.LOOT_FUNCTION_TYPE, GIBBERISH, () -> GibberishFunction.CODEC));
        //? else
        //out.add(new Entry<>(Registries.LOOT_FUNCTION_TYPE, GIBBERISH, () -> GibberishFunction.TYPE));
        //? if >=1.21 {
        out.add(new Entry<>(Registries.ENCHANTMENT_ENTITY_EFFECT_TYPE, FREEZE, () -> FreezeEffect.CODEC));
        //?} else
        //out.addAll(dev.chickensplash.bookrooms.enchant.Enchantments.entries());
        //? if <=1.21.1
        //out.add(new Entry<net.minecraft.world.effect.MobEffect>(Registries.MOB_EFFECT, FREEZING, dev.chickensplash.bookrooms.enchant.Freezing::new));
        return out;
    }

    // ---- The registered objects ----

    private static PortalBlock portalBlock;
    private static EntityType<BookEntity> bookType;
    private static EntityType<HealingPaper> healingPaperType;
    private static EntityType<ArchivistEntity> archivistType;
    private static EntityType<ChainwardenEntity> chainwardenType;
    private static EntityType<MarionetteEntity> marionetteType;
    private static EntityType<SoulwickEntity> soulwickType;
    private static LivingLanternBlock chainwardenLantern;
    private static CopperLivingLanternBlock marionetteLantern;
    private static SoulLivingLanternBlock soulwickLantern;
    private static BlockEntityType<LivingLanternBlockEntity> lanternType;
    private static BookNestBlock nestBlock;
    private static BlockEntityType<BookNestBlockEntity> nestType;
    //? if >=26.4
    private static BookBedBlock bookBed;
    //? if >=1.20.5
    private static DataComponentType<List<CompoundTag>> booksComponent;
    private static Item flyingBook;
    private static ParticleType<ColorParticleOption> glyphType;
    private static MenuType<BooksMenu> booksMenu;

    public static PortalBlock portalBlock() {
        return portalBlock;
    }

    public static Item flyingBook() {
        return flyingBook;
    }

    public static ParticleType<ColorParticleOption> glyphType() {
        return glyphType;
    }

    public static EntityType<BookEntity> bookType() {
        return bookType;
    }

    public static EntityType<HealingPaper> healingPaperType() {
        return healingPaperType;
    }

    public static EntityType<ArchivistEntity> archivistType() {
        return archivistType;
    }

    public static EntityType<ChainwardenEntity> chainwardenType() {
        return chainwardenType;
    }

    public static EntityType<MarionetteEntity> marionetteType() {
        return marionetteType;
    }

    public static EntityType<SoulwickEntity> soulwickType() {
        return soulwickType;
    }

    public static LivingLanternBlock chainwardenLantern() {
        return chainwardenLantern;
    }

    public static CopperLivingLanternBlock marionetteLantern() {
        return marionetteLantern;
    }

    public static SoulLivingLanternBlock soulwickLantern() {
        return soulwickLantern;
    }

    public static BlockEntityType<LivingLanternBlockEntity> lanternType() {
        return lanternType;
    }

    public static BookNestBlock nestBlock() {
        return nestBlock;
    }

    public static BlockEntityType<BookNestBlockEntity> nestType() {
        return nestType;
    }

    //? if >=1.20.5 {
    public static DataComponentType<List<CompoundTag>> booksComponent() {
        return booksComponent;
    }
    //?}

    public static MenuType<BooksMenu> booksMenu() {
        return booksMenu;
    }

    /** A glyph of this colour (RGB). */
    public static ColorParticleOption glyph(int rgb) {
        return ColorParticleOption.create(glyphType, 0xFF000000 | rgb);
    }

    /** A glyph of this colour that bursts out from where it is sent, as far as its speed, rather than flying in to there: marked by its alpha, which is not drawn. */
    public static ColorParticleOption burstGlyph(int rgb) {
        return ColorParticleOption.create(glyphType, 0x80000000 | rgb);
    }

    /**
     * What the mod adds to a tab of the creative inventory (from CreativeModeTabMixin): its spawn eggs to
     * Spawn Eggs, the book staff and the flying book to Tools and Utilities, book armour to Combat, and to Functional Blocks a book nest holding 3 books (an empty one would turn straight
     * back into a bookshelf), the three living lanterns and the book bed.
     */
    public static List<ItemStack> creativeItems(Identifier tab) {
        if (!tab.getNamespace().equals("minecraft")) return List.of();
        if (tab.getPath().equals("spawn_eggs")) {
            return List.of(new ItemStack(item(ARCHIVIST_EGG)), new ItemStack(item(BOOK_EGG)),
                new ItemStack(item(CHAINWARDEN_EGG)), new ItemStack(item(MARIONETTE_EGG)),
                new ItemStack(item(SOULWICK_EGG)));
        }
        if (tab.getPath().equals("tools_and_utilities")) return List.of(new ItemStack(item(BOOK_STAFF)), new ItemStack(flyingBook));
        if (tab.getPath().equals("combat")) return Arrays.stream(BookArmorItem.Kind.values()).map(kind -> new ItemStack(item(kind.id()))).toList();
        //? if >=1.20.5
        if (tab.getPath().equals("functional_blocks") && booksComponent != null) {
        //? else
        //if (tab.getPath().equals("functional_blocks")) {
            var nest = new ItemStack(item(NEST));
            ItemData.setBooks(nest, List.of(new CompoundTag(), new CompoundTag(), new CompoundTag()));
            return List.of(nest, new ItemStack(item(CHAINWARDEN_LANTERN)), new ItemStack(item(MARIONETTE_LANTERN)),
                new ItemStack(item(SOULWICK_LANTERN))
                //? if >=26.4
                , new ItemStack(item(BOOK_BED))
            );
        }
        return List.of();
    }

    private static Item item(Identifier id) {
        //? if >=1.21.2
        return BuiltInRegistries.ITEM.getValue(id);
        //? else
        //return BuiltInRegistries.ITEM.get(id);
    }

    // ---- Making them ----

    /** Builds an entity type (from 1.21.2 the builder takes the type's key, before it its id). */
    private static <T extends Entity> EntityType<T> build(EntityType.Builder<T> builder, Identifier id) {
        //? if >=1.21.2
        return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id));
        //? else
        //return builder.build(id.toString());
    }

    /** A block entity type for these blocks. */
    private static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
        //? if >=1.21.2
        return new BlockEntityType<>(factory::apply, Set.of(blocks));
        //? else
        //return BlockEntityType.Builder.of(factory::apply, blocks).build(null);
    }

    /** A block's properties, copied from another block's (from 1.21.2 each block knows its own key). */
    private static BlockBehaviour.Properties blockProperties(Block like, Identifier id) {
        //? if >=1.21.2
        return BlockBehaviour.Properties.ofFullCopy(like).setId(ResourceKey.create(Registries.BLOCK, id));
        //? else if >=1.20.5
        //return BlockBehaviour.Properties.ofFullCopy(like);
        //? else
        //return BlockBehaviour.Properties.copy(like);
    }

    /** An item's properties (from 1.21.2 each item knows its own key, and a block's item says so to use the block's name). */
    private static Item.Properties itemProperties(Identifier id, boolean blockItem) {
        //? if >=1.21.2 {
        var properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
        return blockItem ? properties.useBlockDescriptionPrefix() : properties;
        //?} else
        //return new Item.Properties();
    }

    private static EntityType<BookEntity> createBookType() {
        return bookType = build(EntityType.Builder.of(BookEntity::new, MobCategory.CREATURE)
            .sized(0.5f, 0.35f)
            //? if >=1.20.5
            .eyeHeight(0.2f)
            .clientTrackingRange(8)
            , BOOK);
    }

    private static EntityType<HealingPaper> createHealingPaperType() {
        return healingPaperType = build(EntityType.Builder.<HealingPaper>of(HealingPaper::new, MobCategory.MISC)
            .sized(0.25f, 0.25f).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(1), HEALING_PAPER);
    }

    private static EntityType<ArchivistEntity> createArchivistType() {
        return archivistType = build(EntityType.Builder.of(ArchivistEntity::new, MobCategory.MONSTER)
            .sized(ArchivistEntity.WIDTH, ArchivistEntity.HEIGHT)
            //? if >=1.20.5
            .eyeHeight(2.55f)
            .clientTrackingRange(10)
            , ARCHIVIST);
    }

    private static EntityType<ChainwardenEntity> createChainwardenType() {
        return chainwardenType = build(EntityType.Builder.of(ChainwardenEntity::new, MobCategory.MONSTER)
            .sized(ChainwardenEntity.WIDTH, ChainwardenEntity.HEIGHT)
            .clientTrackingRange(10)
            , CHAINWARDEN);
    }

    private static EntityType<MarionetteEntity> createMarionetteType() {
        return marionetteType = build(EntityType.Builder.of(MarionetteEntity::new, MobCategory.MONSTER)
            .sized(MarionetteEntity.WIDTH, MarionetteEntity.HEIGHT)
            //? if >=1.20.5
            .eyeHeight(MarionetteEntity.EYE_HEIGHT)
            .clientTrackingRange(10)
            , MARIONETTE);
    }

    private static EntityType<SoulwickEntity> createSoulwickType() {
        return soulwickType = build(EntityType.Builder.of(SoulwickEntity::new, MobCategory.MONSTER)
            .sized(SoulwickEntity.WIDTH, SoulwickEntity.HEIGHT)
            //? if >=1.20.5
            .eyeHeight(SoulwickEntity.EYE_HEIGHT)
            .clientTrackingRange(10)
            , SOULWICK);
    }

    /** The living lanterns: each copies its lantern's properties, light and sound. */
    private static LivingLanternBlock createChainwardenLantern() {
        return chainwardenLantern = new LivingLanternBlock(blockProperties(Blocks.LANTERN, CHAINWARDEN_LANTERN), Content::chainwardenType);
    }

    private static CopperLivingLanternBlock createMarionetteLantern() {
        // Copper lanterns came in 1.21.9: before, the Marionette sleeps as a plain lantern.
        //? if >=1.21.9
        var like = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("copper_lantern"));
        //? else
        //var like = Blocks.LANTERN;
        return marionetteLantern = new CopperLivingLanternBlock(blockProperties(like, MARIONETTE_LANTERN), Content::marionetteType);
    }

    private static SoulLivingLanternBlock createSoulwickLantern() {
        return soulwickLantern = new SoulLivingLanternBlock(blockProperties(Blocks.SOUL_LANTERN, SOULWICK_LANTERN), Content::soulwickType);
    }

    /** A block's item (the game finds it again through Item.BY_BLOCK, as for its own blocks). */
    private static Item blockItem(Identifier id, LivingLanternBlock block) {
        Item item = new BlockItem(block, itemProperties(id, true));
        Item.BY_BLOCK.put(block, item);
        return item;
    }

    private static BookNestBlock createNestBlock() {
        return nestBlock = new BookNestBlock(blockProperties(Blocks.BOOKSHELF, NEST));
    }

    private static Item createNestItem() {
        Item item = new BookNestItem(nestBlock, itemProperties(NEST, true));
        Item.BY_BLOCK.put(nestBlock, item);
        return item;
    }

    //? if >=26.4 {
    /** As easily broken as a bed, but sounding of books and without a bed's bounce. */
    private static BookBedBlock createBookBed() {
        return bookBed = new BookBedBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, BOOK_BED))
            .mapColor(MapColor.SAND).sound(BlockSoundSets.CHISELED_BOOKSHELF).strength(0.2f).noOcclusion().ignitedByLava()
            .pushReaction(PushReaction.POPPED));
    }

    private static Item createBookBedItem() {
        Item item = new BlockItem(bookBed, itemProperties(BOOK_BED, true).stacksTo(1));
        Item.BY_BLOCK.put(bookBed, item);
        return item;
    }
    //?}

    /**
     * A mob's spawn egg, made as the game makes its own. Before 1.21.5 the game's eggs are one shape in two
     * tints; the mod's keep their own textures there too (their item models do not tint), so the colours
     * given are unused.
     */
    private static Item spawnEgg(Identifier id, EntityType<? extends Mob> type) {
        //? if >=1.21.5
        return new SpawnEggItem(itemProperties(id, false).spawns(type));
        //? else
        //return new SpawnEggItem(type, 0xFFFFFF, 0xFFFFFF, itemProperties(id, false));
    }

    /** 250 uses, as an iron tool; enchantable as one too. */
    private static Item createBookStaff() {
        // (Before 1.21.2 the item says how enchantable it is: BookStaffItem.getEnchantmentValue.)
        //? if >=1.21.2
        return new BookStaffItem(itemProperties(BOOK_STAFF, false).durability(250).enchantable(14).rarity(Rarity.RARE));
        //? else
        //return new BookStaffItem(itemProperties(BOOK_STAFF, false).durability(250).rarity(Rarity.RARE));
    }

    /** Takes a sword's enchantments, as easily as the staff takes its own. */
    private static Item createFlyingBook() {
        //? if >=1.21.2
        return flyingBook = new FlyingBookItem(itemProperties(FLYING_BOOK, false).stacksTo(1).enchantable(14));
        //? else
        //return flyingBook = new FlyingBookItem(itemProperties(FLYING_BOOK, false).stacksTo(1));
    }

    private static Item createBookArmor(BookArmorItem.Kind kind) {
        var properties = itemProperties(kind.id(), false);
        return new BookArmorItem(kind, kind == BookArmorItem.Kind.NETHERITE ? properties.fireResistant() : properties);
    }

    private static ParticleType<ColorParticleOption> createGlyphType() {
        //? if >=1.20.5 {
        return glyphType = new ParticleType<>(false) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        };
        //?} else {
        /*return glyphType = new ParticleType<>(false, ColorParticleOption.DESERIALIZER) {
            @Override
            public Codec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }
        };
        *///?}
    }

    private static RecipeSerializer<BookStaffRecipe> createStaffRecipeSerializer() {
        //? if >=26.1 {
        return BookStaffRecipe.serializer = new RecipeSerializer<>(BookStaffRecipe.MAP_CODEC, BookStaffRecipe.STREAM_CODEC);
        //?} else if >=1.20.5 {
        /*return BookStaffRecipe.serializer = new RecipeSerializer<>() {
            @Override
            public MapCodec<BookStaffRecipe> codec() {
                return BookStaffRecipe.MAP_CODEC;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, BookStaffRecipe> streamCodec() {
                return BookStaffRecipe.STREAM_CODEC;
            }
        };
        *///?} else
        //return BookStaffRecipe.serializer = new BookStaffRecipe.Serializer();
    }

    /**
     * The game keeps MenuType's constructor private and its factory interface package-private, and each loader
     * opens them its own way, so the menu type is made by reflection here, which works under all three: a
     * proxy stands in for the factory.
     */
    @SuppressWarnings("unchecked")
    private static MenuType<BooksMenu> createBooksMenu() {
        Class<?> type = MenuType.class;
        try {
            // MenuType's one nested interface, found by kind, not name: obfuscated versions rename it.
            Class<?> supplier = Arrays.stream(type.getDeclaredClasses()).filter(Class::isInterface).findFirst().orElseThrow();
            Object factory = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {supplier}, (proxy, method, args) ->
                switch (method.getName()) {
                    case "create" -> new BooksMenu((Integer) args[0], (Inventory) args[1]);
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> BOOKS_MENU.toString();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
            var constructor = type.getDeclaredConstructor(supplier, FeatureFlagSet.class);
            constructor.setAccessible(true);
            return booksMenu = (MenuType<BooksMenu>) constructor.newInstance(factory, FeatureFlags.VANILLA_SET);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Couldn't make the book staff's menu type", e);
        }
    }
}
