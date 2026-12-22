package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.compat.Tags;
import net.minecraft.world.item.Items;
import dev.chickensplash.bookrooms.book.BookArmorItem;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.book.BooksMenu;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
//? if >1.21.1
import net.minecraft.client.input.KeyEvent;
import dev.chickensplash.bookrooms.compat.Compat;
import dev.chickensplash.bookrooms.compat.ItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * The book staff's menu (see {@link BooksMenu}): the player's flying books in a list, drawn with the game's
 * own widgets. Click a book to pick it (or not), as many as you like, then a button below: the modes and Drop (back
 * into its item, dropped where it is) are orders and cost the staff a use each, Disown is free. With none
 * picked the modes go to every book in reach. Each row: the book in its ribbon colour, its name, enchantments (as many
 * as fit, the rest counted and all in a tooltip), hearts and whether it rests in a nest; on the right its mode, how far
 * away it is and which way, and its coordinates. Books out of reach (beyond simulation distance) are greyed and can
 * only be disowned. By each book is a slot with the armour it wears, as in a horse's inventory: clicking it opens
 * {@link ArmorScreen}, which dresses that book, or every picked one if it is among them. Text too long for its place ends in dots.
 */
public final class BooksScreen extends Screen implements MenuAccess<BooksMenu> {
    private static final int HEADER = 32, FOOTER = 94, ROW_HEIGHT = 40, GAP = 4, MAX_WIDTH = 359;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF808080, AMBER = 0xFFE4A23C, RED = 0xFFFF6060, PURPLE = 0xFFB9A0E0;
    /** The modes' colours, in their order. */
    private static final int[] MODE_COLOURS = {0xFFE4A23C, 0xFF8AB4F0};
    /** The stances', in theirs. */
    private static final int[] STANCE_COLOURS = {0xFFF08070, 0xFFC8C8C8, 0xFF8FC77C};
    /** The eight ways from east round by south, as their lang keys end. */
    private static final String[] WAYS = {"e", "se", "s", "sw", "w", "nw", "n", "ne"};

    private final BooksMenu menu;
    /** The book ids of the picked rows. */
    private final Set<String> picked = new HashSet<>();
    private BookList list;
    private final List<Button> bulk = new ArrayList<>();
    private Button heal, drop, disown;
    /** The buttons' icons: the game's own items (and the mod's), as in the armour picker. */
    private final java.util.Map<Button, ItemStack> icons = new java.util.LinkedHashMap<>();

