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
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Watermark, module list, accent color and a few global overlay settings. */
public final class InterfaceModule extends Module {
    private final ModeSetting accent = add(new ModeSetting("Accent", "Pink", "Pink", "Violet", "Cyan", "Mint", "Rainbow"));
    private final BoolSetting watermark = add(new BoolSetting("Watermark", true));
    private final BoolSetting moduleList = add(new BoolSetting("Module list", true));
    /** Nudges the field of view used by the ESP projection if boxes sit slightly off the targets. */
    private final NumberSetting fovFix = add(new NumberSetting("ESP FOV fix", 0, -30, 30, 1));
    private final BoolSetting debug = add(new BoolSetting("Debug info", false));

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
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        Overlay.fovFix = fovFix.d();
        TextRenderer tr = mc.textRenderer;

        if (watermark.on()) {
            String name = "Wrench";
            String info = ProfileManager.currentId();
            String hint = Keys.name(ModuleManager.clickGui().getKey()) + " = menu";
            int x = 6;
            int y = 6;
            int nameW = tr.getWidth(name);
            int infoW = tr.getWidth(info);
            int w = 8 + nameW + 10 + infoW + 10 + tr.getWidth(hint) + 8;

            ctx.fill(x, y, x + w, y + 16, 0xB0101018);
            ctx.fill(x, y, x + w / 2, y + 1, Theme.accent(0f));
            ctx.fill(x + w / 2, y, x + w, y + 1, Theme.accent(0.3f));
            int cx = x + 8;
            for (int i = 0; i < name.length(); i++) {
                String c = String.valueOf(name.charAt(i));
                ctx.drawText(tr, c, cx, y + 4, Theme.accent(i * 0.08f), true);
                cx += tr.getWidth(c);
            }
            int ix = x + 8 + nameW + 10;
            ctx.fill(ix - 5, y + 4, ix - 4, y + 12, 0x60FFFFFF);
            ctx.drawText(tr, info, ix, y + 4, 0xFFC8C8D8, false);
            int hx = ix + infoW + 10;
            ctx.fill(hx - 5, y + 4, hx - 4, y + 12, 0x60FFFFFF);
            ctx.drawText(tr, hint, hx, y + 4, Theme.TEXT_DIM, false);

            if (debug.on()) {
                String d = "view " + (Overlay.viewOk ? "ok" : "off") + "   fov " + Math.round(Overlay.lastFov)
                        + "   esp " + Overlay.espDrawn;
                ctx.drawText(tr, d, x + 2, y + 20, Theme.TEXT_DIM, true);
            }
        }

        if (moduleList.on()) {
            List<Module> list = new ArrayList<>();
            for (Module m : ModuleManager.all()) if (m.isEnabled() && !m.isHidden()) list.add(m);
            list.sort(Comparator.comparingInt((Module m) -> tr.getWidth(label(m))).reversed());

            int sw = ctx.getScaledWindowWidth();
            int y = 4;
            int i = 0;
            for (Module m : list) {
                String text = label(m);
                int w = tr.getWidth(text);
                int x = sw - w - 7;
                int color = Theme.accent(i * 0.07f);
                ctx.fill(x - 3, y - 1, sw, y + 10, 0x80000000);
                ctx.fill(sw - 2, y - 1, sw, y + 10, color);
                ctx.drawText(tr, m.name, x, y, color, true);
                if (m.suffix() != null) {
                    ctx.drawText(tr, " " + m.suffix(), x + tr.getWidth(m.name), y, 0xFF9090A0, true);
                }
                y += 11;
                i++;
            }
        }
    }
}
