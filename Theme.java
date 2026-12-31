package dev.wrench.gui;

import dev.wrench.core.setting.ModeSetting;

public final class Theme {
    /** Set by InterfaceModule. */
    public static ModeSetting accentMode;

    public static final int PANEL_BG = 0xE6101018;
    public static final int ROW_BG = 0x30000000;
    public static final int HOVER = 0x28FFFFFF;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_SOFT = 0xFFD8D8E4;
    public static final int TEXT_DIM = 0xFF9090A0;

    private static final int[] PINK = {0xFFFF8AD1, 0xFFC77DFF};
    private static final int[] VIOLET = {0xFFB388FF, 0xFF7C4DFF};
    private static final int[] CYAN = {0xFF5CE1E6, 0xFF5B8DEF};
    private static final int[] MINT = {0xFF7DFFB3, 0xFF2EC4B6};

    private Theme() {}

    /** Animated accent color. offset shifts the phase so neighbouring items differ. */
    public static int accent(float offset) {
        String mode = accentMode == null ? "Pink" : accentMode.get();
        float t = phase(offset);
        if (mode.equals("Rainbow")) return hsv(t, 0.55f, 1f);
        int[] pair = switch (mode) {
            case "Violet" -> VIOLET;
            case "Cyan" -> CYAN;
            case "Mint" -> MINT;
            default -> PINK;
        };
        float mix = t < 0.5f ? t * 2f : (1f - t) * 2f;
        return lerp(pair[0], pair[1], mix);
    }

    public static int rainbow(float offset) { return hsv(phase(offset), 0.7f, 1f); }

    private static float phase(float offset) {
        float t = ((System.currentTimeMillis() % 4000L) / 4000f + offset) % 1f;
        return t < 0f ? t + 1f : t;
    }

    public static int withAlpha(int argb, float alpha) {
        float a = Math.max(0f, Math.min(1f, alpha));
        int na = Math.round(((argb >>> 24) & 0xFF) * a);
        return (na << 24) | (argb & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = (a >>> 24) & 0xFF, rr = (a >>> 16) & 0xFF, gr = (a >>> 8) & 0xFF, br = a & 0xFF;
        int ab = (b >>> 24) & 0xFF, rb = (b >>> 16) & 0xFF, gb = (b >>> 8) & 0xFF, bb = b & 0xFF;
        return (Math.round(ar + (ab - ar) * t) << 24)
                | (Math.round(rr + (rb - rr) * t) << 16)
                | (Math.round(gr + (gb - gr) * t) << 8)
                | Math.round(br + (bb - br) * t);
    }

    static int hsv(float h, float s, float v) {
        float hh = (h % 1f) * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1f - s);
        float q = v * (1f - f * s);
        float t = v * (1f - (1f - f) * s);
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }
}
