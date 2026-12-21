package dev.chickensplash.bookrooms.client;

import dev.chickensplash.bookrooms.compat.Tags;
import dev.chickensplash.bookrooms.book.BookEntity;
import dev.chickensplash.bookrooms.book.BooksMenu;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * The book staff's menu (see {@link BooksMenu}): the player's flying books in a list, drawn with the game's
 * own widgets. Each row: a tick box, the book in its ribbon colour, its name and ability, where it is and its
 * health, and its mode on a button that moves it to the next. Below, buttons that tell every book (or the ticked
 * ones) a mode, and the staff's uses left: each order costs one. Books out of reach (in unloaded chunks) are
 * greyed and can't be told anything.
 */
public final class BooksScreen extends Screen implements MenuAccess<BooksMenu> {
    private static final int HEADER = 32, FOOTER = 60, ROW_HEIGHT = 24, ROW_WIDTH = 310, MODE_WIDTH = 64;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFFA0A0A0, DARK = 0xFF707070;

    private final BooksMenu menu;
    /** The book ids of the ticked rows. */
    private final Set<String> ticked = new HashSet<>();
    private BookList list;
    private final List<Button> bulk = new ArrayList<>();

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
        BookEntity.Mode[] modes = BookEntity.Mode.values();
        int buttonWidth = 64, gap = 4, labelWidth = 90;
        int x = (width - labelWidth - modes.length * (buttonWidth + gap) + gap) / 2 + labelWidth;
        for (BookEntity.Mode mode : modes) {
            bulk.add(addRenderableWidget(Button.builder(Component.translatable(mode.key()), b -> tellAll(mode))
                .bounds(x, height - FOOTER + 6, buttonWidth, 20).build()));
            x += buttonWidth + gap;
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
            .bounds(width / 2 - 100, height - 30, 200, 20).build());
    }

    @Override
    public void tick() {
        super.tick();
        if (list != null && list.children().size() != count()) list.rebuild();
        boolean any = false;
        for (Row row : list.children()) any |= row.loaded();
        for (Button b : bulk) b.active = any && menu.uses() != 0;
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
        g.centeredText(font, title, width / 2, 12, WHITE);
        if (menu.more() > 0) g.centeredText(font, Component.translatable("bookrooms.books.more", menu.more()), width / 2, 22, GREY);
        if (list.children().isEmpty()) {
            g.centeredText(font, Component.translatable("bookrooms.books.none"), width / 2, HEADER + 20, GREY);
        }
        Component label = ticked.isEmpty() ? Component.translatable("bookrooms.books.set_all")
            : Component.translatable("bookrooms.books.set_ticked", ticked.size());
        Button first = bulk.get(0);
        g.text(font, label, first.getX() - 6 - font.width(label), first.getY() + 6, WHITE);
        if (menu.uses() >= 0) {
            Component uses = menu.uses() == 0 ? Component.translatable("bookrooms.books.worn_out")
                : Component.translatable("bookrooms.books.uses", menu.uses());
            g.text(font, uses, 8, height - 24, menu.uses() == 0 ? 0xFFFF6060 : GREY);
        }
    }

    /** One button press here: one menu button click per book (as the enchanting table sends its own). */
    private void tell(int row, BookEntity.Mode mode) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row * BooksMenu.MODES + mode.ordinal());
    }

    /** The bulk buttons: every book in reach (one click), or the ticked ones (an order, then a click each): one use either way. */
    private void tellAll(BookEntity.Mode mode) {
        if (ticked.isEmpty()) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ALL + mode.ordinal());
            return;
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BooksMenu.ORDER);
        for (Row row : list.children()) {
            if (row.loaded() && row.mode() != mode && ticked.contains(row.id())) tell(row.index, mode);
        }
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

    /** A tick box with no label, which says when it is ticked or unticked. */
    private Checkbox tickBox(boolean selected, java.util.function.Consumer<Boolean> changed) {
        //? if >1.20.1 {
        return Checkbox.builder(Component.empty(), font).selected(selected).onValueChange((box, on) -> changed.accept(on)).build();
        //?} else {
        /*return new Checkbox(0, 0, 20, 20, Component.empty(), selected, false) {
            @Override
            public void onPress() {
                super.onPress();
                changed.accept(selected());
            }
        };
        *///?}
    }

    private final class BookList extends ContainerObjectSelectionList<Row> {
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
            ticked.retainAll(ids);
            for (Row row : rows) row.tick = tickBox(ticked.contains(row.id()), on -> {
                if (on) ticked.add(row.id());
                else ticked.remove(row.id());
            });
            replaceEntries(rows);
        }

        @Override
        public int getRowWidth() {
            return Math.min(ROW_WIDTH, width - 20);
        }
    }

    private final class Row extends ContainerObjectSelectionList.Entry<Row> {
        final int index;
        Checkbox tick;
        final Button mode;

        Row(int index) {
            this.index = index;
            mode = Button.builder(Component.empty(), b -> tell(index, mode().next())).size(MODE_WIDTH, 20).build();
        }

        private CompoundTag data() {
            ItemStack stack = menu.book(index);
            return ItemData.customData(stack);
        }

        String id() {
            return Tags.string(data(), "id").orElse("");
        }

        boolean loaded() {
            return Tags.boolOr(data(), "loaded", false);
        }

        BookEntity.Mode mode() {
            int m = Tags.intOr(data(), "mode", 0);
            return BookEntity.Mode.values()[Math.floorMod(m, BookEntity.Mode.values().length)];
        }

        @Override
        //? if >1.21.1 {
        public void extractContent(GuiGraphicsExtractor g, boolean hovered) {
            int x = getContentX(), y = getContentY(), high = getContentHeight(), right = getContentRight();
        //?} else {
        /*public void render(net.minecraft.client.gui.GuiGraphics graphics, int row, int top, int left, int wide, int high, int mouseX, int mouseY,
                boolean hovered, float partial) {
            GuiGraphicsExtractor g = new GuiGraphicsExtractor(graphics, mouseX, mouseY, partial);
            int x = left, y = top, right = left + wide;
        *///?}
            CompoundTag d = data();
            boolean loaded = Tags.boolOr(d, "loaded", false);
            tick.active = loaded;
            tick.setX(x);
            tick.setY(y + (high - tick.getHeight()) / 2);
            //? if >1.21.1
            tick.extractRenderState(g);
            //? else
            //g.widget(tick);
            int icon = x + 22;
            g.item(menu.book(index), icon, y + 2);
            int ribbon = BookEntity.ribbonRgb(DyeColor.byId(Tags.intOr(d, "ribbon", DyeColor.RED.getId())));
            g.fill(icon + 17, y + 1, icon + 20, y + 19, 0xFF000000 | ribbon);
            int text = icon + 25;
            String name = Tags.string(d, "name").orElse("");
            Component title = name.isEmpty() ? Component.translatable("entity.bookrooms.book") : Component.literal(name);
            g.text(font, title, text, y + 1, loaded ? WHITE : GREY);
            Component ability = ability(d);
            if (ability != null) g.text(font, ability, text + font.width(title) + 6, y + 1, loaded ? 0xFFB79CFF : DARK);
            g.text(font, details(d, loaded), text, y + 11, loaded ? GREY : DARK);
            mode.setMessage(Component.translatable(mode().key()));
            mode.active = loaded && menu.uses() != 0;
            mode.setTooltip(loaded ? null : Tooltip.create(Component.translatable("bookrooms.books.out_of_reach.tooltip")));
            mode.setX(right - MODE_WIDTH);
            mode.setY(y + (high - 20) / 2);
            //? if >1.21.1
            mode.extractRenderState(g);
            //? else
            //g.widget(mode);
        }

        /** Its ability as an enchanted book names it (Fire Aspect II), or null. */
        private Component ability(CompoundTag d) {
            String id = Tags.string(d, "ability").orElse("");
            if (id.isEmpty() || minecraft.level == null) return null;
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, Compat.id(id));
            return minecraft.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).get(key)
                .map(h -> Compat.enchantmentName(h, Tags.intOr(d, "ability_level", 1)))
                .map(c -> (Component) Component.literal(c.getString())).orElse(null);
        }

        /** Where it is (how far, or which dimension), whether in a nest, its health, and whether it's out of reach. */
        private Component details(CompoundTag d, boolean loaded) {
            MutableComponent line = Component.empty();
            if (Tags.boolOr(d, "nest", false)) line.append(Component.translatable("bookrooms.books.in_nest")).append(" · ");
            String dimension = Tags.string(d, "dimension").orElse("");
            var player = minecraft.player;
            if (player.level().dimension().identifier().toString().equals(dimension)) {
                double dx = Tags.doubleOr(d, "x", 0) - player.getX(), dy = Tags.doubleOr(d, "y", 0) - player.getY(), dz = Tags.doubleOr(d, "z", 0) - player.getZ();
                line.append(Component.translatable("bookrooms.books.away", Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz))));
            } else {
                line.append(Component.translatableWithFallback("bookrooms.dimension." + dimension.replace(':', '.'), dimension));
            }
            line.append(" · ").append(Component.translatable("bookrooms.books.health",
                number(Tags.floatOr(d, "health", 0)), number(Tags.floatOr(d, "max_health", 0))));
            if (!loaded) line.append(" · ").append(Component.translatable("bookrooms.books.out_of_reach"));
            return line;
        }

        private static String number(float f) {
            return f == Math.round(f) ? Integer.toString(Math.round(f)) : String.format(java.util.Locale.ROOT, "%.1f", f);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(tick, mode);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(tick, mode);
        }
    }
}
