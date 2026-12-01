package org.entos.fairlight.render;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.scene.Projection;

import java.awt.Polygon;

/** Hjälp för att rita lådor: världspunkter till bildpunkter i grundskala. */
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

    /** Sidan som vetter nedåt höger på bilden (högst X). */
    public static Polygon right(Bounds3D b) {
        return poly(new double[][] { { b.maxX(), b.minY(), b.maxZ() }, { b.maxX(), b.maxY(), b.maxZ() },
            { b.maxX(), b.maxY(), b.minZ() }, { b.maxX(), b.minY(), b.minZ() } });
    }

    /** Sidan som vetter nedåt vänster på bilden (högst Y). */
    public static Polygon left(Bounds3D b) {
        return poly(new double[][] { { b.minX(), b.maxY(), b.maxZ() }, { b.maxX(), b.maxY(), b.maxZ() },
            { b.maxX(), b.maxY(), b.minZ() }, { b.minX(), b.maxY(), b.minZ() } });
    }

    /** Hela lådans kontur på bilden: en sexhörning. */
    public static Polygon silhouette(Bounds3D b) {
        return poly(new double[][] {
            { b.minX(), b.minY(), b.maxZ() }, { b.maxX(), b.minY(), b.maxZ() }, { b.maxX(), b.minY(), b.minZ() },
            { b.maxX(), b.maxY(), b.minZ() }, { b.minX(), b.maxY(), b.minZ() }, { b.minX(), b.maxY(), b.maxZ() } });
    }
}
