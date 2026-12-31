package dev.wrench.gui;

import dev.wrench.config.ProfileManager;
import dev.wrench.core.Category;
import dev.wrench.core.Keys;
import dev.wrench.core.Module;
import dev.wrench.core.ModuleManager;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.core.setting.Setting;
import dev.wrench.module.combat.KillAura;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One window: tabs on the left, module cards in the middle, settings of the selected module on the right.
 * Left click a card: toggle. Right click: show its settings. Middle click: bind a key.
 * Mouse buttons and keys are polled from GLFW so only the wheel needs a Screen override.
 */
public final class ClickGui extends Screen {
    private static final String[] TABS = {"Combat", "Render", "Movement", "Client", "Profiles"};
    private static final Category[] CATS = Category.values();

    private static final int GAP = 6;
    private static final int CARD_H = 40;
    private static final int MIN_CARD = 120;

    private static final int BG_WINDOW = 0xF2101018;
    private static final int BG_SIDEBAR = 0xFF0C0C13;
    private static final int BG_PANE = 0xFF151520;
    private static final int BG_CARD = 0xFF1D1D2A;
    private static final int BG_CONTROL = 0xFF262636;

    private int tab;
    private String search = "";
    private boolean searchFocused;
    private Module selected;
    private Module bindTarget;
    private NumberSetting dragSlider;

    private float contentScroll;
    private float contentTarget;
    private float contentMax;
    private float settingsScroll;
    private float settingsTarget;
    private float settingsMax;

    private int winDx;
    private int winDy;
    private int dragOx;
    private int dragOy;
    private boolean draggingWin;
    private float open;

    private String flash = "";
    private long flashUntil;
    private long bsSince;
    private long bsLast;

    private final Map<Object, float[]> enabledAnim = new IdentityHashMap<>();
    private final Map<Object, float[]> hoverAnim = new IdentityHashMap<>();
    private final Map<Object, float[]> switchAnim = new IdentityHashMap<>();
    private final float[] tabAnim = new float[TABS.length];

    // pane rectangles of the last frame, used to route the mouse wheel
    private int cX;
    private int cY;
    private int cW;
    private int cH;
    private int sX;
    private int sY;
    private int sW;
    private int sH;

    private final boolean[] mouseDown = new boolean[3];
    private final boolean[] keyDown = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private boolean primed;

    public ClickGui() {
        super(Text.literal("Wrench"));
    }

    void beginBind(Module m) { bindTarget = m; }

    boolean isBinding(Module m) { return bindTarget == m; }

    @Override public boolean shouldPause() { return false; }

    @Override public boolean shouldCloseOnEsc() { return bindTarget == null && !searchFocused; }

