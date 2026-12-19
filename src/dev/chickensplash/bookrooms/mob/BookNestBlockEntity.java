package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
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
        super(Bookrooms.nestType(), pos, state);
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

    /**
     * The book staff used on the nest (see {@link BookStaffItem}): its wild books, as many as uses allows,
     * come out claimed by the player (in Follow); with none, the player's own books all go to the next mode
     * after the first one's. Returns how many were claimed (each costs the staff a use), or -1 when the
     * modes were changed instead, or 0 when there was nothing to do (another player's books).
     */
    public int staff(ServerLevel level, net.minecraft.world.entity.player.Player player, int uses) {
        int wild = (int) books.stream().filter(BookNestBlockEntity::wild).count();
        if (wild > 0) {
            int claimed = 0;
            for (int i = books.size() - 1; i >= 0 && claimed < uses; i--) {
                if (!wild(books.get(i))) continue;
                BookEntity book = release(level, i, null);
                if (book == null) continue;
                book.claim(player);
                claimed++;
            }
            return claimed;
        }
        if (!player.getUUID().equals(owner())) return 0;
        setModes(level, BookEntity.modeOf(books.get(0)).next());
        return -1;
    }

    /** Every book here (all one player's) to a mode; called to Follow, out they come to their owner. */
    public void setModes(ServerLevel level, BookEntity.Mode to) {
        for (CompoundTag tag : books) {
            BookEntity.setMode(tag, to, worldPosition);
            BookLedger.nested(level, worldPosition, tag);
        }
        setChanged();
        if (to == BookEntity.Mode.FOLLOW) while (!books.isEmpty()) release(level, books.size() - 1, null);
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

    /** The modes of the player's books resting here (empty for anyone else's nest or wild books). */
    public List<BookEntity.Mode> modes(java.util.UUID player) {
        return player.equals(owner()) ? books.stream().map(BookEntity::modeOf).toList() : List.of();
    }

    /** The mode of the player's books here, after {@link #staff} changed it. */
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
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        book.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        for (String key : FORGOTTEN) tag.remove(key);
        books.add(tag);
        // Before the book itself goes (it is discarded next), so the ledger keeps it.
        BookLedger.nested(level, worldPosition, tag);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.6f, 1.2f);
        return true;
    }

    /** One book (the one at index) comes out of the open face: after someone, or for a wander. */
    private BookEntity release(ServerLevel level, int index, LivingEntity after) {
        if (index < 0 || index >= books.size()) return null;
        CompoundTag tag = books.remove(index);
        setChanged();
        BlockPos door = after != null ? Nests.door(level, worldPosition, after.position()) : Nests.door(level, worldPosition);
        Vec3 at = Vec3.atCenterOf(door != null ? door : worldPosition);
        BookEntity book = Bookrooms.bookType().create(level, EntitySpawnReason.TRIGGERED);
        if (book == null) return null;
        if (!tag.isEmpty()) book.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        book.snapTo(at.x + (level.getRandom().nextDouble() - 0.5) * 0.3, at.y - 0.2 + (level.getRandom().nextDouble() - 0.5) * 0.3,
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
        level.playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.BLOCKS, 1.2f, 0.7f);
        Vec3 at = Vec3.atCenterOf(worldPosition);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BOOKSHELF.defaultBlockState()), at.x, at.y, at.z,
            30, 0.4, 0.4, 0.4, 0.1);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        books.clear();
        in.read("books", Bookrooms.BOOKS_CODEC).ifPresent(list -> list.forEach(tag -> books.add(tag.copy())));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("books", Bookrooms.BOOKS_CODEC, List.copyOf(books));
    }

    /** The books travel on the item (a Silk Touch drop, pick block), as bees do on a bee nest. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        books.clear();
        for (CompoundTag tag : components.getOrDefault(Bookrooms.booksComponent(), List.<CompoundTag>of())) {
            if (books.size() < MAX) books.add(tag.copy());
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(Bookrooms.booksComponent(), books.stream().map(CompoundTag::copy).toList());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("books");
    }
}
