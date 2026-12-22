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

    public int mouseX() {
        return mouseX;
    }

    public int mouseY() {
        return mouseY;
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

    // An item at twice its size.
    public void bigItem(ItemStack stack, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(2, 2, 1);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    // A heart as over the hotbar: container, half or full.
    public void heart(String kind, int x, int y) {
        //? if >1.20.1 {
        graphics.blitSprite(net.minecraft.resources.ResourceLocation.withDefaultNamespace("hud/heart/" + kind), x, y, 9, 9);
        //?} else
        //graphics.blit(new net.minecraft.resources.ResourceLocation("textures/gui/icons.png"), x, y, kind.equals("container") ? 16 : kind.equals("full") ? 52 : 61, 0, 9, 9);
    }

    // A widget of the game's, drawn here.
    public void widget(AbstractWidget widget) {
        widget.render(graphics, mouseX, mouseY, partial);
    }
}
*///?}
