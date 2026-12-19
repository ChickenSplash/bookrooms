package dev.chickensplash.bookrooms.mob;

import dev.chickensplash.bookrooms.Bookrooms;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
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
 * click (as the enchanting table's): button {@code row * MODES + mode}. Only books in loaded chunks hear it.
 */
public final class BooksMenu extends AbstractContainerMenu {
    /** The most books the menu shows; any more are counted below the list. */
    public static final int ROWS = 128;
    public static final int MODES = BookEntity.Mode.values().length;
    /** How often (ticks) the list is read again while open. */
    private static final int REFRESH = 10;

    private final SimpleContainer books = new SimpleContainer(ROWS);
    /** How many books there are beyond ROWS. */
    private final DataSlot more = DataSlot.standalone();
    /** The server's player (null on the client), and the books as last sent, row by row. */
    private final ServerPlayer player;
    private List<BookLedger.Entry> shown = List.of();
    private int refresh;

    /** On the client, from the game's packet. */
    public BooksMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    /** On the server: the staff's use. */
    public BooksMenu(int id, Inventory inventory, ServerPlayer player) {
        super(Bookrooms.booksMenu(), id);
        this.player = player;
        for (int i = 0; i < ROWS; i++) addSlot(new Hidden(books, i));
        addDataSlot(more);
        if (player != null) fill();
    }

    /** The books shown: a book item each, or empty past the last. */
    public ItemStack book(int row) {
        return books.getItem(row);
    }

    public int more() {
        return more.get();
    }

    private void fill() {
        List<BookLedger.Entry> all = BookLedger.of(player.level().getServer(), player.getUUID());
        shown = all.subList(0, Math.min(ROWS, all.size()));
        more.set(all.size() - shown.size());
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
        ItemStack stack = new ItemStack(Items.BOOK);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** A row's mode button, or the bulk buttons (sent once per book). */
    @Override
    public boolean clickMenuButton(Player by, int id) {
        if (player == null || by != player || id < 0) return false;
        int row = id / MODES;
        if (row >= shown.size()) return false;
        if (!BookLedger.setMode(player.level().getServer(), shown.get(row), BookEntity.Mode.values()[id % MODES])) return false;
        fill();
        return true;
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
    public void clicked(int slot, int button, ContainerInput input, Player by) {}

    @Override
    public ItemStack quickMoveStack(Player by, int slot) {
        return ItemStack.EMPTY;
    }

    /** A slot only for carrying a book's details to the client: never drawn, never taken. */
    private static final class Hidden extends Slot {
        Hidden(SimpleContainer container, int index) {
            super(container, index, -10000, -10000, Slot.Section.CONTAINER);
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
