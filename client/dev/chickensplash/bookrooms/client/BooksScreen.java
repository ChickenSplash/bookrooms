package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.compat.Tags;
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

/**
 * The book staff's menu (see {@link BooksMenu}): the player's flying books in a list, drawn with the game's
 * own widgets. Click a book to pick it (or not), as many as you like, then a button below: the modes and Drop (back
 * into its book of Awakening, dropped where it is) are orders and cost the staff a use each, Disown is free. With none
 * picked the modes go to every book in reach. Each row: the book in its ribbon colour, its name, enchantments (as many
 * as fit, the rest counted and all in a tooltip), hearts and whether it rests in a nest; on the right its mode, how far
 * away it is and which way, and its coordinates. Books out of reach (beyond simulation distance) are greyed and can
 * only be disowned. Text too long for its place ends in dots.
 */
public final class BooksScreen extends Screen implements MenuAccess<BooksMenu> {
    private static final int HEADER = 32, FOOTER = 70, ROW_HEIGHT = 40, GAP = 4, COLUMNS = 3, MAX_COLUMN = 117;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF808080, AMBER = 0xFFE4A23C, RED = 0xFFFF6060, PURPLE = 0xFFB9A0E0;
    /** The modes' colours, in their order. */
    private static final int[] MODE_COLOURS = {0xFFE4A23C, 0xFF8FC77C, 0xFF8AB4F0};
    /** The eight ways from east round by south, as their lang keys end. */
    private static final String[] WAYS = {"e", "se", "s", "sw", "w", "nw", "n", "ne"};

    private final BooksMenu menu;
    /** The book ids of the picked rows. */
    private final Set<String> picked = new HashSet<>();
    private BookList list;
    private final List<Button> bulk = new ArrayList<>();
    private Button drop, disown;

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
        for (BookEntity.Mode mode : BookEntity.Mode.values()) bulk.add(button(bulk.size(), 0, Component.translatable(mode.key()), () -> tellAll(mode)));
        drop = button(0, 1, Component.translatable("bookrooms.books.drop"), this::dropPicked);
        disown = button(1, 1, Component.translatable("bookrooms.books.disown"), () -> disown(Set.copyOf(picked)));
        button(2, 1, CommonComponents.GUI_DONE, this::onClose);
    }

    /** The width of a column of buttons: three and the gaps between are exactly as wide as the list. */
    private int column() {
        return Math.min(MAX_COLUMN, (width - 28 - (COLUMNS - 1) * GAP) / COLUMNS);
    }

    private int rowWidth() {
        return COLUMNS * column() + (COLUMNS - 1) * GAP;
    }

    private Button button(int across, int down, Component label, Runnable press) {
        return addRenderableWidget(Button.builder(label, b -> press.run())
            .bounds(width / 2 - rowWidth() / 2 + across * (column() + GAP), height - FOOTER + 19 + down * 24, column(), 20).build());
    }

    @Override
    public void tick() {
        super.tick();
        if (list != null && list.children().size() != count()) list.rebuild();
        boolean any = false;
        for (Row row : list.children()) any |= row.inReach() && (picked.isEmpty() || picked.contains(row.id()));
        for (Button b : bulk) b.active = any && menu.uses() != 0;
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
    private void tell(int row, BookEntity.Mode mode) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row * BooksMenu.MODES + mode.ordinal());
    }

    /** The bulk buttons: every book in reach (one click), or the picked ones (an order, then a click each): one use either way. */
    private void tellAll(BookEntity.Mode mode) {
        if (picked.isEmpty()) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ALL + mode.ordinal());
            return;
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ORDER);
        for (Row row : list.children()) {
            if (row.inReach() && row.mode() != mode && picked.contains(row.id())) tell(row.index, mode);
        }
    }

    /** The picked books in reach back to their books of Awakening, as one order: the last row first, as the rows below one move up when it goes. */
    private void dropPicked() {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ORDER);
        for (int i = list.children().size() - 1; i >= 0; i--) {
            Row row = list.children().get(i);
            if (row.inReach() && picked.contains(row.id())) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.DROP + row.index);
        }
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

        BookEntity.Mode mode() {
            int m = Tags.intOr(data(), "mode", 0);
            return BookEntity.Mode.values()[Math.floorMod(m, BookEntity.Mode.values().length)];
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

            int text = x + 45, end = x + across - 5, grey = inReach ? GREY : DARK;
            int room = end - right(g, Component.translatable(mode().key()), end, y + 5, MODE_COLOURS[mode().ordinal()]) - 8 - text;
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
                if (enchantments.size() > 1) for (Component e : enchantments) tooltip.add(e.copy().withStyle(ChatFormatting.GRAY).getVisualOrderText());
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

        private boolean pick() {
            if (!picked.remove(id())) picked.add(id());
            return true;
        }

        // A click picks it, or space or enter with the arrow keys on it.
        //? if >1.21.1 {
        @Override
        public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean twice) {
            return event.isLeftMouse() && pick();
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            return event.isSelection() && pick();
        }
        //?} else {
        /*@Override
        public boolean mouseClicked(double x, double y, int button) {
            return button == 0 && pick();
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
            return line.append(", ").append(state(d, inReach())).append(", ").append(away(d));
        }
    }
}
