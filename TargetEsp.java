package dev.wrench.module.visual;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.gui.Theme;
import dev.wrench.module.combat.KillAura;
import dev.wrench.render.Overlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/** Animated rings that sweep up and down the current KillAura target. */
public final class TargetEsp extends Module {
    private final KillAura killAura;

    private final NumberSetting rings = add(new NumberSetting("Rings", 3, 1, 5, 1));
    private final NumberSetting radius = add(new NumberSetting("Radius", 1.0, 0.5, 2.0, 0.1));
    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.3, 3.0, 0.1));

    public TargetEsp(KillAura killAura) {
        super("TargetESP", Category.VISUAL, GLFW.GLFW_KEY_UNKNOWN);
        this.killAura = killAura;
        enableByDefault();
    }

    @Override
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        LivingEntity t = killAura.getTarget();
        Overlay.View v = Overlay.view(ctx, mc);
        if (t == null || !t.isAlive() || v == null) return;

        float pt = Overlay.partial;
        Vec3d pos = t.getLerpedPos(pt);
        double r = (t.getWidth() * 0.5 + 0.25) * radius.d();
        double cycle = (System.currentTimeMillis() % 2000L) / 2000.0 * speed.d();
        int segs = 28;

        for (int ring = 0; ring < rings.i(); ring++) {
            double phase = (cycle - ring * 0.07) % 1.0;
            if (phase < 0) phase += 1.0;
            double yy = pos.y + (0.5 - 0.5 * Math.cos(phase * Math.PI * 2.0)) * t.getHeight();
            float alpha = 1f - ring / (float) Math.max(1, rings.i());

            float[] prev = null;
            for (int i = 0; i <= segs; i++) {
                double a = i * (Math.PI * 2.0 / segs);
                float[] cur = v.project(pos.x + Math.cos(a) * r, yy, pos.z + Math.sin(a) * r);
                if (prev != null && cur != null) {
                    int color = Theme.withAlpha(Theme.accent(i * 0.03f + ring * 0.05f), 0.95f * alpha);
                    Overlay.line(ctx, prev[0], prev[1], cur[0], cur[1], color, 2);
                }
                prev = cur;
            }
        }
    }
}
