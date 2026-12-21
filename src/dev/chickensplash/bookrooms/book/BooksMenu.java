package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.Content;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
//? if >1.21.1
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

/**
 * The book staff's menu: a list of the player's flying books (see {@link BookLedger}), drawn by the client's
 * BooksScreen. It is a container menu so the game's own packets carry it, with no networking of the mod's
 * own: each book travels as a book item in a hidden slot, its details in the item's custom data, and the
 * game keeps them in step while the menu is open. A mode chosen on the screen comes back as a menu button
 * click (as the enchanting table's): button {@code row * MODES + mode} for one book, {@code ALL + mode} for every
 * book in reach, and ORDER before the ticked books' own clicks, so the whole order costs one use. Only books in
 * loaded chunks hear it. Every order that changes something costs the staff one use (see {@link BookStaffItem#spend}).
 */
public final class BooksMenu extends AbstractContainerMenu {
    /** The most books the menu shows: a player's most (any more, claimed before there was a most, are counted below the list). */
    public static final int ROWS = BookEntity.MAX_PER_PLAYER;
    public static final int MODES = BookEntity.Mode.values().length;
    /** Button ALL + mode: every book in reach. ORDER: the ticked books' clicks follow (within ORDER_TICKS), one use for them all. */
    public static final int ALL = ROWS * MODES, ORDER = ALL + MODES;
    private static final int ORDER_TICKS = 5;
    /** How often (ticks) the list is read again while open. */
    private static final int REFRESH = 10;

    private final SimpleContainer books = new SimpleContainer(ROWS);
    /** How many books there are beyond ROWS. */
    private final DataSlot more = DataSlot.standalone();
    /** The staff's uses left, -1 in creative (where it costs nothing). */
    private final DataSlot uses = DataSlot.standalone();
    /** The hand holding the staff that opened it, and the ticked order under way: when it began, and whether it has been paid for. */
    private final net.minecraft.world.InteractionHand hand;
    private long order = -ORDER_TICKS - 1;
    private boolean paid;
    /** The server's player (null on the client), and the books as last sent, row by row. */
    private final ServerPlayer player;
    private List<BookLedger.Entry> shown = List.of();
    private int refresh;

    /** On the client, from the game's packet. */
    public BooksMenu(int id, Inventory inventory) {
        this(id, inventory, null, net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    /** On the server: the staff's use, from this hand. */
    public BooksMenu(int id, Inventory inventory, ServerPlayer player, net.minecraft.world.InteractionHand hand) {
        super(Content.booksMenu(), id);
        this.player = player;
        this.hand = hand;
        for (int i = 0; i < ROWS; i++) addSlot(new Hidden(books, i));
        addDataSlot(more);
        addDataSlot(uses);
        if (player != null) fill();
    }

    /** The books shown: a book item each, or empty past the last. */
    public ItemStack book(int row) {
        return books.getItem(row);
    }

    public int more() {
        return more.get();
    }

    /** The staff's uses left, or -1 in creative. */
    public int uses() {
        return uses.get();
    }

    private ItemStack staff() {
        ItemStack stack = player.getItemInHand(hand);
        return stack.getItem() instanceof BookStaffItem ? stack : null;
    }

    private void fill() {
        List<BookLedger.Entry> all = BookLedger.of(player.level().getServer(), player.getUUID());
        shown = all.subList(0, Math.min(ROWS, all.size()));
        more.set(all.size() - shown.size());
        ItemStack staff = staff();
        uses.set(player.hasInfiniteMaterials() ? -1 : staff == null ? 0 : BookStaffItem.usesLeft(staff));
        for (int i = 0; i < ROWS; i++) books.setItem(i, i < shown.size() ? stack(shown.get(i)) : ItemStack.EMPTY);
    }

    /** A book as the client sees it. */
    private ItemStack stack(BookLedger.Entry e) {
        var server = player.level().getServer();
        BookEntity flying = BookLedger.flying(server, e);
        if (flying != null) BookLedger.seen(flying);
        boolean loaded = flying != null || BookLedger.nest(server, e) != null;
        CompoundTag tag = new CompoundTag();
        tag.putString("id", e.id.toString());
        if (e.name != null) tag.putString("name", e.name);
        tag.putInt("ribbon", e.ribbon);
        tag.putInt("mode", e.mode.ordinal());
        tag.putFloat("health", e.health);
        tag.putFloat("max_health", e.maxHealth);
        tag.putString("dimension", e.dimension.identifier().toString());
        Vec3 at = e.pos;
        tag.putDouble("x", at.x);
        tag.putDouble("y", at.y);
        tag.putDouble("z", at.z);
        tag.putBoolean("nest", e.nest != null);
        tag.putBoolean("loaded", loaded);
        if (e.ability != null) {
            tag.putString("ability", e.ability);
            tag.putInt("ability_level", e.abilityLevel);
        }
        ItemStack stack = new ItemStack(Items.BOOK);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** A row's mode button, the bulk buttons, or the start of a ticked order. */
    @Override
    public boolean clickMenuButton(Player by, int id) {
        ItemStack staff = player == null || by != player ? null : staff();
        if (staff == null || id < 0 || id > ORDER) return false;
        long now = player.level().getGameTime();
        if (id == ORDER) {
            order = now;
            paid = false;
            return false;
        }
        var server = player.level().getServer();
        boolean changed = false;
        if (id >= ALL) {
            if (!BookStaffItem.canSpend(staff, player)) return false;
            BookEntity.Mode to = BookEntity.Mode.values()[id - ALL];
            for (BookLedger.Entry e : BookLedger.of(server, player.getUUID())) changed |= BookLedger.setMode(server, e, to);
            if (changed) BookStaffItem.spend(staff, player, hand);
        } else {
            int row = id / MODES;
            boolean inOrder = now - order <= ORDER_TICKS;
            if (row >= shown.size() || !(inOrder && paid) && !BookStaffItem.canSpend(staff, player)) return false;
            changed = BookLedger.setMode(server, shown.get(row), BookEntity.Mode.values()[id % MODES]);
            if (changed && !(inOrder && paid)) {
                BookStaffItem.spend(staff, player, hand);
                paid = inOrder;
            }
        }
        if (changed) fill();
        return changed;
    }

    /** Read again now and then while open: the books move, rest, fight and come into reach. */
    @Override
    public void broadcastChanges() {
        if (player != null && ++refresh % REFRESH == 0) fill();
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player by) {
        return by.isAlive();
    }

    /** Nothing in it can be taken, moved or clicked. */
    @Override
    //? if >1.21.1
    public void clicked(int slot, int button, ContainerInput input, Player by) {}
    //? else
    //public void clicked(int slot, int button, net.minecraft.world.inventory.ClickType input, Player by) {}

    @Override
    public ItemStack quickMoveStack(Player by, int slot) {
        return ItemStack.EMPTY;
    }

    /** A slot only for carrying a book's details to the client: never drawn, never taken. */
    private static final class Hidden extends Slot {
        Hidden(SimpleContainer container, int index) {
            //? if >1.21.1
            super(container, index, -10000, -10000, Slot.Section.CONTAINER);
            //? else
            //super(container, index, -10000, -10000);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean isActive() {
            return false;
        }
    }
}