    @Override
    public void close() {
        ProfileManager.save(ProfileManager.currentId());
        super.close();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        float d = (float) verticalAmount * 26f;
        if (mouseX >= sX && mouseX < sX + sW && mouseY >= sY && mouseY < sY + sH) settingsTarget -= d;
        else contentTarget -= d;
        return true;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        MinecraftClient mc = MinecraftClient.getInstance();
        long handle = mc.getWindow().getHandle();
        if (!primed) prime(handle);
        GuiInput in = pollMouse(handle, mouseX, mouseY);
        if (pollKeys(handle)) return;
        TextRenderer tr = mc.textRenderer;

        open += (1f - open) * 0.2f;
        int accent = Theme.accent(0f);

        int winW = Math.min(width - 8, Math.min(780, Math.max(300, (int) (width * 0.82))));
        int winH = Math.min(height - 8, Math.min(470, Math.max(200, (int) (height * 0.82))));
        int baseX = (width - winW) / 2;
        int baseY = (height - winH) / 2;
        int wx = clamp(baseX + winDx, 0, Math.max(0, width - winW));
        int wy = clamp(baseY + winDy + Math.round((1f - open) * 14f), 0, Math.max(0, height - winH));
        int sideW = Math.min(112, winW / 4);
        int setW = Math.min(184, winW / 3);

        int sbW = Math.min(130, winW / 3);
        int sbX = wx + winW - sbW - 8;
        int sbY = wy + 6;
        boolean overSearch = in.inside(sbX, sbY, sbW, 18);
        if (in.leftPressed && in.inside(wx, wy, winW, 30) && !overSearch) {
            draggingWin = true;
            dragOx = in.mx - wx;
            dragOy = in.my - wy;
        }
        if (draggingWin) {
            if (!in.left) {
                draggingWin = false;
            } else {
                winDx = in.mx - dragOx - baseX;
                winDy = in.my - dragOy - baseY;
            }
        }
        if (in.leftPressed) searchFocused = overSearch;

        // window
        for (int i = 7; i >= 1; i--) {
            rrect(ctx, wx - i, wy - i, winW + 2 * i, winH + 2 * i, Theme.withAlpha(0xFF000000, 0.045f));
        }
        rrect(ctx, wx - 1, wy - 1, winW + 2, winH + 2, Theme.withAlpha(accent, 0.5f));
        rrect(ctx, wx, wy, winW, winH, BG_WINDOW);
        ctx.fill(wx, wy, wx + winW / 2, wy + 2, Theme.accent(0f));
        ctx.fill(wx + winW / 2, wy, wx + winW, wy + 2, Theme.accent(0.3f));

        drawSidebar(ctx, tr, in, wx, wy, sideW, winH);

        // top bar: title and search
        String title = !search.isEmpty() ? "Search" : TABS[tab];
        ctx.drawText(tr, title, wx + sideW + GAP + 2, wy + 11, Theme.TEXT, true);
        rrect(ctx, sbX, sbY, sbW, 18, searchFocused ? 0xFF303046 : BG_CONTROL);
        String shown = search.isEmpty() && !searchFocused ? "Search..." : search
                + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        ctx.drawText(tr, tr.trimToWidth(shown, sbW - 10), sbX + 5, sbY + 5,
                search.isEmpty() && !searchFocused ? Theme.TEXT_DIM : Theme.TEXT, false);

        // panes
        cX = wx + sideW + GAP;
        cY = wy + 34;
        cW = Math.max(60, winW - sideW - setW - GAP * 2);
        cH = winH - 34 - 20;
        sX = cX + cW + GAP;
        sY = cY;
        sW = Math.max(40, setW - GAP);
        sH = cH;

        contentTarget = clampF(contentTarget, 0f, contentMax);
        settingsTarget = clampF(settingsTarget, 0f, settingsMax);
        contentScroll += (contentTarget - contentScroll) * 0.3f;
        settingsScroll += (settingsTarget - settingsScroll) * 0.3f;

        rrect(ctx, cX, cY, cW, cH, BG_PANE);
        ctx.enableScissor(cX, cY, cX + cW, cY + cH);
        int used = search.isEmpty() && tab == TABS.length - 1
                ? drawProfiles(ctx, tr, in)
                : drawCards(ctx, tr, in);
        ctx.disableScissor();
        contentMax = Math.max(0f, used + GAP - cH);

        drawSettings(ctx, tr, in);

        // status bar
        String hint = bindTarget != null
                ? "Press a key for " + bindTarget.name + "   (Backspace: clear, Esc: cancel)"
                : "LMB toggle   RMB settings   MMB bind key   Wheel scroll";
        ctx.drawText(tr, tr.trimToWidth(hint, winW - sideW - 90), cX, wy + winH - 14, Theme.TEXT_DIM, false);
        if (System.currentTimeMillis() < flashUntil) {
            ctx.drawText(tr, flash, wx + winW - 8 - tr.getWidth(flash), wy + winH - 14, accent, true);
        }
    }

