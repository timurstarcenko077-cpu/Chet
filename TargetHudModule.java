package dev.wrench.module.visual;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.gui.Theme;
import dev.wrench.module.combat.KillAura;
import dev.wrench.render.Overlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** Card for the current KillAura target: face, name, animated health bar, equipment. */
public final class TargetHudModule extends Module {
    private final KillAura killAura;

    private final ModeSetting anchor = add(new ModeSetting("Anchor", "Crosshair", "Crosshair", "Top left", "Bottom"));
    private final NumberSetting offX = add(new NumberSetting("X offset", 0, -300, 300, 1));
    private final NumberSetting offY = add(new NumberSetting("Y offset", 0, -300, 300, 1));
    private final BoolSetting animate = add(new BoolSetting("Animate bar", true));
    private final BoolSetting showDistance = add(new BoolSetting("Distance", true));
    private final BoolSetting items = add(new BoolSetting("Items", true));
    private final NumberSetting scale = add(new NumberSetting("Scale", 0.85, 0.5, 1.5, 0.05));

    private LivingEntity shown;
    private long lastSeen;
    private long lastFrame;
    private float frac;
    private float trail;
    private boolean editMode;
    private boolean dragging;
    private double dragDx, dragDy;
    private int editX = -1, editY = -1;
    private boolean mouseWasDown;
    private String fightResult = "";
    private long resultUntil;
    private LivingEntity resultTarget;

    public boolean isEditMode() { return editMode; }
    public void setEditMode(boolean value) { editMode = value; dragging = false; mouseWasDown = false; }
    public void setScaleValue(double value) { scale.set(value); }
    public void setShowDistance(boolean value) { showDistance.set(value); }
    public void setItems(boolean value) { items.set(value); }
    public void setAnchorValue(String value) { anchor.set(value); }
    public void setOffsetX(double value) { offX.set(value); }
    public void setOffsetY(double value) { offY.set(value); }


    public TargetHudModule(KillAura killAura) {
        super("TargetHUD", Category.VISUAL, GLFW.GLFW_KEY_H);
        this.killAura = killAura;
        enableByDefault();
    }

    static float healthFraction(float health, float max) {
        if (!Float.isFinite(health) || !Float.isFinite(max) || max <= 0f) return 0f;
        return Math.min(1f, Math.max(0f, health / max));
    }

    @Override
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        LivingEntity t = killAura.getTarget();
        long now = System.currentTimeMillis();
        if (shown != null && !shown.isAlive() && shown == resultTarget) {
            fightResult = "WIN";
            resultUntil = now + 5000;
            resultTarget = null;
        }
        if (mc.player != null && mc.player.getHealth() <= 0 && shown != null) {
            fightResult = "LOSE";
            resultUntil = now + 5000;
        }
        if (t != null && t.isAlive()) {
            if (t != shown) {
                resultTarget = t;
                fightResult = "";
                shown = t;
                frac = trail = healthFraction(t.getHealth(), t.getMaxHealth());
            }
            lastSeen = now;
        }
        if (mc.player == null) return;
        if (shown == null && !editMode) return;

        long idle = shown == null ? 0 : now - lastSeen;
        float alpha = editMode ? 1f : (idle < 500 ? 1f : 1f - Math.min(1f, (idle - 500) / 400f));
        if (!editMode && alpha <= 0f) {
            shown = null;
            return;
        }

