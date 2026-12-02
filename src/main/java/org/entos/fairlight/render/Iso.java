package org.entos.fairlight.render;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.scene.Projection;

import java.awt.Polygon;

/** Helpers for drawing boxes: world points to pixels at base scale. */
public final class Iso {
    private Iso() { }

    public static int px(double x, double y) { return (int) Math.round(Projection.sx(x, y)); }

    public static int py(double x, double y, double z) { return (int) Math.round(Projection.sy(x, y, z)); }

    public static Polygon poly(double[][] pts) {
        Polygon p = new Polygon();
        for (double[] q : pts) p.addPoint(px(q[0], q[1]), py(q[0], q[1], q[2]));
        return p;
    }

    public static Polygon top(Bounds3D b) { return horizontal(b, b.maxZ()); }

    public static Polygon horizontal(Bounds3D b, double z) {
        return poly(new double[][] { { b.minX(), b.minY(), z }, { b.maxX(), b.minY(), z },
            { b.maxX(), b.maxY(), z }, { b.minX(), b.maxY(), z } });
    }

    /** The side that faces down and to the right in the image (highest X). */
    public static Polygon right(Bounds3D b) {
        return poly(new double[][] { { b.maxX(), b.minY(), b.maxZ() }, { b.maxX(), b.maxY(), b.maxZ() },
            { b.maxX(), b.maxY(), b.minZ() }, { b.maxX(), b.minY(), b.minZ() } });
    }

    /** The side that faces down and to the left in the image (highest Y). */
    public static Polygon left(Bounds3D b) {
        return poly(new double[][] { { b.minX(), b.maxY(), b.maxZ() }, { b.maxX(), b.maxY(), b.maxZ() },
            { b.maxX(), b.maxY(), b.minZ() }, { b.minX(), b.maxY(), b.minZ() } });
    }

    /** The whole outline of the box in the image: a hexagon. */
    public static Polygon silhouette(Bounds3D b) {
        return poly(new double[][] {
            { b.minX(), b.minY(), b.maxZ() }, { b.maxX(), b.minY(), b.maxZ() }, { b.maxX(), b.minY(), b.minZ() },
            { b.maxX(), b.maxY(), b.minZ() }, { b.minX(), b.maxY(), b.minZ() }, { b.minX(), b.maxY(), b.maxZ() } });
    }
}
