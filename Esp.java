package dev.wrench.module.visual;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.gui.Theme;
import dev.wrench.render.Overlay;
import dev.wrench.util.EntityKind;
import dev.wrench.util.FriendManager;
import dev.wrench.util.TargetFilter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Wallhack. Corners / Box styles draw 2D boxes, health bar, name tag and tracers on the HUD
 * (projected from world space). The Glow style uses the vanilla outline instead (see EntityMixin).
 */
public final class Esp extends Module {
    private static Esp instance;

    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", TargetFilter.OPTIONS));
    private final NumberSetting range = add(new NumberSetting("Range", 128, 16, 256, 8));
    private final ModeSetting style = add(new ModeSetting("Style", "Corners", "Corners", "Box", "Glow"));
    private final BoolSetting fill = add(new BoolSetting("Fill", true));
    private final BoolSetting healthBar = add(new BoolSetting("Health bar", true));
    private final BoolSetting nameTag = add(new BoolSetting("Name tag", true));
    private final BoolSetting distance = add(new BoolSetting("Distance", true));
    private final NumberSetting tagScale = add(new NumberSetting("Tag scale", 0.85, 0.5, 1.5, 0.05));
    private final BoolSetting armor = add(new BoolSetting("Armor", false));
    private final BoolSetting tracers = add(new BoolSetting("Tracers", false));
    private final ModeSetting tracerFrom = add(new ModeSetting("Tracer from", "Bottom", "Bottom", "Crosshair"));
    private final ModeSetting colors = add(new ModeSetting("Color", "By type", "By type", "Accent", "Health", "Rainbow"));
    private final BoolSetting invisible = add(new BoolSetting("Invisible", true));

    public Esp() {
        super("ESP", Category.VISUAL, GLFW.GLFW_KEY_V);
        instance = this;
        for (var s : new dev.wrench.core.setting.Setting<?>[]{fill, healthBar, nameTag, distance, armor, tracers}) {
            s.visibleWhen(() -> !style.is("Glow"));
        }
        tracerFrom.visibleWhen(() -> !style.is("Glow") && tracers.on());
        tagScale.visibleWhen(() -> !style.is("Glow") && nameTag.on());
    }

    @Override public String suffix() { return style.get(); }

    private boolean allowed(ClientPlayerEntity p, LivingEntity le) {
        if (le == p || !le.isAlive()) return false;
        if (le.isInvisible() && !invisible.on()) return false;
        return TargetFilter.kindAllowed(targets.get(), EntityKind.of(le));
    }

    private int colorFor(LivingEntity le) {
        if (EntityKind.of(le) == EntityKind.PLAYER && FriendManager.isFriend(le.getName().getString())) return 0xFF55FF55;
        return switch (colors.get()) {
            case "Accent" -> Theme.accent(0f);
            case "Health" -> Theme.lerp(0xFFFF4D4D, 0xFF4DFF88, healthFraction(le));
            case "Rainbow" -> Theme.rainbow((le.getId() % 16) / 16f);
            default -> switch (EntityKind.of(le)) {
                case PLAYER -> 0xFFFF4D6D;
                case HOSTILE -> 0xFFFFA600;
                default -> 0xFF4DFF88;
            };
        };
    }

    private static float healthFraction(LivingEntity le) {
        float max = le.getMaxHealth();
        if (!Float.isFinite(max) || max <= 0f) return 0f;
        return Math.max(0f, Math.min(1f, le.getHealth() / max));
    }

    @Override
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        Overlay.espDrawn = 0;
        if (style.is("Glow")) return;
        ClientPlayerEntity p = mc.player;
        ClientWorld world = mc.world;
        Overlay.View v = Overlay.view(ctx, mc);
        if (p == null || world == null || v == null) return;

        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        float pt = Overlay.partial;
        Vec3d eye = p.getCameraPosVec(pt);
        double rSq = range.d() * range.d();
        int drawn = 0;

