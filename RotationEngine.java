package dev.wrench.rotation;

/**
 * Holds the "silent" rotation: the yaw/pitch that is sent to the server while the camera
 * keeps its real orientation. ClientPlayerEntityMixin swaps it in around movement packets.
 */
public final class RotationEngine {
    private static boolean silent;
    private static float silentYaw;
    private static float silentPitch;

    private RotationEngine() {}

    public static boolean isSilentActive() { return silent; }
    public static float silentYaw() { return silentYaw; }
    public static float silentPitch() { return silentPitch; }

    public static RotationMath.Rot silentOrNull() {
        return silent ? new RotationMath.Rot(silentYaw, silentPitch) : null;
    }

    public static void setSilent(float yaw, float pitch) {
        silent = true;
        silentYaw = yaw;
        silentPitch = pitch;
    }

    public static void clearSilent() { silent = false; }
}
