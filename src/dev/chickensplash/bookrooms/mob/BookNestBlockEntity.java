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
        // As bees leave a hive: wherever the nest ticks (within simulation distance), seen or not, but only
        // while the books already out round here are few, as the game caps mobs (or there would be thousands).
        if (level.getRandom().nextInt(OUTING_TICKS) < nest.books.size() && Nests.door(level, pos) != null
            && level.getEntitiesOfClass(BookEntity.class, new AABB(pos).inflate(CAP_RANGE)).size() < CAP) nest.release(server, null);
    }

    /** A book flies in. False if the nest is full. */
    boolean enter(ServerLevel level, BookEntity book) {
        if (books.size() >= MAX) return false;
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        book.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        for (String key : FORGOTTEN) tag.remove(key);
        books.add(tag);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.6f, 1.2f);
        return true;
    }

    /** One book comes out of the open face: after someone, or for a wander. */
    private void release(ServerLevel level, LivingEntity after) {
        if (books.isEmpty()) return;
        CompoundTag tag = books.remove(books.size() - 1);
        setChanged();
        BlockPos door = after != null ? Nests.door(level, worldPosition, after.position()) : Nests.door(level, worldPosition);
        Vec3 at = Vec3.atCenterOf(door != null ? door : worldPosition);
        BookEntity book = Bookrooms.bookType().create(level, EntitySpawnReason.TRIGGERED);
        if (book == null) return;
        if (!tag.isEmpty()) book.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        book.snapTo(at.x + (level.getRandom().nextDouble() - 0.5) * 0.3, at.y - 0.2 + (level.getRandom().nextDouble() - 0.5) * 0.3,
            at.z + (level.getRandom().nextDouble() - 0.5) * 0.3, level.getRandom().nextFloat() * 360, 0);
        book.left(worldPosition, after);
        level.addFreshEntity(book);
        level.playSound(null, worldPosition, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.6f, 0.8f);
    }

    /** Every book comes out at once: after someone if they can be gone for, otherwise just out. */
    void releaseAll(ServerLevel level, LivingEntity after) {
        if (books.isEmpty()) return;
        LivingEntity target = after != null && Nests.prey(after) ? after : null;
        while (!books.isEmpty()) release(level, target);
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