        LivingEntity e = shown;
        float goal = e == null ? 0.72f : healthFraction(e.getHealth(), e.getMaxHealth());
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (animate.on()) {
            frac += (goal - frac) * Math.min(1f, dt * 14f);
            if (trail < frac) trail = frac;
            else trail += (frac - trail) * Math.min(1f, dt * 3f);
        } else {
            frac = trail = goal;
        }

        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int w = 178;
        int h = items.on() ? 62 : 46;
        float sc = scale.f();
        int wScreen = Math.round(w * sc);
        int x;
        int y;
        if (editX >= 0 && editY >= 0) {
            x = editX; y = editY;
        } else {
            switch (anchor.get()) {
                case "Top left" -> { x = 8; y = 44; }
                case "Bottom" -> { x = sw / 2 - wScreen / 2; y = sh - 100; }
                default -> { x = sw / 2 + 24; y = sh / 2 + 16; }
            }
            x += offX.i(); y += offY.i();
        }
        if (editMode) {
            long handle = mc.getWindow().getHandle();
            double[] cx = new double[1], cy = new double[1];
            GLFW.glfwGetCursorPos(handle, cx, cy);
            double mx = cx[0] * sw / Math.max(1.0, mc.getWindow().getWidth());
            double my = cy[0] * sh / Math.max(1.0, mc.getWindow().getHeight());
            boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (down && !mouseWasDown && mx >= x && mx <= x + wScreen && my >= y && my <= y + h * sc) {
                dragging = true; dragDx = mx - x; dragDy = my - y;
            }
            if (dragging && down) {
                x = Math.max(0, Math.min(sw - wScreen, (int)(mx - dragDx)));
                y = Math.max(0, Math.min(sh - Math.round(h * sc), (int)(my - dragDy)));
                editX = x; editY = y;
                offX.set(x - (anchor.is("Bottom") ? sw / 2 - wScreen / 2 : anchor.is("Top left") ? 8 : sw / 2 + 24));
                offY.set(y - (anchor.is("Bottom") ? sh - 100 : anchor.is("Top left") ? 44 : sh / 2 + 16));
            }
            if (!down) dragging = false;
            mouseWasDown = down;
        }
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(sc, sc);
        x = 0;
        y = 0;

        int accent = Theme.accent(0f);
        int white = Theme.withAlpha(0xFFFFFFFF, alpha);

        Overlay.rounded(ctx, x - 1, y - 1, w + 2, h + 2, 7, Theme.withAlpha(accent, 0.40f * alpha));
        Overlay.rounded(ctx, x, y, w, h, 6, Theme.withAlpha(0xFF0E0E16, 0.90f * alpha));

        Overlay.rounded(ctx, x + 6, y + 6, 34, 34, 4, Theme.withAlpha(0xFF22222E, alpha));
        if (e != null) Overlay.head(ctx, mc, e, x + 7, y + 7, 32, white);
        else {
            Overlay.rounded(ctx, x + 7, y + 7, 32, 32, 4, Theme.withAlpha(0xFF343448, alpha));
            ctx.drawText(tr, "?", x + 20, y + 19, white, true);
        }

        int tx = x + 46;
        int tw = w - 52;
        ctx.drawText(tr, tr.trimToWidth(e == null ? "Target preview" : e.getName().getString(), tw - 40), tx, y + 8, white, true);
        if (now < resultUntil && !fightResult.isEmpty()) {
            int resultColor = fightResult.equals("WIN") ? 0xFF55FF88 : 0xFFFF5566;
            ctx.drawText(tr, fightResult, x + w - 7 - tr.getWidth(fightResult), y + 34,
                    Theme.withAlpha(resultColor, alpha), true);
        }
        if (showDistance.on()) {
            String d = String.format(Locale.ROOT, "%.1fm", e == null ? 3.4 : mc.player.distanceTo(e));
            ctx.drawText(tr, d, x + w - 7 - tr.getWidth(d), y + 8, Theme.withAlpha(0xFFA0A0B0, alpha), true);
        }

        int by = y + 21;
        int hpColor = Theme.lerp(0xFFFF5566, 0xFF55FF88, frac);
        Overlay.rounded(ctx, tx, by, tw, 8, 3, Theme.withAlpha(0xFF2A2A38, alpha));
        int trailW = Math.max(6, Math.round(tw * trail));
        int fillW = Math.max(6, Math.round(tw * frac));
        if (trail > frac + 0.005f) Overlay.rounded(ctx, tx, by, trailW, 8, 3, Theme.withAlpha(0xFFFF5566, 0.55f * alpha));
        Overlay.rounded(ctx, tx, by, fillW, 8, 3, Theme.withAlpha(hpColor, alpha));
        Overlay.rounded(ctx, tx + 1, by + 1, Math.max(4, fillW - 2), 3, 1, Theme.withAlpha(0xFFFFFFFF, 0.18f * alpha));

        String hp = e == null ? "14.4 / 20.0 HP" : String.format(Locale.ROOT, "%.1f / %.1f HP", e.getHealth(), e.getMaxHealth());
        ctx.drawText(tr, hp, tx, by + 12, Theme.withAlpha(0xFFD8D8E4, alpha), true);

        if (items.on() && e != null) Overlay.items(ctx, e, x + w / 2, y + h - 18, 0.9f);
        matrices.popMatrix();
        if (editMode) {
            ctx.drawText(tr, "TARGET HUD EDIT  |  drag with LMB  |  .hud done to save", Math.max(4, x), Math.max(4, y - 12), Theme.accent(0f), true);
        }
    }
}
