package dev.wrench.render;

import dev.wrench.gui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 2D drawing helpers for ESP-style overlays, projected from world space onto the HUD. */
public final class Overlay {
    /** Tick progress of the current frame, set by ModuleManager before the HUD modules run. */
    public static float partial;
    /** Added to the field of view when projecting. Use it if boxes sit slightly off the targets. */
    public static double fovFix;
    public static boolean viewOk;
    public static double lastFov;
    /** Field-of-view multiplier the game applies for speed and flying, smoothed per frame. */
    private static float fovMult = 1f;
    public static int espDrawn;

    private Overlay() {}

    public static final class View {
        private final double cx, cy, cz, fov;
        private final float yaw, pitch;
        private final int w, h;

        View(double cx, double cy, double cz, float yaw, float pitch, double fov, int w, int h) {
            this.cx = cx; this.cy = cy; this.cz = cz;
            this.yaw = yaw; this.pitch = pitch; this.fov = fov;
            this.w = w; this.h = h;
        }

        public float[] project(double x, double y, double z) {
            return ScreenProjection.project(cx, cy, cz, yaw, pitch, fov, w, h, x, y, z);
        }
    }

    /** Call once per frame: follows the FOV change the game applies when sprinting, flying or under a speed effect. */
    public static void updateFov(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            fovMult = 1f;
            return;
        }
        float walk = p.getAbilities().getWalkSpeed();
        float f = 1f;
        if (p.getAbilities().flying) f *= 1.1f;
        if (walk > 0f) f *= (p.getMovementSpeed() / walk + 1f) / 2f;
        if (!Float.isFinite(f) || f <= 0f) f = 1f;
        float scale = mc.options.getFovEffectScale().getValue().floatValue();
        float target = 1f + (f - 1f) * scale;
        fovMult += (target - fovMult) * 0.4f;
    }

    /** Camera of this frame, or null outside first person. */
    public static View view(DrawContext ctx, MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || !mc.options.getPerspective().isFirstPerson()) {
            viewOk = false;
            return null;
        }
        viewOk = true;
        lastFov = mc.options.getFov().getValue() * fovMult + fovFix;
        Vec3d eye = p.getCameraPosVec(partial);
        return new View(eye.x, eye.y, eye.z, p.getYaw(partial), p.getPitch(partial),
                lastFov, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
    }

    /** Screen bounds {minX, minY, maxX, maxY} of a world box, or null if any corner is behind the camera. */
    public static float[] bounds(View v, Box b) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            float[] p = v.project((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ);
            if (p == null) return null;
            minX = Math.min(minX, p[0]);
            minY = Math.min(minY, p[1]);
            maxX = Math.max(maxX, p[0]);
            maxY = Math.max(maxY, p[1]);
        }
        return new float[]{minX, minY, maxX, maxY};
    }

    public static void line(DrawContext ctx, float x1, float y1, float x2, float y2, int color, int width) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len < 0.5f || len > 6000f) return;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x1, y1);
        m.rotate((float) Math.atan2(dy, dx));
        ctx.fill(0, 0, Math.round(len), Math.max(1, width), color);
        m.popMatrix();
    }

    public static void outline(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, y2 - 1, x2, y2, color);
        ctx.fill(x1, y1, x1 + 1, y2, color);
        ctx.fill(x2 - 1, y1, x2, y2, color);
    }

    public static void corners(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        int l = Math.max(3, Math.min(14, Math.min(x2 - x1, y2 - y1) / 4));
        ctx.fill(x1, y1, x1 + l, y1 + 1, color);
        ctx.fill(x1, y1, x1 + 1, y1 + l, color);
        ctx.fill(x2 - l, y1, x2, y1 + 1, color);
        ctx.fill(x2 - 1, y1, x2, y1 + l, color);
        ctx.fill(x1, y2 - 1, x1 + l, y2, color);
        ctx.fill(x1, y2 - l, x1 + 1, y2, color);
        ctx.fill(x2 - l, y2 - 1, x2, y2, color);
        ctx.fill(x2 - 1, y2 - l, x2, y2, color);
    }

    /** Filled rectangle with rounded corners. */
    public static void rounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    /** Left-to-right gradient. */
    public static void hGradient(DrawContext ctx, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < w; i++) {
            ctx.fill(x + i, y, x + i + 1, y + h, Theme.lerp(c1, c2, w <= 1 ? 0f : i / (float) (w - 1)));
        }
    }

    public static void outline(DrawContext ctx, int x1, int y1, int x2, int y2, int color, int thickness) {
        for (int i = 0; i < thickness; i++) outline(ctx, x1 + i, y1 + i, x2 - i, y2 - i, color);
    }

    public static void corners(DrawContext ctx, int x1, int y1, int x2, int y2, int color, int thickness) {
        for (int i = 0; i < thickness; i++) corners(ctx, x1 + i, y1 + i, x2 - i, y2 - i, color);
    }

    /** The entity's face for players, a letter tile for everything else. */
    public static void head(DrawContext ctx, MinecraftClient mc, LivingEntity e, int x, int y, int size, int argb) {
        if (e instanceof PlayerEntity pe && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(pe.getUuid());
            if (entry != null) {
                PlayerSkinDrawer.draw(ctx, entry.getSkinTextures(), x, y, size, argb);
                return;
            }
        }
        rounded(ctx, x, y, size, size, 3, Theme.withAlpha(0xFF2A2A38, ((argb >>> 24) & 0xFF) / 255f));
        String name = e.getName().getString();
        String ch = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        ctx.drawText(mc.textRenderer, ch, x + (size - mc.textRenderer.getWidth(ch)) / 2, y + (size - 8) / 2, argb, true);
    }

    /** Held item and armor of an entity as a small centered row. */
    public static void items(DrawContext ctx, LivingEntity e, int centerX, int y, float scale) {
        EquipmentSlot[] slots = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        List<ItemStack> list = new ArrayList<>();
        for (EquipmentSlot slot : slots) {
            ItemStack st = e.getEquippedStack(slot);
            if (!st.isEmpty()) list.add(st);
        }
        if (list.isEmpty()) return;
        int step = Math.round(16 * scale) + 1;
        int x = centerX - list.size() * step / 2;
        var m = ctx.getMatrices();
        for (ItemStack st : list) {
            m.pushMatrix();
            m.translate(x, y);
            m.scale(scale, scale);
            ctx.drawItem(st, 0, 0);
            m.popMatrix();
            x += step;
        }
    }
}
