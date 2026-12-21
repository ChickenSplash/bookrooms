package dev.chickensplash.bookrooms.client.compat;

// Before 1.21.2 only: the render-state way of drawing that the mod's renderers are written for (see MobRenderer).
//? if <1.21.2 {
/*import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

// What the books screen draws with, as the game's own from 26.1: here, drawn at once with GuiGraphics.
public final class GuiGraphicsExtractor {
    private final GuiGraphics graphics;
    private final int mouseX, mouseY;
    private final float partial;

    public GuiGraphicsExtractor(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        this.graphics = graphics;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.partial = partial;
    }

    public void centeredText(Font font, Component text, int x, int y, int color) {
        graphics.drawCenteredString(font, text, x, y, color);
    }

    public void text(Font font, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color);
    }

    public void item(ItemStack stack, int x, int y) {
        graphics.renderItem(stack, x, y);
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        graphics.fill(x0, y0, x1, y1, color);
    }

    // A widget of the game's, drawn here.
    public void widget(AbstractWidget widget) {
        widget.render(graphics, mouseX, mouseY, partial);
    }
}
*///?}
