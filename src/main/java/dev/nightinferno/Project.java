package dev.nightinferno;

/** World to screen maths for a first-person camera. No Minecraft types, so it is testable alone. */
public final class Project {
    /** dx/dy/dz are relative to the eye; angles and vertical fov in degrees. Returns null if behind. */
    public static float[] toScreen(double dx, double dy, double dz, float yaw, float pitch, double fov, int w, int h) {
        double ya = Math.toRadians(yaw), pa = Math.toRadians(pitch);
        double fx = -Math.sin(ya) * Math.cos(pa), fy = -Math.sin(pa), fz = Math.cos(ya) * Math.cos(pa);
        double rx = -Math.cos(ya), rz = -Math.sin(ya);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.1) return null;
        double k = (h / 2.0) / Math.tan(Math.toRadians(fov) / 2) / depth;
        return new float[] {
                (float) (w / 2.0 + (dx * rx + dz * rz) * k),
                (float) (h / 2.0 - (dx * ux + dy * uy + dz * uz) * k)
        };
    }
}
