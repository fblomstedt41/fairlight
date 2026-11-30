package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.World;

import java.util.ArrayList;
import java.util.List;

/**
 * What stops the dragon's fire, seen from above: walls, closed doors and things at least COVER_HEIGHT high, the
 * same as the rules' line of sight (core.sim.Los) at the fire's height. The picture of the fire, its light and
 * the scorched ground all ask this, so the flames break exactly where the fire stops hurting.
 */
public final class FireGeometry {
    /** The fire's origin: the head's middle. */
    public final double ox, oy;
    // blockers as {minX, minY, maxX, maxY}
    private final List<double[]> boxes = new ArrayList<>();

    private FireGeometry(double ox, double oy) {
        this.ox = ox;
        this.oy = oy;
    }

    /** The fire's blockers for a dragon and its head, at the height the rules test the fire (the dragon's z + 0.5). */
    public static FireGeometry of(World world, Body dragon, Body head) {
        FireGeometry g = new FireGeometry(head.x, head.y);
        double z = dragon.z + 0.5;
        for (Piece p : world.statics()) {
            if (p.part() == Piece.Part.BARS || p.part() == Piece.Part.FLOOR) continue;
            Bounds3D b = p.box();
            if (b.minZ() <= z && b.maxZ() >= z) g.boxes.add(new double[] { b.minX(), b.minY(), b.maxX(), b.maxY() });
        }
        for (Body b : world.bodies.values()) {
            if (b == dragon || b == head || !b.solidNow()) continue;
            boolean door = b.door != null && !b.door.grille;
            boolean cover = b.layer == Layer.SOLID && b.door == null && b.sz >= org.entos.fairlight.core.def.Catalog.Dragon.COVER_HEIGHT - 1e-9;
            if (!door && !cover) continue;
            Bounds3D bb = b.bounds();
            if (bb.minZ() > z || bb.maxZ() < z) continue;
            g.boxes.add(new double[] { bb.minX(), bb.minY(), bb.maxX(), bb.maxY() });
        }
        return g;
    }

    /** Distance from the origin along the unit direction (dx, dy) to the first blocker, or infinity. */
    public double firstHit(double dx, double dy) {
        double best = Double.POSITIVE_INFINITY;
        for (double[] b : boxes) {
            double t0 = 0, t1 = best;
            if (Math.abs(dx) < 1e-12) {
                if (ox < b[0] || ox > b[2]) continue;
            } else {
                double a = (b[0] - ox) / dx, c = (b[2] - ox) / dx;
                t0 = Math.max(t0, Math.min(a, c));
                t1 = Math.min(t1, Math.max(a, c));
            }
            if (Math.abs(dy) < 1e-12) {
                if (oy < b[1] || oy > b[3]) continue;
            } else {
                double a = (b[1] - oy) / dy, c = (b[3] - oy) / dy;
                t0 = Math.max(t0, Math.min(a, c));
                t1 = Math.min(t1, Math.max(a, c));
            }
            if (t0 <= t1 && t0 < best) best = t0;
        }
        return best;
    }

    /** True if something stands between the origin and the point (x, y). */
    public boolean blocked(double x, double y) {
        double dx = x - ox, dy = y - oy, d = Math.sqrt(dx * dx + dy * dy);
        if (d < 1e-9) return false;
        return firstHit(dx / d, dy / d) < d - 1e-9;
    }
}
