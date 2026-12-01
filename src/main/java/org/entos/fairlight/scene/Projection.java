package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;

/**
 * Isometrisk projektion från världen till bildpunkter i grundskala.
 * En golvruta är 64 x 32 bildpunkter och en höjdenhet 64. X växer nedåt höger, Y nedåt vänster.
 * Riktningen (2, 2, 1) i världen pekar rakt mot betraktaren.
 */
public final class Projection {
    public static final double HALF_W = 32;
    public static final double HALF_H = 16;
    public static final double Z_PX = 64;
    /** Bildens storlek i grundskala vid zoom 1. */
    public static final int VIEW_W = 640;
    public static final int VIEW_H = 360;

    private Projection() { }

    public static double sx(double x, double y) { return (x - y) * HALF_W; }

    public static double sy(double x, double y, double z) { return (x + y) * HALF_H - z * Z_PX; }

    /** Världens X för en bildpunkt, givet att punkten ligger på höjden z. */
    public static double worldX(double px, double py, double z) {
        return ((py + z * Z_PX) / HALF_H + px / HALF_W) / 2;
    }

    public static double worldY(double px, double py, double z) {
        return ((py + z * Z_PX) / HALF_H - px / HALF_W) / 2;
    }

    /** Lådans omskrivna rektangel på bilden: {minPx, minPy, maxPx, maxPy}. */
    public static double[] screenRect(Bounds3D b) {
        return new double[] {
            sx(b.minX(), b.maxY()), sy(b.minX(), b.minY(), b.maxZ()),
            sx(b.maxX(), b.minY()), sy(b.maxX(), b.maxY(), b.minZ())
        };
    }
}