    public BooksScreen(BooksMenu menu, Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override
    public BooksMenu getMenu() {
        return menu;
    }

    @Override
    protected void init() {
        list = addRenderableWidget(new BookList(minecraft, width, height - HEADER - FOOTER, HEADER));
        list.rebuild();
        bulk.clear();
        icons.clear();
        ItemLike[] orders = {Items.LEAD, Items.BOOKSHELF, Items.IRON_SWORD, Items.SHIELD, Items.POPPY};
        for (int i = 0; i < BooksMenu.ORDERS; i++) {
            int order = i;
            boolean mode = i < BooksMenu.MODES;
            Button b = button(mode ? 0 : 1, mode ? i : i - BooksMenu.MODES, mode ? BooksMenu.MODES : BooksMenu.ORDERS - BooksMenu.MODES,
                orders[i], Component.translatable(key(i)), () -> tellAll(order));
            b.setTooltip(Tooltip.create(Component.translatable(key(i) + ".tooltip")));
            bulk.add(b);
        }
        heal = button(2, 0, 4, Items.PAPER, Component.translatable("bookrooms.books.heal"), this::healPicked);
        drop = button(2, 1, 4, Content.flyingBook(), Component.translatable("bookrooms.books.drop"), this::dropPicked);
        disown = button(2, 2, 4, Items.SHEARS, Component.translatable("bookrooms.books.disown"), () -> disown(Set.copyOf(picked)));
        button(2, 3, 4, Items.OAK_DOOR, CommonComponents.GUI_DONE, this::onClose);
    }

    /** The lang key of an order: a mode's or a stance's name. */
    private static String key(int order) {
        return order < BooksMenu.MODES ? BookEntity.Mode.values()[order].key() : BookEntity.Stance.values()[order - BooksMenu.MODES].key();
    }

    /** The list's width, and each row of buttons'. */
    private int rowWidth() {
        return Math.min(MAX_WIDTH, width - 28);
    }

    /** One of so many buttons in a row under the list, together as wide as it. */
    private Button button(int down, int across, int of, ItemLike icon, Component label, Runnable press) {
        int left = across * (rowWidth() + GAP) / of, right = (across + 1) * (rowWidth() + GAP) / of - GAP;
        Button button = addRenderableWidget(Button.builder(label, b -> press.run())
            .bounds(width / 2 - rowWidth() / 2 + left, height - FOOTER + 19 + down * 24, right - left, 20).build());
        icons.put(button, new ItemStack(icon));
        return button;
    }

    @Override
    public void tick() {
        super.tick();
        if (list != null && list.children().size() != count()) list.rebuild();
        boolean any = false;
        for (Row row : list.children()) any |= row.inReach() && (picked.isEmpty() || picked.contains(row.id()));
        for (Button b : bulk) b.active = any && menu.uses() != 0;
        int need = 0, have = paper();
        for (Row row : list.children()) if (toHeal(row)) need += row.paper();
        boolean free = minecraft.player.getAbilities().instabuild;
        heal.active = need > 0 && (free || have > 0) && menu.uses() != 0;
        heal.setTooltip(Tooltip.create(need == 0 ? Component.translatable("bookrooms.books.heal.whole")
            : free ? Component.translatable("bookrooms.books.heal.free", need) : Component.translatable("bookrooms.books.heal.tooltip", need, have)));
        drop.active = !picked.isEmpty() && any && menu.uses() != 0;
        disown.active = !picked.isEmpty();
        Component none = picked.isEmpty() ? Component.translatable("bookrooms.books.pick_first") : null;
        drop.setTooltip(Tooltip.create(none != null ? none : Component.translatable("bookrooms.books.drop.tooltip")));
        disown.setTooltip(none == null ? null : Tooltip.create(none));
    }

    /** How many books the menu holds now. */
    private int count() {
        int n = 0;
        while (n < BooksMenu.ROWS && !menu.book(n).isEmpty()) n++;
        return n;
    }

    @Override
    //? if >1.21.1 {
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
    //?} else {
    /*public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        GuiGraphicsExtractor g = new GuiGraphicsExtractor(graphics, mouseX, mouseY, partial);
    *///?}
        icons.forEach((button, icon) -> {
            g.item(icon, button.getX() + 3, button.getY() + 2);
        });
        MutableComponent under = Component.empty();
        if (menu.uses() >= 0) under.append(menu.uses() == 0 ? Component.translatable("bookrooms.books.worn_out")
            : Component.translatable("bookrooms.books.uses", menu.uses()));
        if (menu.more() > 0) under.append(menu.uses() >= 0 ? " · " : "").append(Component.translatable("bookrooms.books.more", menu.more()));
        boolean alone = menu.uses() < 0 && menu.more() <= 0;
        g.centeredText(font, title, width / 2, alone ? 12 : 7, WHITE);
        if (!alone) g.centeredText(font, under, width / 2, 19, menu.uses() == 0 ? RED : GREY);
        if (list.children().isEmpty()) {
            g.centeredText(font, Component.translatable("bookrooms.books.none"), width / 2, HEADER + 20, GREY);
        }
        g.centeredText(font, picked.isEmpty() ? Component.translatable("bookrooms.books.none_picked")
            : Component.translatable("bookrooms.books.picked", picked.size()), width / 2, height - FOOTER + 6, GREY);
    }

