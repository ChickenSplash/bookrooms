package dev.chickensplash.bookrooms.book;

import dev.chickensplash.bookrooms.Content;

import java.util.ArrayList;
import java.util.List;
import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.compat.ItemData;
import dev.chickensplash.bookrooms.compat.Tags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
//? if >1.21.1
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The book staff's menu: a list of the player's flying books (see {@link BookLedger}), drawn by the client's
 * BooksScreen. It is a container menu so the game's own packets carry it, with no networking of the mod's
 * own: each book travels as a book item in a hidden slot, its details in the item's custom data, and the
 * game keeps them in step while the menu is open. A mode chosen on the screen comes back as a menu button
 * click (as the enchanting table's): button {@code row * ORDERS + order} for one book, {@code ALL + order} for every
 * book in reach, and ORDER before the ticked books' own clicks, so the whole order costs one use. Only books
 * within simulation distance hear it. DISOWN + row disowns a book, near or far, for free (see {@link BookLedger#disown}).
 * ARMOR + a kind of book armour (or NONE, to take it off) says what the books' own clicks that follow put on them, from
 * the player's inventory, for free: they are the row's first mode button, so that every id fits in the byte 1.20.1 sends.
 * HEAL + row sends one the paper it needs to be whole, from the player's inventory (see {@link HealingPaper}), an order like a mode.
 * DROP + row turns one within simulation distance back into its item, dropped where it is, an order like a mode. Every order that changes something costs the staff one use (see {@link BookStaffItem#spend}).
 */
public final class BooksMenu extends AbstractContainerMenu {
    /** The most books the menu shows: a player's most (any more, claimed before there was a most, are counted below the list). */
    public static final int ROWS = BookEntity.MAX_PER_PLAYER;
    /** The orders a row has a button for: the modes, then the stances (see BookLedger.order). */
    public static final int MODES = BookEntity.Mode.values().length, ORDERS = MODES + BookEntity.Stance.values().length;
    /** Button ALL + order: every book in reach. ORDER: the ticked books' clicks follow (within ORDER_TICKS), one use for them all. */
    public static final int ALL = ROWS * ORDERS, ORDER = ALL + ORDERS;
    /** Button DISOWN + row: that book is the player's no longer. DROP + row: back to its item. For several, the last row first: the rows below one move up when it goes. */
    public static final int DISOWN = ORDER + 1, DROP = DISOWN + ROWS;
    /** Button ARMOR + a BookArmorItem.Kind, or + NONE: the clicks on rows that follow (within ORDER_TICKS) dress those books. */
    public static final int ARMOR = DROP + ROWS, NONE = BookArmorItem.Kind.values().length;
    /** Button HEAL + row: paper to that book. (The last ids: none may pass 255, the most 1.20.1 can send.) */
    public static final int HEAL = ARMOR + NONE + 1;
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
    /** What the rows clicked next put on (see ARMOR), and since when. */
    private int armor = NONE;
    private long dressing = -ORDER_TICKS - 1;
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
        uses.set(Compat.infinite(player) ? -1 : staff == null ? 0 : BookStaffItem.usesLeft(staff));
        for (int i = 0; i < ROWS; i++) books.setItem(i, i < shown.size() ? stack(shown.get(i)) : ItemStack.EMPTY);
    }

    /** A book as the client sees it. */
    private ItemStack stack(BookLedger.Entry e) {
        var server = player.level().getServer();
        BookEntity flying = BookLedger.flying(server, e);
        if (flying != null) BookLedger.seen(flying);
        boolean inReach = flying != null || BookLedger.nest(server, e) != null;
        CompoundTag tag = new CompoundTag();
        tag.putString("id", e.id.toString());
        if (e.name != null) tag.putString("name", e.name);
        tag.putInt("ribbon", e.ribbon);
        tag.putInt("mode", e.mode.ordinal());
        tag.putInt("stance", e.stance.ordinal());
        tag.putFloat("health", e.health);
        tag.putFloat("max_health", e.maxHealth);
        tag.putInt("paper", HealingPaper.needed(e));
        tag.putString("dimension", e.dimension.identifier().toString());
        Vec3 at = e.pos;
        tag.putDouble("x", at.x);
        tag.putDouble("y", at.y);
        tag.putDouble("z", at.z);
        tag.putBoolean("nest", e.nest != null);
        tag.putBoolean("loaded", inReach); // (Its name from when a loaded chunk was enough: older clients read it.)
        if (e.ability != null) {
            tag.putString("ability", e.ability);
            tag.putInt("ability_level", e.abilityLevel);
        }
        if (!e.carried.isEmpty()) Tags.store(tag, "carried", BookEntity.CARRIED, e.carried);
        if (e.armor != null) tag.putString("armor", e.armor);
        ItemStack stack = new ItemStack(Items.BOOK);
        ItemData.setCustomData(stack, tag);
        return stack;
    }

    /** A row's mode button, the bulk buttons, or the start of a ticked order. */
    @Override
    public boolean clickMenuButton(Player by, int id) {
        // 1.20.1 sends the id as a signed byte: those past 127 arrive negative.
        if (id < 0) id += 256;
        ItemStack staff = player == null || by != player ? null : staff();
        if (staff == null || id < 0 || id >= HEAL + ROWS) return false;
        long now = player.level().getGameTime();
        if (id == ORDER) {
            order = now;
            paid = false;
            dressing = -ORDER_TICKS - 1;
            return false;
        }
        if (id >= ARMOR && id < HEAL) {
            armor = id - ARMOR;
            dressing = now;
            return false;
        }
        if (id < ALL && now - dressing <= ORDER_TICKS) {
            if (id / ORDERS >= shown.size() || !dress(shown.get(id / ORDERS))) return false;
            fill();
            return true;
        }
        var server = player.level().getServer();
        if (id >= DISOWN && id < DROP) {
            if (id - DISOWN >= shown.size()) return false;
            BookLedger.disown(server, shown.get(id - DISOWN));
            fill();
            return true;
        }
        boolean changed = false;
        if (!(player.level() instanceof ServerLevel level)) return false;
        if (id >= ALL && id < DISOWN) {
            if (!BookStaffItem.canSpend(staff, player)) return false;
            List<DyeColor> told = new ArrayList<>();
            for (BookLedger.Entry e : BookLedger.of(server, player.getUUID())) if (BookLedger.order(server, e, id - ALL)) told.add(DyeColor.byId(e.ribbon));
            changed = !told.isEmpty();
            if (changed) {
                BookStaffItem.spend(staff, player, hand);
                BookStaffItem.chime(level, player.position());
            }
            if (changed) BookStaffItem.ordered(level, player, told);
        } else {
            int row = id >= HEAL ? id - HEAL : id >= DROP ? id - DROP : id / ORDERS;
            boolean inOrder = now - order <= ORDER_TICKS;
            if (row >= shown.size() || !(inOrder && paid) && !BookStaffItem.canSpend(staff, player)) return false;
            BookLedger.Entry e = shown.get(row);
            if (id >= HEAL) {
                changed = heal(level, e);
            } else if (id >= DROP) {
                BookEntity book = BookLedger.fetch(server, e);
                changed = book != null;
                if (changed) BookStaffItem.drop((ServerLevel) book.level(), player, book);
            } else changed = BookLedger.order(server, e, id % ORDERS);
            // (A picked order's books each add their own glyphs.)
            if (changed && id < HEAL) BookStaffItem.ordered(level, player, List.of(DyeColor.byId(e.ribbon)));
            if (changed && !(inOrder && paid)) {
                BookStaffItem.spend(staff, player, hand);
                BookStaffItem.chime(level, player.position());
                paid = inOrder;
            }
        }
        if (changed) fill();
        return changed;
    }

    /** Puts the armour chosen on a book in reach, from the player's inventory, or takes off what it wears; what comes off goes to the player. */
    private boolean dress(BookLedger.Entry e) {
        ItemStack from = ItemStack.EMPTY;
        if (armor == NONE) {
            if (e.armor == null) return false;
        } else {
            BookArmorItem.Kind kind = BookArmorItem.Kind.values()[armor];
            if (kind.id().toString().equals(e.armor)) return false;
            Inventory inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize() && from.isEmpty(); i++) {
                if (BookArmorItem.kind(inventory.getItem(i)) == kind) from = inventory.getItem(i);
            }
            if (from.isEmpty()) return false;
        }
        BookEntity book = BookLedger.fetch(player.level().getServer(), e);
        if (book == null) return false;
        ItemStack old = book.dress(from.isEmpty() ? ItemStack.EMPTY : from.copyWithCount(1));
        if (!from.isEmpty()) Compat.consume(from, 1, player);
        BookStaffItem.give(player, old);
        // The game only sends the inventory while no other menu is open: the screen counts the armour in it.
        player.inventoryMenu.broadcastChanges();
        return true;
    }

    /** Sends a book in reach the paper it needs, as far as the player's lasts (creative needs none). True if any went. */
    private boolean heal(ServerLevel level, BookLedger.Entry e) {
        var server = level.getServer();
        BookEntity flying = BookLedger.flying(server, e);
        if (flying != null) BookLedger.seen(flying);
        else if (BookLedger.nest(server, e) == null) return false;
        int need = HealingPaper.needed(e), sheets = 0;
        boolean paid = !Compat.infinite(player);
        if (!paid) sheets = need;
        Inventory inventory = player.getInventory();
        for (int i = 0; paid && i < inventory.getContainerSize() && sheets < need; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is(Items.PAPER)) continue;
            int take = Math.min(need - sheets, stack.getCount());
            stack.shrink(take);
            sheets += take;
        }
        if (sheets == 0) return false;
        HealingPaper.send(level, player, e, sheets, paid);
        // (As for armour: the game doesn't send the inventory while this menu is open.)
        player.inventoryMenu.broadcastChanges();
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
