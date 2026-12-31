package dev.wrench.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

interface Row {
    /** Height in pixels; 0 hides the row. */
    int height();

    /** interactive is false when another panel covers the mouse. */
    void render(DrawContext ctx, TextRenderer tr, int x, int y, int w, GuiInput in, boolean interactive);
}
