package dev.wrench.gui;

import dev.wrench.core.Keys;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.core.setting.Setting;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

final class Rows {
    static final int MODULE_H = 14;
    static final int SETTING_H = 13;

    private Rows() {}

    static Row forSetting(Setting<?> s) {
        if (s instanceof BoolSetting b) return new BoolRow(b);
        if (s instanceof NumberSetting n) return new NumberRow(n);
        if (s instanceof ModeSetting m) return new ModeRow(m);
        throw new IllegalArgumentException("No row for " + s.getClass().getSimpleName());
    }

    /** Module name, toggled with left click, settings with right click, key bind with middle click. */
    static final class ModuleRow implements Row {
        private final Module module;
        private final ClickGui gui;
        private final List<Row> children = new ArrayList<>();
        private boolean expanded;
        private float anim;

        ModuleRow(Module module, ClickGui gui) {
            this.module = module;
            this.gui = gui;
            for (Setting<?> s : module.getSettings()) children.add(forSetting(s));
        }

        @Override
        public int height() {
            int h = MODULE_H;
            if (expanded) for (Row r : children) h += r.height();
            return h;
        }

        @Override
        public void render(DrawContext ctx, TextRenderer tr, int x, int y, int w, GuiInput in, boolean interactive) {
            boolean hover = interactive && in.inside(x, y, w, MODULE_H);
            if (hover) {
                if (in.leftPressed) module.toggle();
                if (in.rightPressed && !children.isEmpty()) expanded = !expanded;
                if (in.middlePressed) gui.beginBind(module);
            }

            anim += ((module.isEnabled() ? 1f : 0f) - anim) * 0.25f;
            int accent = Theme.accent(y * 0.002f);
            ctx.fill(x, y, x + w, y + MODULE_H, Theme.lerp(Theme.ROW_BG, Theme.withAlpha(accent, 0.45f), anim));
            if (hover) ctx.fill(x, y, x + w, y + MODULE_H, Theme.HOVER);
            if (anim > 0.05f) ctx.fill(x, y, x + 2, y + MODULE_H, Theme.withAlpha(accent, anim));

            ctx.drawText(tr, module.name, x + 6, y + 3, module.isEnabled() ? Theme.TEXT : Theme.TEXT_SOFT, true);

            String right = gui.isBinding(module) ? "[...]"
                    : module.getKey() >= 0 ? "[" + Keys.name(module.getKey()) + "]" : "";
            int rx = x + w - 6;
            if (!children.isEmpty()) {
                String arrow = expanded ? "v" : ">";
                rx -= tr.getWidth(arrow);
                ctx.drawText(tr, arrow, rx, y + 3, Theme.TEXT_DIM, false);
                rx -= 4;
            }
            if (!right.isEmpty()) {
                ctx.drawText(tr, right, rx - tr.getWidth(right), y + 3, Theme.TEXT_DIM, false);
            }

            if (expanded) {
                int cy = y + MODULE_H;
                int total = 0;
                for (Row r : children) {
                    r.render(ctx, tr, x, cy + total, w, in, interactive);
                    total += r.height();
                }
                if (total > 0) ctx.fill(x, cy, x + 1, cy + total, Theme.withAlpha(accent, 0.6f));
            }
        }
    }

    private abstract static class SettingRow<S extends Setting<?>> implements Row {
        final S setting;

        SettingRow(S setting) { this.setting = setting; }

        @Override public int height() { return setting.isVisible() ? SETTING_H : 0; }
    }

    static final class BoolRow extends SettingRow<BoolSetting> {
        BoolRow(BoolSetting s) { super(s); }

        @Override
        public void render(DrawContext ctx, TextRenderer tr, int x, int y, int w, GuiInput in, boolean interactive) {
            if (height() == 0) return;
            boolean hover = interactive && in.inside(x, y, w, SETTING_H);
            if (hover && in.leftPressed) setting.toggle();
            ctx.fill(x, y, x + w, y + SETTING_H, hover ? Theme.HOVER : Theme.ROW_BG);
            ctx.drawText(tr, setting.name, x + 8, y + 3, Theme.TEXT_SOFT, false);
            int bx = x + w - 14;
            int by = y + 3;
            ctx.fill(bx, by, bx + 7, by + 7, 0xFF2A2A38);
            if (setting.on()) ctx.fill(bx + 1, by + 1, bx + 6, by + 6, Theme.accent(0.1f));
        }
    }

