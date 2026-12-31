package dev.wrench.module.visual;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.gui.Theme;
import dev.wrench.module.combat.KillAura;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** Health card for the current KillAura target. */
public final class TargetHudModule extends Module {
    private final KillAura killAura;

    private final ModeSetting anchor = add(new ModeSetting("Anchor", "Crosshair", "Crosshair", "Top left", "Bottom"));
    private final NumberSetting offX = add(new NumberSetting("X offset", 0, -300, 300, 1));
    private final NumberSetting offY = add(new NumberSetting("Y offset", 0, -300, 300, 1));
    private final BoolSetting animate = add(new BoolSetting("Animate bar", true));
    private final BoolSetting showDistance = add(new BoolSetting("Distance", true));

    private LivingEntity shown;
    private long lastSeen;
    private long lastFrame;
    private float frac;
    private float trail;

    public TargetHudModule(KillAura killAura) {
        super("TargetHUD", Category.VISUAL, GLFW.GLFW_KEY_H);
        this.killAura = killAura;
        enableByDefault();
    }

    static float healthFraction(float health, float max) {
        if (!Float.isFinite(health) || !Float.isFinite(max) || max <= 0f) return 0f;
        return Math.min(1f, Math.max(0f, health / max));
    }

    private static int colorFor(float f) {
        if (f > 0.5f) return 0xFF55FF88;
        if (f > 0.25f) return 0xFFFFE066;
        return 0xFFFF5566;
    }

    @Override
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        LivingEntity t = killAura.getTarget();
        long now = System.currentTimeMillis();
        if (t != null && t.isAlive()) {
            if (t != shown) {
                shown = t;
                frac = trail = healthFraction(t.getHealth(), t.getMaxHealth());
            }
            lastSeen = now;
        }
        if (shown == null || mc.player == null) return;

        long idle = now - lastSeen;
        float alpha = idle < 500 ? 1f : 1f - Math.min(1f, (idle - 500) / 400f);
        if (alpha <= 0f) {
            shown = null;
            return;
        }

        LivingEntity e = shown;
        float goal = healthFraction(e.getHealth(), e.getMaxHealth());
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
        int w = 150;
        int h = 44;
        int x;
        int y;
        switch (anchor.get()) {
            case "Top left" -> { x = 8; y = 44; }
            case "Bottom" -> { x = sw / 2 - w / 2; y = sh - 96; }
            default -> { x = sw / 2 + 24; y = sh / 2 + 16; }
        }
        x += offX.i();
        y += offY.i();

        int white = Theme.withAlpha(0xFFFFFFFF, alpha);
        ctx.fill(x, y, x + w, y + h, Theme.withAlpha(0xFF101018, 0.85f * alpha));
        ctx.fill(x, y, x + w, y + 2, Theme.withAlpha(Theme.accent(0f), alpha));
        ctx.drawText(tr, e.getName().getString(), x + 6, y + 6, white, true);
        if (showDistance.on()) {
            String d = String.format(Locale.ROOT, "%.1fm", mc.player.distanceTo(e));
            ctx.drawText(tr, d, x + w - 6 - tr.getWidth(d), y + 6, Theme.withAlpha(0xFFA0A0B0, alpha), true);
        }

        int bx = x + 6;
        int by = y + 19;
        int bw = w - 12;
        ctx.fill(bx, by, bx + bw, by + 7, Theme.withAlpha(0xFF2A2A38, alpha));
        ctx.fill(bx, by, bx + Math.round(bw * trail), by + 7, Theme.withAlpha(0xFFFF5566, 0.6f * alpha));
        ctx.fill(bx, by, bx + Math.round(bw * frac), by + 7, Theme.withAlpha(colorFor(frac), alpha));

        String hp = String.format(Locale.ROOT, "%.1f / %.1f   ARM %d", e.getHealth(), e.getMaxHealth(), e.getArmor());
        ctx.drawText(tr, hp, bx, by + 11, white, true);
    }
}