    private void drawSidebar(DrawContext ctx, TextRenderer tr, GuiInput in, int wx, int wy, int sideW, int winH) {
        ctx.fill(wx, wy + 2, wx + sideW, wy + winH, BG_SIDEBAR);

        String logo = "Wrench";
        int lx = wx + 12;
        for (int i = 0; i < logo.length(); i++) {
            String c = String.valueOf(logo.charAt(i));
            ctx.drawText(tr, c, lx, wy + 12, Theme.accent(i * 0.08f), true);
            lx += tr.getWidth(c);
        }
        ctx.drawText(tr, "1.21.11", wx + 12, wy + 25, Theme.TEXT_DIM, false);

        for (int i = 0; i < TABS.length; i++) {
            int bx = wx + 6;
            int by = wy + 46 + i * 28;
            int bw = sideW - 12;
            boolean hover = in.inside(bx, by, bw, 24);
            if (hover && in.leftPressed) {
                tab = i;
                search = "";
                contentTarget = 0f;
                contentScroll = 0f;
            }
            tabAnim[i] += ((tab == i && search.isEmpty() ? 1f : 0f) - tabAnim[i]) * 0.25f;
            int acc = Theme.accent(i * 0.1f);
            if (tabAnim[i] > 0.02f) rrect(ctx, bx, by, bw, 24, Theme.withAlpha(acc, 0.28f * tabAnim[i]));
            else if (hover) rrect(ctx, bx, by, bw, 24, 0x14FFFFFF);
            ctx.fill(bx, by + 5, bx + 2, by + 19, Theme.withAlpha(acc, tabAnim[i]));
            ctx.drawText(tr, TABS[i], bx + 10, by + 8, tabAnim[i] > 0.5f ? Theme.TEXT : Theme.TEXT_SOFT, tabAnim[i] > 0.5f);
        }

        int fy = wy + winH - 36;
        ctx.drawText(tr, tr.trimToWidth(ProfileManager.currentId(), sideW - 16), wx + 8, fy, Theme.TEXT_DIM, false);
        String close = "Close: " + Keys.name(ModuleManager.clickGui().getKey());
        ctx.drawText(tr, tr.trimToWidth(close, sideW - 16), wx + 8, fy + 12, Theme.TEXT_DIM, false);
    }

    // ------------------------------------------------------------------ content

    private List<Module> visibleModules() {
        List<Module> out = new ArrayList<>();
        String q = search.trim().toLowerCase(Locale.ROOT);
        for (Module m : ModuleManager.all()) {
            if (!q.isEmpty()) {
                if (m.name.toLowerCase(Locale.ROOT).contains(q)) out.add(m);
            } else if (tab < CATS.length && m.category == CATS[tab]) {
                out.add(m);
            }
        }
        return out;
    }