    /** One button press here: one menu button click per book (as the enchanting table sends its own). */
    private void tell(int row, int order) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row * BooksMenu.ORDERS + order);
    }

    /** The bulk buttons: every book in reach (one click), or the picked ones (an order, then a click each): one use either way. */
    private void tellAll(int order) {
        if (picked.isEmpty()) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ALL + order);
            return;
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ORDER);
        for (Row row : list.children()) {
            if (row.inReach() && !row.has(order) && picked.contains(row.id())) tell(row.index, order);
        }
    }

    /** Whether the Heal button is for this book: a hurt one in reach, and picked if any are. */
    private boolean toHeal(Row row) {
        return row.inReach() && row.paper() > 0 && (picked.isEmpty() || picked.contains(row.id()));
    }

    /** Paper to the picked books, or every one in reach, as one order: top row first, while it lasts. */
    private void healPicked() {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ORDER);
        for (Row row : list.children()) if (toHeal(row)) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.HEAL + row.index);
    }

    /** How much paper the player carries. */
    private int paper() {
        int n = 0;
        Inventory inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).is(net.minecraft.world.item.Items.PAPER)) n += inventory.getItem(i).getCount();
        return n;
    }

    /** The picked books in reach back to their items, as one order: the last row first, as the rows below one move up when it goes. */
    private void dropPicked() {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ORDER);
        for (int i = list.children().size() - 1; i >= 0; i--) {
            Row row = list.children().get(i);
            if (row.inReach() && picked.contains(row.id())) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.DROP + row.index);
        }
    }

    /** The books in reach with these ids put on this kind of armour from the player's inventory, top row first while it lasts, or take theirs off (null). */
    private void dress(Set<String> ids, BookArmorItem.Kind kind) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ARMOR + (kind == null ? BooksMenu.NONE : kind.ordinal()));
        for (int row = 0, n = count(); row < n; row++) {
            CompoundTag d = ItemData.customData(menu.book(row));
            if (Tags.boolOr(d, "loaded", false) && ids.contains(Tags.string(d, "id").orElse(""))) tell(row, 0);
        }
    }

    /** How many of this kind of book armour the player carries. */
    private int carried(BookArmorItem.Kind kind) {
        int n = 0;
        Inventory inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (BookArmorItem.kind(inventory.getItem(i)) == kind) n += inventory.getItem(i).getCount();
        return n;
    }

    /** The armour a book's details say it wears, or null. */
    private static BookArmorItem.Kind armor(CompoundTag d) {
        String id = Tags.string(d, "armor").orElse("");
        for (BookArmorItem.Kind kind : BookArmorItem.Kind.values()) if (kind.id().toString().equals(id)) return kind;
        return null;
    }

    private static ItemStack stack(BookArmorItem.Kind kind) {
        //? if >=1.21.2
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(kind.id()));
        //? else
        //return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(kind.id()));
    }

    /** Asks first, then disowns these books: the last row first, as the rows below one move up when it goes. */
    private void disown(Set<String> ids) {
        if (ids.isEmpty()) return;
        Component question = ids.size() == 1 ? Component.translatable("bookrooms.books.disown.one")
            : Component.translatable("bookrooms.books.disown.many", ids.size());
        show(new ConfirmScreen(yes -> {
            // (The server may have closed the menu meanwhile.)
            if (minecraft.player == null || minecraft.player.containerMenu != menu) {
                show(null);
                return;
            }
            show(this);
            if (!yes) return;
            for (int row = count() - 1; row >= 0; row--) {
                if (!ids.contains(Tags.string(ItemData.customData(menu.book(row)), "id").orElse(""))) continue;
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.DISOWN + row);
            }
            picked.removeAll(ids);
        }, question, Component.translatable("bookrooms.books.disown.message")));
    }

    private void show(Screen screen) {
        //? if >1.21.1
        minecraft.gui.setScreen(screen);
        //? else
        //minecraft.setScreen(screen);
    }

    /** An item at twice its size. */
    private static void bigItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        //? if >1.21.1 {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(2, 2);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
        //?} else
        //g.bigItem(stack, x, y);
    }

    /** A heart as over the hotbar: container, half or full. */
    private static void heart(GuiGraphicsExtractor g, String kind, int x, int y) {
        //? if >1.21.1
        g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, Compat.id("minecraft:hud/heart/" + kind), x, y, 9, 9);
        //? else
        //g.heart(kind, x, y);
    }

    /** A tooltip by the mouse, over everything else. */
    private void tooltip(GuiGraphicsExtractor g, List<FormattedCharSequence> lines) {
        //? if >1.21.1
        g.setTooltipForNextFrame(lines, g.mouseX(), g.mouseY());
        //? else
        //setTooltipForNextRenderPass(lines);
    }

    /** This text, cut short with dots if it is wider than there is room for. */
    private Component fit(Component text, int room) {
        if (font.width(text) <= room) return text;
        return Component.literal(font.plainSubstrByWidth(text.getString(), Math.max(0, room - font.width("..."))) + "...");
    }

    //? if >1.21.1 {
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
    *///?}

    /** Back to the game, telling the server the menu is closed. */
    @Override
    public void onClose() {
        minecraft.player.closeContainer();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** What to put on these books: a button for each kind of armour with how many the player carries, and one to take it off. */
    private final class ArmorScreen extends Screen {
        private static final int WIDE = 150;
        private final Set<String> ids;

        ArmorScreen(Set<String> ids) {
            super(Component.translatable("bookrooms.books.armor.title"));
            this.ids = ids;
        }

        @Override
        protected void init() {
            for (BookArmorItem.Kind kind : BookArmorItem.Kind.values()) {
                int have = carried(kind);
                put(kind.ordinal(), Component.translatable("bookrooms.books.armor.kind", Component.translatable("bookrooms.books.armor." + kind.key()), have),
                    () -> choose(kind)).active = have > 0;
            }
            boolean any = false;
            for (int row = 0, n = count(); row < n; row++) {
                CompoundTag d = ItemData.customData(menu.book(row));
                any |= armor(d) != null && ids.contains(Tags.string(d, "id").orElse(""));
            }
            put(6, Component.translatable("bookrooms.books.armor.off"), () -> choose(null)).active = any;
            put(7, CommonComponents.GUI_CANCEL, this::onClose);
        }

        private int left(int place) {
            return width / 2 + (place % 2 == 0 ? -WIDE - GAP / 2 : GAP / 2);
        }

        private int top(int place) {
            return height / 2 - 40 + place / 2 * 24;
        }

        private Button put(int place, Component label, Runnable press) {
            return addRenderableWidget(Button.builder(label, b -> press.run()).bounds(left(place), top(place), WIDE, 20).build());
        }

        private void choose(BookArmorItem.Kind kind) {
            // (The server may have closed the menu meanwhile.)
            if (minecraft.player != null && minecraft.player.containerMenu == menu) dress(ids, kind);
            onClose();
        }

        @Override
        //? if >1.21.1 {
        public void extractRenderState(GuiGraphicsExtractor g) {
            super.extractRenderState(g);
        //?} else {
        /*public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            super.render(graphics, mouseX, mouseY, partial);
            GuiGraphicsExtractor g = new GuiGraphicsExtractor(graphics, mouseX, mouseY, partial);
        *///?}
            g.centeredText(font, title, width / 2, height / 2 - 74, WHITE);
            g.centeredText(font, ids.size() == 1 ? Component.translatable("bookrooms.books.armor.one") : Component.translatable("bookrooms.books.armor.many", ids.size()),
                width / 2, height / 2 - 60, GREY);
            for (BookArmorItem.Kind kind : BookArmorItem.Kind.values()) g.item(BooksScreen.stack(kind), left(kind.ordinal()) + 3, top(kind.ordinal()) + 2);
        }

        /** Back to the list, or to the game if the server closed it meanwhile. */
        @Override
        public void onClose() {
            show(minecraft.player != null && minecraft.player.containerMenu == menu ? BooksScreen.this : null);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    private final class BookList extends ObjectSelectionList<Row> {
        BookList(Minecraft minecraft, int width, int height, int y) {
            //? if >1.20.1 {
            super(minecraft, width, height, y, ROW_HEIGHT);
            //?} else {
            /*// (1.20.1 takes the top and bottom, and draws dirt behind and edges unless told not to.)
            super(minecraft, width, y + height, y, y + height, ROW_HEIGHT);
            setRenderBackground(false);
            setRenderTopAndBottom(false);
            *///?}
        }

        /** A row for each book the menu holds; ticks of books no longer there are dropped. */
        void rebuild() {
            List<Row> rows = new ArrayList<>();
            Set<String> ids = new HashSet<>();
            for (int i = 0, n = count(); i < n; i++) {
                Row row = new Row(i);
                rows.add(row);
                ids.add(row.id());
            }
            picked.retainAll(ids);
            replaceEntries(rows);
        }

        @Override
        public int getRowWidth() {
            return rowWidth();
        }

        // Rows draw their own frame, when picked: the game's would go to the last one clicked.
        //? if >1.21.1 {
        @Override
        protected boolean entriesCanBeSelected() {
            return false;
        }
        //?} else {
        /*@Override
        protected void renderSelection(net.minecraft.client.gui.GuiGraphics graphics, int top, int width, int height, int outer, int inner) {}
        *///?}
    }

    private final class Row extends ObjectSelectionList.Entry<Row> {
        final int index;
        /** Where its armour slot was last drawn. */
        private int slotX, slotY;

        Row(int index) {
            this.index = index;
        }

        private CompoundTag data() {
            ItemStack stack = menu.book(index);
            return ItemData.customData(stack);
        }

        String id() {
            return Tags.string(data(), "id").orElse("");
        }

        boolean inReach() {
            return Tags.boolOr(data(), "loaded", false);
        }

        /** How many sheets of paper it needs to be whole, besides any on their way. */
        int paper() {
            return Tags.intOr(data(), "paper", 0);
        }

        BookEntity.Mode mode() {
            int m = Tags.intOr(data(), "mode", 0);
            return BookEntity.Mode.values()[Math.floorMod(m, BookEntity.Mode.values().length)];
        }

        BookEntity.Stance stance() {
            int s = Tags.intOr(data(), "stance", BookEntity.Stance.NEUTRAL.ordinal());
            return BookEntity.Stance.values()[Math.floorMod(s, BookEntity.Stance.values().length)];
        }

        /** Whether an order would change nothing for it. */
        boolean has(int order) {
            return order == mode().ordinal() || order == BooksMenu.MODES + stance().ordinal();
        }

        @Override
        //? if >1.21.1 {
        public void extractContent(GuiGraphicsExtractor g, boolean hovered) {
            int x = getX(), y = getY();
        //?} else {
        /*public void render(net.minecraft.client.gui.GuiGraphics graphics, int row, int top, int left, int wide, int high, int mouseX, int mouseY,
                boolean hovered, float partial) {
            GuiGraphicsExtractor g = new GuiGraphicsExtractor(graphics, mouseX, mouseY, partial);
            int x = left - 2, y = top - 2;
        *///?}
            CompoundTag d = data();
            boolean inReach = inReach(), pointed = hovered || list.getFocused() == this && list.isFocused() && minecraft.getLastInputType().isKeyboard();
            int across = rowWidth(), bottom = y + ROW_HEIGHT - 2;
            if (picked.contains(id())) {
                g.fill(x, y, x + across, bottom, WHITE);
                g.fill(x + 1, y + 1, x + across - 1, bottom - 1, 0xFF000000);
            } else if (pointed) g.fill(x, y, x + across, bottom, 0x20FFFFFF);
            int ribbon = BookEntity.ribbonRgb(DyeColor.byId(Tags.intOr(d, "ribbon", DyeColor.RED.getId())));
            g.fill(x + 3, y + 3, x + 6, bottom - 3, 0xFF000000 | ribbon);
            bigItem(g, menu.book(index), x + 8, y + 3);

            slotX = x + 43;
            slotY = y + 10;
            boolean atSlot = inReach && atSlot(g.mouseX(), g.mouseY());
            g.fill(slotX, slotY, slotX + 18, slotY + 18, atSlot ? WHITE : DARK);
            g.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, 0xFF2B2B2B);
            BookArmorItem.Kind armor = armor(d);
            if (armor != null) g.item(stack(armor), slotX + 1, slotY + 1);

            int text = x + 66, end = x + across - 5, grey = inReach ? GREY : DARK;
            // Its mode, then its stance.
            int orders = right(g, Component.translatable(stance().key()), end, y + 5, STANCE_COLOURS[stance().ordinal()]);
            orders += right(g, Component.literal(" · "), end - orders, y + 5, DARK);
            orders += right(g, Component.translatable(mode().key()), end - orders, y + 5, MODE_COLOURS[mode().ordinal()]);
            int room = end - orders - 8 - text;
            g.text(font, fit(name(d), room), text, y + 5, inReach ? WHITE : GREY);

            room = end - right(g, away(d), end, y + 16, grey) - 8 - text;
            List<Component> enchantments = enchantments(d);
            g.text(font, enchantments.isEmpty() ? Component.translatable("bookrooms.books.no_ability") : some(enchantments, room),
                text, y + 16, enchantments.isEmpty() ? DARK : PURPLE);

            room = end - right(g, coordinates(d), end, y + 27, grey) - 8 - text;
            int hearts = hearts(g, d, text, y + 26);
            g.text(font, fit(state(d, inReach), room - hearts), text + hearts, y + 27, inReach ? grey : AMBER);

            if (hovered) {
                List<FormattedCharSequence> tooltip = new ArrayList<>();
                if (atSlot) {
                    tooltip.add((armor == null ? Component.translatable("bookrooms.books.armor.none") : stack(armor).getHoverName()).getVisualOrderText());
                    tooltip.add(Component.translatable("bookrooms.books.armor.change").withStyle(ChatFormatting.GRAY).getVisualOrderText());
                } else if (enchantments.size() > 1) for (Component e : enchantments) tooltip.add(e.copy().withStyle(ChatFormatting.GRAY).getVisualOrderText());
                if (!inReach) tooltip.addAll(font.split(Component.translatable("bookrooms.books.out_of_reach.tooltip"), 200));
                if (!tooltip.isEmpty()) tooltip(g, tooltip);
            }
        }

        /** Text that ends here; how wide it is. */
        private int right(GuiGraphicsExtractor g, Component line, int end, int y, int colour) {
            int wide = font.width(line);
            g.text(font, line, end - wide, y, colour);
            return wide;
        }

        /** Its health as hearts; how much room they take. */
        private int hearts(GuiGraphicsExtractor g, CompoundTag d, int x, int y) {
            int half = (int) Math.ceil(Tags.floatOr(d, "health", 0)), all = Math.min(10, (int) Math.ceil(Tags.floatOr(d, "max_health", 0) / 2));
            for (int i = 0; i < all; i++) {
                heart(g, "container", x + i * 8, y);
                if (half > i * 2) heart(g, half == i * 2 + 1 ? "half" : "full", x + i * 8, y);
            }
            return all * 8 + 5;
        }

        /** As many of these as there is room for, then how many more there are. */
        private Component some(List<Component> all, int room) {
            for (int n = all.size(); n > 0; n--) {
                MutableComponent line = Component.empty();
                for (int i = 0; i < n; i++) line.append(i > 0 ? ", " : "").append(all.get(i));
                if (n < all.size()) line.append(" +" + (all.size() - n));
                if (font.width(line) <= room) return line;
            }
            return fit(all.get(0), room);
        }

        private Component name(CompoundTag d) {
            String name = Tags.string(d, "name").orElse("");
            return name.isEmpty() ? Component.translatable("entity.bookrooms.book") : Component.literal(name);
        }

        /** Its enchantments as an enchanted book names them (Fire Aspect II): its ability first, then those it only carries, by name. */
        private List<Component> enchantments(CompoundTag d) {
            List<Component> all = new ArrayList<>();
            Tags.read(d, "carried", BookEntity.CARRIED).orElse(java.util.Map.of()).forEach((id, level) -> {
                Component name = enchantment(id, level);
                if (name != null) all.add(name);
            });
            all.sort(java.util.Comparator.comparing(Component::getString));
            Component ability = enchantment(Tags.string(d, "ability").orElse(""), Tags.intOr(d, "ability_level", 1));
            if (ability != null) all.add(0, ability);
            return all;
        }

        /** An enchantment's name and level, or null if there is none of this id. */
        private Component enchantment(String id, int level) {
            if (id.isEmpty() || minecraft.level == null) return null;
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, Compat.id(id));
            return minecraft.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).get(key)
                .map(h -> Compat.enchantmentName(h, level))
                .map(c -> (Component) Component.literal(c.getString())).orElse(null);
        }

        /** Whether it flies or rests in a nest, or that it is out of reach. */
        private Component state(CompoundTag d, boolean inReach) {
            return Component.translatable(!inReach ? "bookrooms.books.out_of_reach"
                : Tags.boolOr(d, "nest", false) ? "bookrooms.books.in_nest" : "bookrooms.books.flying");
        }

        /** Where it is, or was last seen: how far and which way, or which dimension. */
        private Component away(CompoundTag d) {
            double x = Tags.doubleOr(d, "x", 0), y = Tags.doubleOr(d, "y", 0), z = Tags.doubleOr(d, "z", 0);
            String dimension = Tags.string(d, "dimension").orElse("");
            var player = minecraft.player;
            if (player.level().dimension().identifier().toString().equals(dimension)) {
                double dx = x - player.getX(), dy = y - player.getY(), dz = z - player.getZ(), flat = Math.sqrt(dx * dx + dz * dz);
                // Mostly over or under the player (another floor): that, rather than a compass point.
                String way = Math.abs(dy) > flat ? dy > 0 ? "up" : "down" : WAYS[Math.floorMod(Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8)];
                return Component.translatable("bookrooms.books.away", Math.round(Math.sqrt(flat * flat + dy * dy)),
                    Component.translatable("bookrooms.books.way." + way));
            }
            return Component.translatableWithFallback("bookrooms.dimension." + dimension.replace(':', '.'), dimension);
        }

        private Component coordinates(CompoundTag d) {
            return Component.literal((int) Math.floor(Tags.doubleOr(d, "x", 0)) + ", " + (int) Math.floor(Tags.doubleOr(d, "y", 0)) + ", "
                + (int) Math.floor(Tags.doubleOr(d, "z", 0)));
        }

        private boolean atSlot(double x, double y) {
            return x >= slotX && x < slotX + 18 && y >= slotY && y < slotY + 18;
        }

        /** A click: on its armour slot, what to wear (for every picked book, if it is one of them); anywhere else, picks it. */
        private boolean click(double x, double y) {
            if (!inReach() || !atSlot(x, y)) return pick();
            show(new ArmorScreen(picked.contains(id()) ? Set.copyOf(picked) : Set.of(id())));
            return true;
        }

        private boolean pick() {
            if (!picked.remove(id())) picked.add(id());
            return true;
        }

        // A click picks it, or space or enter with the arrow keys on it.
        //? if >1.21.1 {
        @Override
        public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean twice) {
            return event.isLeftMouse() && click(event.x(), event.y());
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            return event.isSelection() && pick();
        }
        //?} else {
        /*@Override
        public boolean mouseClicked(double x, double y, int button) {
            return button == 0 && click(x, y);
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            return net.minecraft.client.gui.navigation.CommonInputs.selected(key) && pick();
        }
        *///?}

        /** What the narrator reads out. */
        @Override
        public Component getNarration() {
            CompoundTag d = data();
            MutableComponent line = Component.empty();
            if (picked.contains(id())) line.append(Component.translatable("bookrooms.books.is_picked")).append(", ");
            line.append(name(d)).append(", ").append(Component.translatable(mode().key()));
            for (Component e : enchantments(d)) line.append(", ").append(e);
            if (armor(d) != null) line.append(", ").append(stack(armor(d)).getHoverName());
            return line.append(", ").append(state(d, inReach())).append(", ").append(away(d));
        }
    }
}
