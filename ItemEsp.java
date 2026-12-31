package dev.wrench.module.visual;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.render.Overlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/** Dropped items, through walls. */
public final class ItemEsp extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", 64, 8, 128, 4));
    private final BoolSetting boxes = add(new BoolSetting("Boxes", true));
    private final BoolSetting labels = add(new BoolSetting("Labels", true));

    public ItemEsp() {
        super("ItemESP", Category.VISUAL, GLFW.GLFW_KEY_UNKNOWN);
    }

    @Override
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        ClientWorld w = mc.world;
        ClientPlayerEntity p = mc.player;
        Overlay.View v = Overlay.view(ctx, mc);
        if (w == null || p == null || v == null) return;

        TextRenderer tr = mc.textRenderer;
        float pt = Overlay.partial;
        Vec3d eye = p.getCameraPosVec(pt);
        double rSq = range.d() * range.d();
        int drawn = 0;

        for (Entity e : w.getEntities()) {
            if (!(e instanceof ItemEntity item)) continue;
            Vec3d pos = item.getLerpedPos(pt);
            if (eye.squaredDistanceTo(pos) > rSq) continue;

            Box box = item.getBoundingBox().offset(pos.x - item.getX(), pos.y - item.getY(), pos.z - item.getZ());
            float[] b = Overlay.bounds(v, box);
            if (b == null || ++drawn > 100) continue;

            int cx = Math.round((b[0] + b[2]) / 2f);
            int cy = Math.round((b[1] + b[3]) / 2f);
            int hw = Math.max(3, Math.round((b[2] - b[0]) / 2f));
            int hh = Math.max(3, Math.round((b[3] - b[1]) / 2f));
            int color = 0xFFFFE066;

            if (boxes.on()) {
                Overlay.outline(ctx, cx - hw - 1, cy - hh - 1, cx + hw + 1, cy + hh + 1, 0xB0000000);
                Overlay.outline(ctx, cx - hw, cy - hh, cx + hw, cy + hh, color);
            }
            if (labels.on()) {
                int count = item.getStack().getCount();
                String label = item.getStack().getName().getString() + (count > 1 ? " x" + count : "");
                int tw = tr.getWidth(label);
                ctx.fill(cx - tw / 2 - 2, cy - hh - 13, cx + tw / 2 + 2, cy - hh - 3, 0x99000000);
                ctx.drawText(tr, label, cx - tw / 2, cy - hh - 12, 0xFFFFFFFF, true);
            }
        }
    }
}
