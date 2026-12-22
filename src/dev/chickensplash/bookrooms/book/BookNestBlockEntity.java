package dev.chickensplash.bookrooms.book;

import net.minecraft.core.HolderLookup;
import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.Content;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
//? if >=1.21.2
import net.minecraft.core.component.DataComponentGetter;
//? if >=1.20.5
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The books in a {@link BookNestBlock}: up to MAX of them, each kept as its saved entity data (health,
 * name and so on; empty for a book that has never been out), the way a beehive keeps its bees. Each
 * book comes out for a wander by itself, on average once every OUTING_TICKS.
 */
public final class BookNestBlockEntity extends BlockEntity {
    public static final int MAX = 6;
    /** How often, on average, one book leaves for a wander: 5 minutes. */
    private static final int OUTING_TICKS = 6000;
    /** Books only come out for a wander while fewer than CAP are already out within CAP_RANGE of the nest. */
    private static final int CAP = 12;
    private static final double CAP_RANGE = 48;
    /** Left out of a stored book: where it was and who it was, which it gets afresh on the way out. */
    private static final String[] FORGOTTEN = {"Pos", "Motion", "Rotation", "UUID", "fall_distance", "Fire", "OnGround", "HurtTime", "nest"};

    private final List<CompoundTag> books = new ArrayList<>();

    public BookNestBlockEntity(BlockPos pos, BlockState state) {
        super(Content.nestType(), pos, state);
    }

    public int count() {
        return books.size();
    }

    /** Whose books these are: null for wild ones. A nest never holds both (see {@link Nests#vacancy}). */
    public java.util.UUID owner() {
        for (CompoundTag tag : books) {
            java.util.UUID who = BookEntity.ownerOf(tag);
            if (who != null) return who;
        }
        return null;
    }

    /** Each claimed book's ribbon colour, for the staff's motes (none for a nest of wild books). */
    public List<net.minecraft.world.item.DyeColor> ribbons() {
        return books.stream().filter(tag -> !wild(tag)).map(BookEntity::ribbonOf).toList();
    }

    private static boolean wild(CompoundTag tag) {
        return BookEntity.ownerOf(tag) == null;
    }

    /** The book staff used on a nest of wild books (see {@link BookStaffItem}): up to max of them come out claimed by the player, in Follow, on the side clicked. Returns how many. */
    public int claimWild(ServerLevel level, net.minecraft.world.entity.player.Player player, net.minecraft.core.Direction clicked, int max) {
        int claimed = 0;
        BlockPos door = door(level, player, clicked);
        for (int i = books.size() - 1; i >= 0 && claimed < max; i--) {
            if (!wild(books.get(i))) continue;
            BookEntity book = release(level, i, null, door);
            if (book == null) continue;
            book.claim(player);
            claimed++;
        }
        return claimed;
    }

    /** Where books come out for a player who clicked the nest: the side clicked, if that is open, or else the open side facing them. */
    private BlockPos door(ServerLevel level, net.minecraft.world.entity.player.Player player, net.minecraft.core.Direction clicked) {
        BlockPos side = worldPosition.relative(clicked);
        return clicked.getAxis().isHorizontal() && level.getBlockState(side).isAir() ? side : Nests.door(level, worldPosition, player);
    }

    /** Every book here (all one player's) to a mode; called to Follow, out they come to their owner, on the side clicked. */
    public void setModes(ServerLevel level, net.minecraft.world.entity.player.Player player, net.minecraft.core.Direction clicked, BookEntity.Mode to) {
        BlockPos door = door(level, player, clicked);
        for (CompoundTag tag : books) {
            BookEntity.setMode(tag, to, worldPosition);
            BookLedger.nested(level, worldPosition, tag);
        }
        setChanged();
        if (to == BookEntity.Mode.FOLLOW) while (!books.isEmpty()) release(level, books.size() - 1, null, door);
    }

    /** Whether the book with this book id (see {@link BookLedger}) rests here. */
    boolean has(java.util.UUID id) {
        for (CompoundTag tag : books) if (id.equals(BookEntity.idOf(tag))) return true;
        return false;
    }

    /** One book here to a mode, from the staff's menu; called to Follow, out it comes to its owner. */
    void setMode(ServerLevel level, java.util.UUID id, BookEntity.Mode to) {
        for (int i = 0; i < books.size(); i++) {
            CompoundTag tag = books.get(i);
            if (!id.equals(BookEntity.idOf(tag))) continue;
            BookEntity.setMode(tag, to, worldPosition);
            BookLedger.nested(level, worldPosition, tag);
            setChanged();
            if (to == BookEntity.Mode.FOLLOW) release(level, i, null);
            return;
        }
    }

