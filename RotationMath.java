package dev.wrench.rotation;

import java.util.random.RandomGenerator;

/** Pure rotation math with no Minecraft types, so it can be checked without the game. */
public final class RotationMath {
    private RotationMath() {}

    public enum Mode { INSTANT, SMOOTH, HUMANIZED }

    public record Rot(float yaw, float pitch) {}

    /** Smallest step the humanized mode takes per tick while far from the goal, in degrees. */
    private static final float MIN_STEP = 0.8f;

    public static float wrapDegrees(float d) {
        d %= 360f;
        if (d >= 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    public static float yawTo(double dx, double dz) {
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
    }

    public static float pitchTo(double dx, double dy, double dz) {
        return (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    public static float clampPitch(float p) { return Math.max(-90f, Math.min(90f, p)); }

    /** Degrees one mouse count turns the camera at the given sensitivity option (0..1). */
    public static double gcdStep(double sensitivity) {
        double f = sensitivity * 0.6 + 0.2;
        return f * f * f * 8.0 * 0.15;
    }

    /** Moves "to" onto the grid of whole mouse counts around "from". */
    public static Rot snapToGrid(Rot from, Rot to, double grid) {
        if (!(grid > 0) || !Double.isFinite(grid)) return to;
        float dy = wrapDegrees(to.yaw() - from.yaw());
        float dp = to.pitch() - from.pitch();
        float yaw = from.yaw() + (float) (Math.round(dy / grid) * grid);
        float pitch = from.pitch() + (float) (Math.round(dp / grid) * grid);
        return new Rot(yaw, clampPitch(pitch));
    }

    public static float error(Rot a, Rot b) {
        return (float) Math.hypot(wrapDegrees(a.yaw() - b.yaw()), a.pitch() - b.pitch());
    }

    /**
     * One tick of turning from cur toward goal.
     * speed is the cap in degrees per tick, ease the fraction of the remaining distance per tick
     * (humanized only), jitter the random wobble in degrees (humanized only).
     */
    public static Rot step(Rot cur, Rot goal, Mode mode, float speed, float ease, float jitter, RandomGenerator rng) {
        if (!finite(cur) || !finite(goal)) return cur;
        float dYaw = wrapDegrees(goal.yaw() - cur.yaw());
        float dPitch = goal.pitch() - cur.pitch();
        float dist = (float) Math.hypot(dYaw, dPitch);
        if (dist < 1e-4f) return new Rot(cur.yaw() + dYaw, clampPitch(goal.pitch()));

        float move = switch (mode) {
            case INSTANT -> dist;
            case SMOOTH -> Math.min(dist, speed);
            case HUMANIZED -> Math.min(dist, Math.min(speed, Math.max(dist * ease, Math.min(dist, MIN_STEP))));
        };
        float k = move / dist;
        float yaw = cur.yaw() + dYaw * k;
        float pitch = cur.pitch() + dPitch * k;

        if (mode == Mode.HUMANIZED && jitter > 0f && dist > 0.5f) {
            float scale = Math.min(1f, dist / 8f);
            yaw += (rng.nextFloat() * 2f - 1f) * jitter * scale;
            pitch += (rng.nextFloat() * 2f - 1f) * jitter * scale;
        }
        return new Rot(yaw, clampPitch(pitch));
    }

    private static boolean finite(Rot r) { return Float.isFinite(r.yaw()) && Float.isFinite(r.pitch()); }
}
