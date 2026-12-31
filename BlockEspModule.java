package dev.wrench.module.visual;

import dev.wrench.core.Category;
import dev.wrench.core.Module;
import dev.wrench.core.setting.BoolSetting;
import dev.wrench.core.setting.NumberSetting;
import dev.wrench.gui.Theme;
import dev.wrench.render.Overlay;
import dev.wrench.util.BlockScanner;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/** Boxes around blocks of interest, drawn through walls. Subclasses say which blocks and which colors. */
abstract class BlockEspModule extends Module {
    protected final NumberSetting range;
    protected final BoolSetting fill;
    protected final BoolSetting tracers;
    private final BlockScanner scanner = new BlockScanner();

    protected BlockEspModule(String name, double defaultRange, double maxRange) {
        super(name, Category.VISUAL, GLFW.GLFW_KEY_UNKNOWN);
        range = add(new NumberSetting("Range", defaultRange, 8, maxRange, 4));
        fill = add(new BoolSetting("Fill", true));
        tracers = add(new BoolSetting("Tracers", false));
    }

    /** ARGB color for this block, or 0 if it should not be shown. */
    protected abstract int colorOf(BlockState state);

    @Override protected void onEnable() { scanner.reset(); }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientWorld w = mc.world;
        ClientPlayerEntity p = mc.player;
        if (w == null || p == null) return;
        scanner.tick(w, p.getBlockPos(), range.i(), s -> colorOf(s) != 0);
    }

    @Override
    public void onHud(DrawContext ctx, MinecraftClient mc) {
        ClientWorld w = mc.world;
        ClientPlayerEntity p = mc.player;
        Overlay.View v = Overlay.view(ctx, mc);
        if (w == null || p == null || v == null) return;

        Vec3d eye = p.getCameraPosVec(Overlay.partial);
        double rSq = range.d() * range.d();
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int drawn = 0;

        for (BlockPos pos : scanner.hits()) {
            if (drawn >= 250) break;
            int color = colorOf(w.getBlockState(pos));
            if (color == 0) continue;
            if (eye.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > rSq) continue;

            float[] b = Overlay.bounds(v, new Box(pos));
            if (b == null) continue;
            drawn++;

            int cx = Math.round((b[0] + b[2]) / 2f);
            int cy = Math.round((b[1] + b[3]) / 2f);
            int hw = Math.max(2, Math.round((b[2] - b[0]) / 2f));
            int hh = Math.max(2, Math.round((b[3] - b[1]) / 2f));
            int x1 = cx - hw, y1 = cy - hh, x2 = cx + hw, y2 = cy + hh;

            if (fill.on()) ctx.fill(x1, y1, x2, y2, Theme.withAlpha(color, 0.18f));
            Overlay.outline(ctx, x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xB0000000);
            Overlay.outline(ctx, x1, y1, x2, y2, color);
            if (tracers.on()) Overlay.line(ctx, sw / 2f, sh, cx, y2, Theme.withAlpha(color, 0.8f), 1);
        }
    }
}
