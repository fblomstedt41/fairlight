package org.entos.fairlight.scene;

/**
 * A light source as plain data. A point light has (x2, y2, z2) equal to (x, y, z); a capsule light,
 * used for dragon fire, lights everything near the segment between the two points.
 *
 * @param slot   which part of the picture it lights: 0 the current space, 1.. a glimpse
 * @param seed   flicker seed; 0 means steady
 * @param fire   dragon fire, which stones shadow
 */
public record Light(double x, double y, double z, double x2, double y2, double z2, float r, float g, float b,
                    float intensity, float radius, int slot, int seed, boolean fire) {
    public static Light point(double x, double y, double z, int rgb, float intensity, float radius, int slot, int seed) {
        return new Light(x, y, z, x, y, z, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, intensity,
            radius, slot, seed, false);
    }
}