    /** Its disowned books (see {@link BookLedger#disown}) turn wild; with other claimed books here still, they leave, as the two never share a nest. */
    void disown(ServerLevel level) {
        boolean any = false;
        for (CompoundTag tag : books) {
            if (wild(tag)) continue;
            java.util.UUID id = BookEntity.idOf(tag);
            if (id == null || !BookLedger.takeDisowned(level.getServer(), id)) continue;
            BookEntity.disown(tag);
            any = true;
        }
        if (!any) return;
        setChanged();
        if (owner() == null) return;
        for (int i = books.size() - 1; i >= 0; i--) if (wild(books.get(i))) release(level, i, null);
    }

    /** The book with this book id comes out, whatever its mode; null if it isn't here. */
    BookEntity out(ServerLevel level, java.util.UUID id) {
        for (int i = 0; i < books.size(); i++) if (id.equals(BookEntity.idOf(books.get(i)))) return release(level, i, null);
        return null;
    }

    /** The modes of the player's books resting here (empty for anyone else's nest or wild books). */
    public List<BookEntity.Mode> modes(java.util.UUID player) {
        return player.equals(owner()) ? books.stream().map(BookEntity::modeOf).toList() : List.of();
    }

    /** The mode of the player's books here (the first one's). */
    public BookEntity.Mode mode() {
        return books.isEmpty() ? BookEntity.Mode.FOLLOW : BookEntity.modeOf(books.get(0));
    }

    /** A nest made by the generator: so many books that have never been out. */
    public void fill(int count) {
        books.clear();
        for (int i = 0; i < Math.min(count, MAX); i++) books.add(new CompoundTag());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, BookNestBlockEntity nest) {
        if (!(level instanceof ServerLevel server)) return;
        if (nest.books.isEmpty()) {
            // The last book has left (or it was placed empty): a plain bookshelf again.
            level.setBlockAndUpdate(pos, Blocks.BOOKSHELF.defaultBlockState());
            return;
        }
        if (BookLedger.anyDisowned(server.getServer())) {
            nest.disown(server);
            if (nest.books.isEmpty()) return;
        }
        // Its claimed books tell the ledger where they are (they may have travelled in it, picked up with Silk Touch).
        if (server.getGameTime() % 100 == 0) {
            boolean added = false;
            for (CompoundTag tag : nest.books) if (!wild(tag)) added |= BookLedger.nested(server, pos, tag);
            if (added) nest.setChanged();
        }
        if (Nests.door(level, pos) == null) return;
        // Claimed books: Follow ones (a nest moved with Silk Touch) go straight to their owner, and Guard
        // ones come out after whoever their owner is fighting near here.
        if (server.getGameTime() % 10 == 0) {
            for (int i = nest.books.size() - 1; i >= 0; i--) {
                CompoundTag tag = nest.books.get(i);
                if (wild(tag)) continue;
                if (BookEntity.modeOf(tag) == BookEntity.Mode.FOLLOW) nest.release(server, i, null);
                else {
                    LivingEntity enemy = BookEntity.guardCall(server, tag, pos);
                    if (enemy != null) nest.release(server, i, enemy);
                }
            }
        }
        // As bees leave a hive: wherever the nest ticks (within simulation distance), seen or not. A wild book only
        // while the wild books already out round here are few, as the game caps mobs (or there would be thousands);
        // a claimed one in Guard whenever it likes; one in Retreat stays in.
        if (nest.books.isEmpty() || level.getRandom().nextInt(OUTING_TICKS) >= nest.books.size()) return;
        int i = level.getRandom().nextInt(nest.books.size());
        CompoundTag tag = nest.books.get(i);
        if (wild(tag) ? level.getEntitiesOfClass(BookEntity.class, new AABB(pos).inflate(CAP_RANGE), book -> !book.isOwned()).size() < CAP
            : BookEntity.modeOf(tag) == BookEntity.Mode.GUARD) nest.release(server, i, null);
    }

