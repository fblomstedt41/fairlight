package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.World;

/** Clear sight between two points: a straight line that crosses nothing solid. */
public final class Los {
    private Los() { }

    /** True if the line from a to b crosses the box. */
    public static boolean crosses(Bounds3D box, double ax, double ay, double az, double bx, double by, double bz) {
        double t0 = 0, t1 = 1;
        double[] p = { ax, ay, az }, d = { bx - ax, by - ay, bz - az };
        double[] lo = { box.minX(), box.minY(), box.minZ() }, hi = { box.maxX(), box.maxY(), box.maxZ() };
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-12) {
                if (p[i] <= lo[i] || p[i] >= hi[i]) return false;
            } else {
                double u = (lo[i] - p[i]) / d[i], v = (hi[i] - p[i]) / d[i];
                t0 = Math.max(t0, Math.min(u, v));
                t1 = Math.min(t1, Math.max(u, v));
                if (t0 >= t1) return false;
            }
        }
        return true;
    }

    /** True if nothing solid in the world lies between the points. Bars count as see-through. */
    public static boolean clear(World w, double ax, double ay, double az, double bx, double by, double bz) {
        for (Piece p : w.statics()) {
            if (p.part() == Piece.Part.BARS) continue;
            if (crosses(p.box(), ax, ay, az, bx, by, bz)) return false;
        }
        for (Body b : w.bodies.values()) {
            if (b.door != null && b.solidNow() && !b.door.grille && crosses(b.bounds(), ax, ay, az, bx, by, bz)) return false;
        }
        return true;
    }

    /** True if a movable or fixed thing at least minHeight high lies between the points. */
    public static boolean covered(World w, double ax, double ay, double az, double bx, double by, double bz,
                                  double minHeight, Body ignoreA, Body ignoreB) {
        for (Body b : w.bodies.values()) {
            if (b == ignoreA || b == ignoreB || !b.solidNow() || b.layer != Layer.SOLID || b.door != null) continue;
            if (b.sz < minHeight - 1e-9) continue;
            if (crosses(b.bounds(), ax, ay, az, bx, by, bz)) return true;
        }
        return false;
    }
}
