package dev.wrench.module.client;

import dev.wrench.config.ProfileManager;
import dev.wrench.core.Category;
import dev.wrench.core.Keys;
import dev.wrench.core.Module;
import dev.wrench.core.ModuleManager;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.ModeSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.gui.Theme;
import dev.wrench.render.Overlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Watermark, info bar, module list, accent color and a few global overlay settings. */
public final class InterfaceModule extends Module {
    private final ModeSetting accent = add(new ModeSetting("Accent", "Pink", "Pink", "Violet", "Cyan", "Mint", "Rainbow"));
    private final BoolSetting watermark = add(new BoolSetting("Watermark", true));
    private final BoolSetting infoBar = add(new BoolSetting("Info bar", true));
    private final BoolSetting moduleList = add(new BoolSetting("Module list", true));
    /** Nudges the field of view used by the ESP projection if boxes sit slightly off the targets. */
    private final NumberSetting fovFix = add(new NumberSetting("ESP FOV fix", 0, -30, 30, 1));
    private final BoolSetting debug = add(new BoolSetting("Debug info", false));

    private double lastX;
    private double lastZ;
    private float bps;

    public InterfaceModule() {
        super("Interface", Category.CLIENT, GLFW.GLFW_KEY_UNKNOWN);
        hideFromList();
        enableByDefault();
        Theme.accentMode = accent;
    }

    private static String label(Module m) {
        return m.suffix() == null ? m.name : m.name + " " + m.suffix();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        double inst = Math.hypot(p.getX() - lastX, p.getZ() - lastZ) * 20.0;
        bps = inst > 100 ? 0f : bps * 0.7f + (float) inst * 0.3f;
        lastX = p.getX();
        lastZ = p.getZ();
    }

    @Override
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        Overlay.fovFix = fovFix.d();
        TextRenderer tr = mc.textRenderer;
        int accentColor = Theme.accent(0f);

        int y = 6;
        if (watermark.on()) {
            String name = "Wrench";
            String info = ProfileManager.currentId();
            String hint = Keys.name(ModuleManager.clickGui().getKey()) + " menu";
            int nameW = tr.getWidth(name);
            int infoW = tr.getWidth(info);
            int w = 10 + nameW + 9 + infoW + 9 + tr.getWidth(hint) + 8;

            Overlay.rounded(ctx, 5, y - 1, w + 2, 18, 5, Theme.withAlpha(accentColor, 0.45f));
            Overlay.rounded(ctx, 6, y, w, 16, 4, 0xE00E0E16);
            Overlay.rounded(ctx, 8, y + 3, 2, 10, 1, accentColor);
            int cx = 14;
            for (int i = 0; i < name.length(); i++) {
                String c = String.valueOf(name.charAt(i));
                ctx.drawText(tr, c, cx, y + 4, Theme.accent(i * 0.08f), true);
                cx += tr.getWidth(c);
            }
            int ix = cx + 9;
            ctx.fill(ix - 5, y + 4, ix - 4, y + 12, 0x50FFFFFF);
            ctx.drawText(tr, info, ix, y + 4, 0xFFC8C8D8, false);
            int hx = ix + infoW + 9;
            ctx.fill(hx - 5, y + 4, hx - 4, y + 12, 0x50FFFFFF);
            ctx.drawText(tr, hint, hx, y + 4, Theme.TEXT_DIM, false);
            y += 20;
        }

        if (infoBar.on() && mc.player != null) {
            ClientPlayerEntity p = mc.player;
            int ping = 0;
            if (mc.getNetworkHandler() != null) {
                PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                if (entry != null) ping = entry.getLatency();
            }
            String text = String.format(Locale.ROOT, "XYZ %d %d %d   %.1f BPS   %d ms",
                    p.getBlockX(), p.getBlockY(), p.getBlockZ(), bps, ping);
            int w = tr.getWidth(text) + 14;
            Overlay.rounded(ctx, 6, y, w, 14, 4, 0xC00E0E16);
            Overlay.rounded(ctx, 8, y + 3, 2, 8, 1, Theme.accent(0.3f));
            ctx.drawText(tr, text, 14, y + 3, 0xFFC8C8D8, false);
            y += 18;
        }

        if (debug.on()) {
            String d = "view " + (Overlay.viewOk ? "ok" : "off") + "   fov " + Math.round(Overlay.lastFov)
                    + "   esp " + Overlay.espDrawn;
            ctx.drawText(tr, d, 8, y, Theme.TEXT_DIM, true);
        }

        if (moduleList.on()) {
            List<Module> list = new ArrayList<>();
            for (Module m : ModuleManager.all()) if (m.isEnabled() && !m.isHidden()) list.add(m);
            list.sort(Comparator.comparingInt((Module m) -> tr.getWidth(label(m))).reversed());

            int sw = ctx.getScaledWindowWidth();
            int ry = 5;
            int i = 0;
            for (Module m : list) {
                String text = label(m);
                int w = tr.getWidth(text) + 10;
                int x = sw - w - 5;
                int color = Theme.accent(i * 0.07f);
                Overlay.rounded(ctx, x, ry, w, 12, 3, 0xB00E0E16);
                Overlay.rounded(ctx, sw - 8, ry + 2, 2, 8, 1, color);
                ctx.drawText(tr, m.name, x + 5, ry + 2, color, true);
                if (m.suffix() != null) {
                    ctx.drawText(tr, " " + m.suffix(), x + 5 + tr.getWidth(m.name), ry + 2, 0xFF9090A0, true);
                }
                ry += 14;
                i++;
            }
        }
    }
}