    /** A book flies in. False if the nest is full. */
    boolean enter(ServerLevel level, BookEntity book) {
        if (books.size() >= MAX) return false;
        CompoundTag tag = Compat.save(book, level);
        for (String key : FORGOTTEN) tag.remove(key);
        books.add(tag);
        // Before the book itself goes (it is discarded next), so the ledger keeps it.
        BookLedger.nested(level, worldPosition, tag);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.6f, 1.2f);
        return true;
    }

    /** One book (the one at index) comes out: after someone, on their side; a claimed one on its owner's side, if they are in this dimension; or out of any open face. */
    private BookEntity release(ServerLevel level, int index, LivingEntity after) {
        if (index < 0 || index >= books.size()) return null;
        java.util.UUID who = BookEntity.ownerOf(books.get(index));
        var owner = who == null ? null : level.getServer().getPlayerList().getPlayer(who);
        return release(level, index, after, after != null ? Nests.door(level, worldPosition, after.position())
            : owner != null && owner.level() == level ? Nests.door(level, worldPosition, owner) : Nests.door(level, worldPosition));
    }

    /** One book comes out of this open face (null: there is none, so out of the shelf itself). */
    private BookEntity release(ServerLevel level, int index, LivingEntity after, BlockPos door) {
        if (index < 0 || index >= books.size()) return null;
        CompoundTag tag = books.remove(index);
        setChanged();
        Vec3 at = Vec3.atCenterOf(door != null ? door : worldPosition);
        BookEntity book = Compat.create(Content.bookType(), level, EntitySpawnReason.TRIGGERED);
        if (book == null) return null;
        if (!tag.isEmpty()) Compat.load(book, level, tag);
        Compat.snapTo(book, at.x + (level.getRandom().nextDouble() - 0.5) * 0.3, at.y - 0.2 + (level.getRandom().nextDouble() - 0.5) * 0.3,
            at.z + (level.getRandom().nextDouble() - 0.5) * 0.3, level.getRandom().nextFloat() * 360, 0);
        book.left(worldPosition, after);
        level.addFreshEntity(book);
        level.playSound(null, worldPosition, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.6f, 0.8f);
        return book;
    }

    /** The alarm or an Archivist's call: the wild books come out after someone (claimed books stay in). */
    void releaseWild(ServerLevel level, LivingEntity after) {
        if (owner() == null) releaseAll(level, after);
    }

    /**
     * Every book comes out at once (the nest is being broken, or the alarm went off in a nest of wild books):
     * wild ones after someone if they can be gone for, otherwise just out; claimed ones just out.
     */
    void releaseAll(ServerLevel level, LivingEntity after) {
        if (books.isEmpty()) return;
        LivingEntity target = after != null && Nests.prey(after) ? after : null;
        while (!books.isEmpty()) release(level, books.size() - 1, wild(books.get(books.size() - 1)) ? target : null);
        level.playSound(null, worldPosition, Compat.sound(SoundEvents.BOOK_PAGE_TURN), SoundSource.BLOCKS, 1.2f, 0.7f);
        Vec3 at = Vec3.atCenterOf(worldPosition);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BOOKSHELF.defaultBlockState()), at.x, at.y, at.z,
            30, 0.4, 0.4, 0.4, 0.1);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
    //?} else if >=1.20.5 {
    /*@Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput in = new ValueInput(tag, registries);
    *///?} else {
    /*@Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ValueInput in = new ValueInput(tag, net.minecraft.core.RegistryAccess.EMPTY);
    *///?}
        books.clear();
        in.read("books", Content.BOOKS_CODEC).ifPresent(list -> list.forEach(book -> books.add(book.copy())));
    }

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
    //?} else if >=1.20.5 {
    /*@Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput out = new ValueOutput(tag, registries);
    *///?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ValueOutput out = new ValueOutput(tag, net.minecraft.core.RegistryAccess.EMPTY);
    *///?}
        out.store("books", Content.BOOKS_CODEC, List.copyOf(books));
    }

    // The books travel on the item (a Silk Touch drop, pick block), as bees do on a bee nest. Before 1.20.5 the
    // game does this itself: the item keeps the saved books under BlockEntityTag, and load reads them back.
    //? if >=1.20.5 {
    @Override
    //? if >=1.21.2
    protected void applyImplicitComponents(DataComponentGetter components) {
    //? else
    //protected void applyImplicitComponents(BlockEntity.DataComponentInput components) {
        super.applyImplicitComponents(components);
        books.clear();
        for (CompoundTag tag : components.getOrDefault(Content.booksComponent(), List.<CompoundTag>of())) {
            if (books.size() < MAX) books.add(tag.copy());
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(Content.booksComponent(), books.stream().map(CompoundTag::copy).toList());
    }

    //? if >=1.21.6 {
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("books");
    }
    //?} else {
    /*@Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("books");
    }
    *///?}
    //?}
}
