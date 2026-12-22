package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.Content;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else
//import net.minecraft.nbt.CompoundTag;

/**
 * A sheet of paper on its way from a player to one of their books, sent by the staff's menu (see {@link BooksMenu}):
 * it curves after the book, however that moves, and mends it on arrival. To a book far off or in another dimension it
 * flies out of sight and mends it then. Nothing touches it, and it is never saved. One whose book can't be mended any
 * more (it died, or is out of reach by then) falls as paper again.
 */
public final class HealingPaper extends Entity implements ItemSupplier {
    /** How much a sheet mends: a heart. */
    static final float HEALTH = 2;
    /** How long the first sheet to a book flies (ticks), and how much longer each one after it. */
    private static final int FLIGHT = 16, APART = 4;
    /** A book further than this gets its paper out of sight: it flies this far towards it. */
    private static final double FAR = 32, OUT = 16;

    private BookLedger.Entry book;
    private boolean paid;
    private Vec3 start = Vec3.ZERO, to = Vec3.ZERO, bend = Vec3.ZERO;
    private int flight = FLIGHT;

    public HealingPaper(EntityType<? extends HealingPaper> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** How many sheets this book needs to be whole, besides those already on their way to it. */
    static int needed(BookLedger.Entry book) {
        return Math.max(0, Mth.ceil((book.maxHealth - book.health) / HEALTH) - book.healing);
    }

    /** So many sheets from the player to the book; paid: they came out of the player's inventory. */
    static void send(ServerLevel level, net.minecraft.world.entity.player.Player from, BookLedger.Entry book, int sheets, boolean paid) {
        var random = level.getRandom();
        for (int i = 0; i < sheets; i++) {
            HealingPaper paper = new HealingPaper(Content.healingPaperType(), level);
            paper.book = book;
            paper.paid = paid;
            paper.flight = FLIGHT + i * APART;
            paper.start = new Vec3(from.getX(), from.getY(0.6), from.getZ());
            paper.to = paper.target(level);
            paper.bend = new Vec3(random.nextDouble() - 0.5, random.nextDouble() * 0.6 + 0.2, random.nextDouble() - 0.5).scale(3);
            paper.setPos(paper.start);
            book.healing++;
            if (!level.addFreshEntity(paper)) paper.land(level);
        }
    }

    /** Where it flies to now. */
    private Vec3 target(ServerLevel level) {
        if (level.dimension() != book.dimension) return start.add(0, OUT, 0);
        BookEntity flying = BookLedger.flying(level.getServer(), book);
        Vec3 at = flying != null ? flying.position().add(0, flying.getBbHeight() / 2, 0) : book.pos;
        Vec3 way = at.subtract(start);
        return way.length() <= FAR ? at : start.add(way.normalize().scale(OUT));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            // On from where the server last put it, so that it glides.
            setPos(position().add(getDeltaMovement()));
            return;
        }
        if (book == null || tickCount >= flight) {
            land(level);
            discard();
            return;
        }
        to = target(level);
        double done = (double) tickCount / flight, along = done * done * (3 - 2 * done);
        Vec3 at = start.lerp(to, along).add(bend.scale(Math.sin(done * Math.PI)));
        setDeltaMovement(at.subtract(position()));
        setPos(at);
    }

    /** At the book: mends it, wherever it is by now, or falls as paper again. Only once. */
    private void land(ServerLevel level) {
        if (book == null) return;
        BookLedger.Entry to = book;
        book = null;
        to.healing--;
        if (BookLedger.heal(level.getServer(), to, HEALTH) || !paid || isRemoved()) return;
        ItemEntity item = new ItemEntity(level, getX(), getY(), getZ(), getItem());
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    /** Cut short (its chunk unloaded, say): it mends its book all the same. */
    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (level() instanceof ServerLevel level) land(level);
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(Items.PAPER);
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float damage) {
        return false;
    }
    //?}

    @Override
    //? if >=1.20.5
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    //? else
    //protected void defineSynchedData() {}

    @Override
    //? if >=1.21.6
    protected void readAdditionalSaveData(ValueInput in) {}
    //? else
    //protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    //? if >=1.21.6
    protected void addAdditionalSaveData(ValueOutput out) {}
    //? else
    //protected void addAdditionalSaveData(CompoundTag tag) {}
}