        for (Entity e : world.getEntities()) {
            if (!(e instanceof LivingEntity le) || !allowed(p, le)) continue;
            Vec3d pos = le.getLerpedPos(pt);
            if (eye.squaredDistanceTo(pos) > rSq) continue;

            Box box = le.getBoundingBox().offset(pos.x - le.getX(), pos.y - le.getY(), pos.z - le.getZ());
            float[] b = Overlay.bounds(v, box);
            if (b == null || b[2] - b[0] > sw * 2f || b[3] - b[1] > sh * 2f) continue;
            if (++drawn > 80) break;
            Overlay.espDrawn = drawn;

            int color = colorFor(le);
            int x1 = Math.round(b[0]), y1 = Math.round(b[1]), x2 = Math.round(b[2]), y2 = Math.round(b[3]);
            int thick = (y2 - y1) > 70 ? 2 : 1;

            if (fill.on()) ctx.fillGradient(x1, y1, x2, y2, Theme.withAlpha(color, 0.22f), Theme.withAlpha(color, 0.03f));
            if (style.is("Box")) {
                Overlay.outline(ctx, x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xC0000000, thick + 1);
                Overlay.outline(ctx, x1, y1, x2, y2, color, thick);
            } else {
                Overlay.corners(ctx, x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xC0000000, thick + 1);
                Overlay.corners(ctx, x1, y1, x2, y2, color, thick);
            }

            if (healthBar.on()) {
                float frac = healthFraction(le);
                int bx = x1 - 6;
                int bh = y2 - y1;
                int fh = Math.round(bh * frac);
                int hp = Theme.lerp(0xFFFF4D4D, 0xFF4DFF88, frac);
                Overlay.rounded(ctx, bx - 1, y1 - 1, 5, bh + 2, 2, 0xC0101018);
                ctx.fillGradient(bx, y2 - fh, bx + 3, y2, hp, Theme.lerp(hp, 0xFF000000, 0.35f));
            }

            double dist = eye.distanceTo(pos);
            if (nameTag.on()) {
                boolean player = EntityKind.of(le) == EntityKind.PLAYER;
                String label = le.getName().getString()
                        + String.format(Locale.ROOT, "  %.0f HP", le.getHealth())
                        + (distance.on() ? String.format(Locale.ROOT, "  %.0fm", dist) : "");
                int headW = player ? 11 : 0;
                int pw = tr.getWidth(label) + 10 + headW;
                float ts = tagScale.f();
                var m = ctx.getMatrices();
                m.pushMatrix();
                m.translate((x1 + x2) / 2f, y1 - 3f);
                m.scale(ts, ts);
                int px = -pw / 2;
                int py = -15;
                Overlay.rounded(ctx, px - 1, py - 1, pw + 2, 15, 4, Theme.withAlpha(color, 0.55f));
                Overlay.rounded(ctx, px, py, pw, 13, 3, 0xE0101018);
                if (player) Overlay.head(ctx, mc, le, px + 3, py + 2, 9, 0xFFFFFFFF);
                ctx.drawText(tr, label, px + 5 + headW, py + 3, 0xFFFFFFFF, true);
                m.popMatrix();
            } else if (distance.on()) {
                String d = String.format(Locale.ROOT, "%.0fm", dist);
                ctx.drawText(tr, d, (x1 + x2) / 2 - tr.getWidth(d) / 2, y2 + 3, color, true);
            }

            if (armor.on()) Overlay.items(ctx, le, (x1 + x2) / 2, y2 + 3, 0.5f);

            if (tracers.on()) {
                float ox = sw / 2f;
                float oy = tracerFrom.is("Bottom") ? sh : sh / 2f;
                Overlay.line(ctx, ox, oy, (b[0] + b[2]) / 2f, b[3], Theme.withAlpha(color, 0.85f), 1);
            }
        }
    }

    // ---- glow style, used by EntityMixin ----

    public static boolean shouldGlow(Entity e) {
        Esp i = instance;
        if (i == null || !i.isEnabled() || !i.style.is("Glow")) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        // Entities are also ticked on the integrated server thread; only touch the client's view.
        if (!mc.isOnThread()) return false;
        ClientPlayerEntity p = mc.player;
        if (p == null || !(e instanceof LivingEntity le) || !i.allowed(p, le)) return false;
        double r = i.range.d();
        return e.squaredDistanceTo(p) <= r * r;
    }

    /** RGB outline color for the glow style, or -1 for the vanilla color. */
    public static int glowColor(Entity e) {
        Esp i = instance;
        if (i == null || !shouldGlow(e) || !(e instanceof LivingEntity le)) return -1;
        return i.colorFor(le) & 0xFFFFFF;
    }
}
