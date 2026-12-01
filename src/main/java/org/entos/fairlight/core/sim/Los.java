package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.World;

/** Fri sikt mellan två punkter: en rät linje som inte korsar något fast. */
public final class Los {
    private Los() { }

    /** Sant om sträckan från a till b korsar lådan. */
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

    /** Sant om inget fast i världen ligger mellan punkterna. Galler räknas som genomsiktliga. */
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

    /** Sant om en flyttbar eller fast sak som är minst minHeight hög ligger mellan punkterna. */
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
