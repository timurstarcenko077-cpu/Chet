package dev.wrench.render;

/** World point to screen pixel, from camera position, yaw, pitch and vertical field of view. No Minecraft types. */
public final class ScreenProjection {
    private ScreenProjection() {}

    /** Returns {x, y, depth} in pixels, or null when the point is behind the camera. */
    public static float[] project(double camX, double camY, double camZ, float yawDeg, float pitchDeg,
                                  double fovDeg, int w, int h, double x, double y, double z) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double cp = Math.cos(pitch), sp = Math.sin(pitch), cy = Math.cos(yaw), sy = Math.sin(yaw);
        double fx = -sy * cp, fy = -sp, fz = cy * cp;      // forward
        double rx = -cy, ry = 0.0, rz = -sy;                // right
        double ux = ry * fz - rz * fy;                      // up = right x forward
        double uy = rz * fx - rx * fz;
        double uz = rx * fy - ry * fx;

        double dx = x - camX, dy = y - camY, dz = z - camZ;
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.05) return null;

        double right = dx * rx + dy * ry + dz * rz;
        double up = dx * ux + dy * uy + dz * uz;
        double f = 1.0 / Math.tan(Math.toRadians(fovDeg) / 2.0);
        double aspect = (double) w / h;
        double ndcX = right / depth * f / aspect;
        double ndcY = up / depth * f;
        return new float[]{(float) ((ndcX * 0.5 + 0.5) * w), (float) ((0.5 - ndcY * 0.5) * h), (float) depth};
    }
}