    static final class NumberRow extends SettingRow<NumberSetting> {
        private boolean dragging;

        NumberRow(NumberSetting s) { super(s); }

        @Override
        public void render(DrawContext ctx, TextRenderer tr, int x, int y, int w, GuiInput in, boolean interactive) {
            if (height() == 0) return;
            boolean hover = interactive && in.inside(x, y, w, SETTING_H);
            if (hover && in.leftPressed) dragging = true;
            if (dragging) {
                if (!in.left) {
                    dragging = false;
                } else {
                    double ratio = Math.max(0.0, Math.min(1.0, (in.mx - (x + 6)) / (double) (w - 12)));
                    setting.set(setting.min + ratio * (setting.max - setting.min));
                }
            }

            double frac = (setting.d() - setting.min) / (setting.max - setting.min);
            ctx.fill(x, y, x + w, y + SETTING_H, hover || dragging ? Theme.HOVER : Theme.ROW_BG);
            ctx.fill(x + 1, y + SETTING_H - 2, x + 1 + (int) ((w - 2) * frac), y + SETTING_H - 1, Theme.accent(0.2f));
            ctx.drawText(tr, setting.name, x + 8, y + 2, Theme.TEXT_SOFT, false);
            String v = format(setting);
            ctx.drawText(tr, v, x + w - 6 - tr.getWidth(v), y + 2, Theme.TEXT, false);
        }

        static String format(NumberSetting s) {
            if (s.step >= 1.0) return Integer.toString(s.i());
            return String.format(Locale.ROOT, s.step < 0.1 ? "%.2f" : "%.1f", s.d());
        }
    }

    static final class ModeRow extends SettingRow<ModeSetting> {
        ModeRow(ModeSetting s) { super(s); }

        @Override
        public void render(DrawContext ctx, TextRenderer tr, int x, int y, int w, GuiInput in, boolean interactive) {
            if (height() == 0) return;
            boolean hover = interactive && in.inside(x, y, w, SETTING_H);
            if (hover && in.leftPressed) setting.cycle(1);
            if (hover && in.rightPressed) setting.cycle(-1);
            ctx.fill(x, y, x + w, y + SETTING_H, hover ? Theme.HOVER : Theme.ROW_BG);
            ctx.drawText(tr, setting.name, x + 8, y + 3, Theme.TEXT_SOFT, false);
            String v = setting.get();
            ctx.drawText(tr, v, x + w - 6 - tr.getWidth(v), y + 3, Theme.accent(0.3f), false);
        }
    }

    /** Button whose action returns a short message that replaces the label for a moment. */
    static final class ButtonRow implements Row {
        private final String label;
        private final Supplier<String> action;
        private String flash;
        private long flashUntil;

        ButtonRow(String label, Supplier<String> action) {
            this.label = label;
            this.action = action;
        }

        @Override public int height() { return SETTING_H + 2; }

        @Override
        public void render(DrawContext ctx, TextRenderer tr, int x, int y, int w, GuiInput in, boolean interactive) {
            boolean hover = interactive && in.inside(x, y, w, height());
            long now = System.currentTimeMillis();
            if (hover && in.leftPressed) {
                flash = action.get();
                flashUntil = now + 1200;
            }
            boolean flashing = flash != null && now < flashUntil;
            ctx.fill(x + 3, y + 1, x + w - 3, y + height() - 1,
                    flashing ? Theme.withAlpha(Theme.accent(0f), 0.55f) : hover ? Theme.HOVER : 0x40000000);
            String text = flashing ? flash : label;
            ctx.drawText(tr, text, x + (w - tr.getWidth(text)) / 2, y + 4, Theme.TEXT, false);
        }
    }

    static final class LabelRow implements Row {
        private final Supplier<String> text;

        LabelRow(Supplier<String> text) { this.text = text; }

        @Override public int height() { return SETTING_H; }

        @Override
        public void render(DrawContext ctx, TextRenderer tr, int x, int y, int w, GuiInput in, boolean interactive) {
            ctx.fill(x, y, x + w, y + height(), Theme.ROW_BG);
            ctx.drawText(tr, tr.trimToWidth(text.get(), w - 12), x + 6, y + 3, Theme.TEXT_DIM, false);
        }
    }
}