    private int drawCards(DrawContext ctx, TextRenderer tr, GuiInput in) {
        List<Module> mods = visibleModules();
        if (mods.isEmpty()) {
            String s = "No modules found";
            ctx.drawText(tr, s, cX + (cW - tr.getWidth(s)) / 2, cY + cH / 2 - 4, Theme.TEXT_DIM, false);
            return 0;
        }
        boolean paneHover = in.inside(cX, cY, cW, cH);
        int cols = Math.max(1, (cW - GAP) / (MIN_CARD + GAP));
        int cardW = (cW - GAP * (cols + 1)) / cols;
        int top = cY + GAP - Math.round(contentScroll);

        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int x = cX + GAP + (i % cols) * (cardW + GAP);
            int y = top + (i / cols) * (CARD_H + GAP);
            if (y + CARD_H < cY || y > cY + cH) continue;

            boolean hover = paneHover && in.inside(x, y, cardW, CARD_H);
            if (hover) {
                if (in.leftPressed) m.toggle();
                if (in.rightPressed) {
                    selected = m;
                    settingsTarget = 0f;
                    settingsScroll = 0f;
                }
                if (in.middlePressed) bindTarget = m;
            }

            float on = anim(enabledAnim, m, m.isEnabled() ? 1f : 0f, 0.22f);
            float hv = anim(hoverAnim, m, hover ? 1f : 0f, 0.25f);
            int acc = Theme.accent(i * 0.06f);
            rrect(ctx, x, y, cardW, CARD_H, BG_CARD);
            if (on > 0.02f) rrect(ctx, x, y, cardW, CARD_H, Theme.withAlpha(acc, 0.26f * on));
            if (hv > 0.02f) rrect(ctx, x, y, cardW, CARD_H, Theme.withAlpha(0xFFFFFFFF, 0.07f * hv));
            if (m == selected) outline(ctx, x, y, cardW, CARD_H, Theme.withAlpha(acc, 0.9f));
            ctx.fill(x, y + 6, x + 2, y + CARD_H - 6, Theme.withAlpha(acc, on));

            ctx.drawText(tr, tr.trimToWidth(m.name, cardW - 46), x + 9, y + 9, Theme.TEXT, true);
            String sub = bindTarget == m ? "press a key..."
                    : m.getKey() >= 0 ? "Bind: " + Keys.name(m.getKey()) : "No bind";
            ctx.drawText(tr, tr.trimToWidth(sub, cardW - 46), x + 9, y + 22, Theme.TEXT_DIM, false);
            drawSwitch(ctx, x + cardW - 32, y + (CARD_H - 12) / 2, on, acc);
        }
        int rows = (mods.size() + cols - 1) / cols;
        return GAP + rows * (CARD_H + GAP);
    }

    private int drawProfiles(DrawContext ctx, TextRenderer tr, GuiInput in) {
        boolean gate = in.inside(cX, cY, cW, cH);
        int x = cX + GAP + 2;
        int bw = Math.min(260, cW - GAP * 2 - 4);
        int y = cY + GAP - Math.round(contentScroll);
        int start = y;

        ctx.drawText(tr, tr.trimToWidth("Server profile: " + ProfileManager.currentId(), bw), x, y + 2, Theme.accent(0.1f), true);
        y += 16;
        ctx.drawText(tr, tr.trimToWidth("Saved to config/wrench. Joining a server loads its profile.", bw), x, y, Theme.TEXT_DIM, false);
        y += 16;

        if (button(ctx, tr, in, gate, x, y, bw, 22, "Save for this server")) {
            flash(ProfileManager.save(ProfileManager.currentId()) ? "Saved" : "Save failed");
        }
        y += 28;
        if (button(ctx, tr, in, gate, x, y, bw, 22, "Load this server")) {
            flash(ProfileManager.load(ProfileManager.currentId()) ? "Loaded" : "No profile yet");
        }
        y += 28;
        if (button(ctx, tr, in, gate, x, y, bw, 22, "Save as default")) {
            flash(ProfileManager.save(ProfileManager.DEFAULT) ? "Saved as default" : "Save failed");
        }
        y += 28;
        if (button(ctx, tr, in, gate, x, y, bw, 22, "Reset all settings")) {
            ModuleManager.resetAll();
            flash("Reset");
        }
        y += 38;

        ctx.drawText(tr, "KillAura presets (untuned starting points)", x, y, Theme.accent(0.2f), true);
        y += 16;
        for (String name : KillAura.PRESETS) {
            if (button(ctx, tr, in, gate, x, y, bw, 22, name)) {
                ModuleManager.killAura().applyPreset(name);
                flash("Applied " + name);
            }
            y += 28;
        }
        return y - start + GAP;
    }

    // ------------------------------------------------------------------ settings pane

    private void drawSettings(DrawContext ctx, TextRenderer tr, GuiInput in) {
        rrect(ctx, sX, sY, sW, sH, BG_PANE);
        ctx.enableScissor(sX, sY, sX + sW, sY + sH);
        boolean gate = in.inside(sX, sY, sW, sH);
        int accent = Theme.accent(0.1f);
        int left = sX + 8;
        int inner = sW - 16;
        int top = sY + 8 - Math.round(settingsScroll);
        int y = top;

        if (selected == null) {
            String a = "Right-click a module";
            String b = "to edit its settings";
            ctx.drawText(tr, a, sX + (sW - tr.getWidth(a)) / 2, sY + sH / 2 - 10, Theme.TEXT_DIM, false);
            ctx.drawText(tr, b, sX + (sW - tr.getWidth(b)) / 2, sY + sH / 2 + 2, Theme.TEXT_DIM, false);
            settingsMax = 0f;
        } else {
            Module m = selected;
            ctx.drawText(tr, tr.trimToWidth(m.name, inner), left, y, accent, true);
            y += 14;
            ctx.fill(left, y, left + inner, y + 1, Theme.withAlpha(accent, 0.5f));
            y += 8;

            boolean bindHover = gate && in.inside(left, y, inner, 22);
            if (bindHover && in.leftPressed) bindTarget = m;
            if (bindHover) rrect(ctx, left - 2, y, inner + 4, 22, 0x18FFFFFF);
            ctx.drawText(tr, "Key bind", left, y + 7, Theme.TEXT_SOFT, false);
            String key = bindTarget == m ? "[...]" : "[" + Keys.name(m.getKey()) + "]";
            ctx.drawText(tr, key, left + inner - tr.getWidth(key), y + 7, accent, false);
            y += 24;

            for (Setting<?> s : m.getSettings()) {
                if (s.isVisible()) y += settingRow(ctx, tr, in, gate, s, left, y, inner, accent);
            }

            y += 4;
            if (button(ctx, tr, in, gate, left, y, inner, 20, "Reset module")) {
                m.resetToDefaults();
                flash("Reset " + m.name);
            }
            y += 24;
            settingsMax = Math.max(0f, (y - top) + 16 - sH);
        }
        ctx.disableScissor();
    }

    private int settingRow(DrawContext ctx, TextRenderer tr, GuiInput in, boolean gate, Setting<?> s,
                           int x, int y, int w, int accent) {
        if (s instanceof BoolSetting b) {
            boolean hover = gate && in.inside(x, y, w, 22);
            if (hover && in.leftPressed) b.toggle();
            if (hover) rrect(ctx, x - 2, y, w + 4, 22, 0x18FFFFFF);
            ctx.drawText(tr, tr.trimToWidth(b.name, w - 32), x, y + 7, Theme.TEXT_SOFT, false);
            drawSwitch(ctx, x + w - 24, y + 5, anim(switchAnim, b, b.on() ? 1f : 0f, 0.3f), accent);
            return 22;
        }
        if (s instanceof NumberSetting n) {
            ctx.drawText(tr, tr.trimToWidth(n.name, w - 40), x, y + 4, Theme.TEXT_SOFT, false);
            String v = formatNumber(n);
            ctx.drawText(tr, v, x + w - tr.getWidth(v), y + 4, Theme.TEXT, false);

            int trackY = y + 19;
            if (gate && in.leftPressed && in.inside(x, y + 13, w, 16)) dragSlider = n;
            if (dragSlider == n) {
                if (!in.left) {
                    dragSlider = null;
                } else {
                    double r = Math.max(0.0, Math.min(1.0, (in.mx - x) / (double) w));
                    n.set(n.min + r * (n.max - n.min));
                }
            }
            double frac = (n.d() - n.min) / (n.max - n.min);
            int fw = (int) Math.round(w * frac);
            rrect(ctx, x, trackY, w, 4, BG_CONTROL);
            if (fw > 0) rrect(ctx, x, trackY, Math.max(2, fw), 4, accent);
            rrect(ctx, clamp(x + fw - 3, x, x + w - 7), trackY - 2, 7, 8, 0xFFFFFFFF);
            return 32;
        }
        if (s instanceof ModeSetting m) {
            boolean hover = gate && in.inside(x, y, w, 22);
            if (hover && in.leftPressed) m.cycle(1);
            if (hover && in.rightPressed) m.cycle(-1);
            if (hover) rrect(ctx, x - 2, y, w + 4, 22, 0x18FFFFFF);
            ctx.drawText(tr, tr.trimToWidth(m.name, w / 2), x, y + 7, Theme.TEXT_SOFT, false);
            String v = "< " + m.get() + " >";
            ctx.drawText(tr, v, x + w - tr.getWidth(v), y + 7, accent, false);
            return 22;
        }
        return 0;
    }

    private static String formatNumber(NumberSetting s) {
        if (s.step >= 1.0) return Integer.toString(s.i());
        return String.format(Locale.ROOT, s.step < 0.1 ? "%.2f" : "%.1f", s.d());
    }

    // ------------------------------------------------------------------ drawing helpers

    private boolean button(DrawContext ctx, TextRenderer tr, GuiInput in, boolean gate,
                           int x, int y, int w, int h, String label) {
        boolean hover = gate && in.inside(x, y, w, h);
        rrect(ctx, x, y, w, h, hover ? 0xFF34344A : BG_CONTROL);
        String t = tr.trimToWidth(label, w - 8);
        ctx.drawText(tr, t, x + (w - tr.getWidth(t)) / 2, y + (h - 8) / 2, Theme.TEXT, false);
        return hover && in.leftPressed;
    }

    private static void drawSwitch(DrawContext ctx, int x, int y, float on, int accent) {
        rrect(ctx, x, y, 24, 12, Theme.lerp(0xFF3A3A4E, accent, on));
        rrect(ctx, x + 2 + Math.round(12f * on), y + 2, 8, 8, 0xFFFFFFFF);
    }

    /** Rectangle with one-pixel chamfered corners. */
    private static void rrect(DrawContext c, int x, int y, int w, int h, int col) {
        if (w <= 2 || h <= 2) {
            c.fill(x, y, x + w, y + h, col);
            return;
        }
        c.fill(x + 1, y, x + w - 1, y + h, col);
        c.fill(x, y + 1, x + w, y + h - 1, col);
    }

    private static void outline(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + 1, col);
        c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y, x + 1, y + h, col);
        c.fill(x + w - 1, y, x + w, y + h, col);
    }

    private static float anim(Map<Object, float[]> map, Object key, float target, float speed) {
        float[] a = map.computeIfAbsent(key, k -> new float[]{target});
        a[0] += (target - a[0]) * speed;
        return a[0];
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private static float clampF(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    private void flash(String s) {
        flash = s;
        flashUntil = System.currentTimeMillis() + 1500;
    }

    // ------------------------------------------------------------------ input

    private void prime(long handle) {
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            keyDown[k] = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
        }
        mouseDown[0] = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        mouseDown[1] = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        mouseDown[2] = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        primed = true;
    }

    private GuiInput pollMouse(long handle, int mx, int my) {
        GuiInput in = new GuiInput();
        in.mx = mx;
        in.my = my;
        boolean l = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean m = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        in.left = l;
        in.right = r;
        in.middle = m;
        in.leftPressed = l && !mouseDown[0];
        in.rightPressed = r && !mouseDown[1];
        in.middlePressed = m && !mouseDown[2];
        mouseDown[0] = l;
        mouseDown[1] = r;
        mouseDown[2] = m;
        return in;
    }

    private static char charFor(int k) {
        if (k >= GLFW.GLFW_KEY_A && k <= GLFW.GLFW_KEY_Z) return (char) ('a' + (k - GLFW.GLFW_KEY_A));
        if (k >= GLFW.GLFW_KEY_0 && k <= GLFW.GLFW_KEY_9) return (char) ('0' + (k - GLFW.GLFW_KEY_0));
        if (k == GLFW.GLFW_KEY_SPACE) return ' ';
        return 0;
    }

    /** Key binding capture, search typing and the menu key. Returns true if the screen was closed. */
    private boolean pollKeys(long handle) {
        int guiKey = ModuleManager.clickGui().getKey();
        long now = System.currentTimeMillis();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean down = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
            boolean edge = down && !keyDown[k];
            keyDown[k] = down;

            boolean repeat = false;
            if (k == GLFW.GLFW_KEY_BACKSPACE && searchFocused) {
                if (edge) {
                    bsSince = now;
                    bsLast = now;
                } else if (down && now - bsSince > 400 && now - bsLast > 45) {
                    repeat = true;
                    bsLast = now;
                }
            }
            if (!edge && !repeat) continue;

            if (bindTarget != null) {
                if (k != GLFW.GLFW_KEY_ESCAPE) {
                    boolean clear = k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE;
                    bindTarget.setKey(clear ? GLFW.GLFW_KEY_UNKNOWN : k);
                }
                bindTarget = null;
                return false;
            }
            if (searchFocused) {
                if (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_ENTER) {
                    searchFocused = false;
                } else if (k == GLFW.GLFW_KEY_BACKSPACE) {
                    if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
                    contentTarget = 0f;
                } else {
                    char c = charFor(k);
                    if (c != 0 && search.length() < 24) {
                        search += c;
                        contentTarget = 0f;
                    }
                }
                continue;
            }
            if (k == guiKey) {
                close();
                return true;
            }
        }
        return false;
    }
}
