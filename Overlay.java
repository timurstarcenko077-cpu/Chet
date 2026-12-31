package dev.wrench.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** 2D drawing helpers for ESP-style overlays, projected from world space onto the HUD. */
public final class Overlay {
    /** Tick progress of the current frame, set by ModuleManager before the HUD modules run. */
    public static float partial;
    /** Added to the field of view when projecting. Use it if boxes sit slightly off the targets. */
    public static double fovFix;
    public static boolean viewOk;
    public static double lastFov;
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

    /** Camera of this frame, or null outside first person. */
    public static View view(DrawContext ctx, MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || !mc.options.getPerspective().isFirstPerson()) {
            viewOk = false;
            return null;
        }
        viewOk = true;
        lastFov = mc.options.getFov().getValue() + fovFix;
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
}
