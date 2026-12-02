package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;

/**
 * Isometric projection from the world to pixels at base scale.
 * A floor square is 64 x 32 pixels and a unit of height 64. X grows down to the right, Y down to the left.
 * The direction (2, 2, 1) in the world points straight at the viewer.
 */
public final class Projection {
    public static final double HALF_W = 32;
    public static final double HALF_H = 16;
    public static final double Z_PX = 64;
    /** The picture's size at base scale at zoom 1. */
    public static final int VIEW_W = 640;
    public static final int VIEW_H = 360;

    private Projection() { }

    public static double sx(double x, double y) { return (x - y) * HALF_W; }

    public static double sy(double x, double y, double z) { return (x + y) * HALF_H - z * Z_PX; }

    /** The world X for a pixel, given that the point lies at height z. */
    public static double worldX(double px, double py, double z) {
        return ((py + z * Z_PX) / HALF_H + px / HALF_W) / 2;
    }

    public static double worldY(double px, double py, double z) {
        return ((py + z * Z_PX) / HALF_H - px / HALF_W) / 2;
    }

    /** The box's bounding rectangle in the picture: {minPx, minPy, maxPx, maxPy}. */
    public static double[] screenRect(Bounds3D b) {
        return new double[] {
            sx(b.minX(), b.maxY()), sy(b.minX(), b.minY(), b.maxZ()),
            sx(b.maxX(), b.minY()), sy(b.maxX(), b.maxY(), b.minZ())
        };
    }
}
