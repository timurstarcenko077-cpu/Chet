package dev.wrench.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

final class Panel {
    static final int W = 124;
    static final int HEADER = 16;

    final String title;
    final List<Row> rows = new ArrayList<>();
    int x;
    int y;
    boolean collapsed;

    Panel(String title) { this.title = title; }

    int height() {
        int h = HEADER;
        if (!collapsed) for (Row r : rows) h += r.height();
        return h;
    }

    boolean contains(int mx, int my) {
        return mx >= x && mx < x + W && my >= y && my < y + height();
    }

    boolean inHeader(int mx, int my) {
        return mx >= x && mx < x + W && my >= y && my < y + HEADER;
    }

    void render(DrawContext ctx, TextRenderer tr, GuiInput in, boolean interactive) {
        int h = height();
        ctx.fill(x - 1, y - 1, x + W + 1, y + h + 1, Theme.withAlpha(Theme.accent(0.1f), 0.55f));
        ctx.fill(x, y, x + W, y + h, Theme.PANEL_BG);
        ctx.fillGradient(x, y, x + W, y + HEADER, Theme.withAlpha(Theme.accent(0f), 0.85f), Theme.withAlpha(Theme.accent(0.25f), 0.55f));
        ctx.drawText(tr, title, x + 6, y + 4, Theme.TEXT, true);
        String mark = collapsed ? "+" : "-";
        ctx.drawText(tr, mark, x + W - 6 - tr.getWidth(mark), y + 4, Theme.TEXT, true);

        if (collapsed) return;
        int ry = y + HEADER;
        for (Row r : rows) {
            int rh = r.height();
            if (rh == 0) continue;
            r.render(ctx, tr, x, ry, W, in, interactive);
            ry += rh;
        }
    }
}
