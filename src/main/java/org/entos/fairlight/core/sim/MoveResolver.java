package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.geom.Axis;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.World;

/**
 * Moves boxes one axis at a time. A box is stretched along the move, the nearest obstacle
 * is found and the box stops edge to edge with it.
 */
public final class MoveResolver {
    private static final double EPS = Bounds3D.EPS;

    /** What a sweep ran into. box is null if the way was clear. */
    public static final class Hit {
        public double allowed;
        public Bounds3D box;
        public Body body;
        public Piece piece;
    }

    private final World world;

    public MoveResolver(World world) { this.world = world; }

    /** True if other is in the way of mover. */
    public static boolean blocks(Body mover, Body other) {
        if (other == mover || !other.solidNow()) return false;
        if (other.layer == Layer.ITEM) return false;
        if (mover.layer == Layer.ITEM) return other.layer == Layer.SOLID;
        return true;
    }

    /** How far the box can move along an axis, without moving it. */
    public Hit sweep(Body b, Axis axis, double d) { return sweep(b, b.bounds(), axis, d, null); }

    /** Like sweep, but also ignores the box ignore. */
    public Hit sweep(Body b, Bounds3D bb, Axis axis, double d, Body ignore) {
        Hit hit = new Hit();
        hit.allowed = d;
        if (d == 0) return hit;
        Axis o1 = axis == Axis.X ? Axis.Y : Axis.X;
        Axis o2 = axis == Axis.Z ? Axis.Y : Axis.Z;
        for (Piece p : world.statics()) {
            if (test(bb, p.box(), axis, o1, o2, d, hit)) { hit.piece = p; hit.body = null; }
        }
        for (Body other : world.bodies.values()) {
            if (other == ignore || !blocks(b, other)) continue;
            if (test(bb, other.bounds(), axis, o1, o2, d, hit)) { hit.body = other; hit.piece = null; }
        }
        return hit;
    }

    private static boolean test(Bounds3D bb, Bounds3D o, Axis axis, Axis o1, Axis o2, double d, Hit hit) {
        if (!bb.overlapsOn(o1, o, EPS) || !bb.overlapsOn(o2, o, EPS)) return false;
        if (d > 0) {
            double gap = o.min(axis) - bb.max(axis);
            if (gap >= -EPS && gap < hit.allowed) {
                hit.allowed = Math.max(0, gap);
                hit.box = o;
                return true;
            }
        } else {
            double gap = o.max(axis) - bb.min(axis);
            if (gap <= EPS && gap > hit.allowed) {
                hit.allowed = Math.min(0, gap);
                hit.box = o;
                return true;
            }
        }
        return false;
    }

    /** True if the box b would fit in box without overlapping anything. */
    public boolean free(Body b, Bounds3D box) { return free(b, box, null); }

    public boolean free(Body b, Bounds3D box, Body ignore) {
        for (Piece p : world.statics()) if (box.intersects(p.box(), EPS)) return false;
        for (Body other : world.bodies.values()) {
            if (other == ignore || !blocks(b, other)) continue;
            if (box.intersects(other.bounds(), EPS)) return false;
        }
        return true;
    }

    public static void shift(Body b, Axis axis, double d) {
        switch (axis) {
            case X -> b.x += d;
            case Y -> b.y += d;
            case Z -> b.z += d;
        }
    }

    /** Moves the box as far as it can go along an axis. Returns what it ran into. */
    public Hit move(Body b, Axis axis, double d) {
        Hit h = sweep(b, axis, d);
        shift(b, axis, h.allowed);
        return h;
    }

    /**
     * Moves a figure in the floor plane. It steps up onto a low obstacle.
     * Returns the hit if the figure was stopped, otherwise a hit with box == null.
     */
    public Hit moveActor(Body b, Axis axis, double d, double stepHeight) {
        Hit h = sweep(b, axis, d);
        if (h.box != null && b.grounded) {
            double rise = h.box.maxZ() - b.z;
            if (rise > EPS && rise <= stepHeight + EPS) {
                Bounds3D lifted = b.bounds().translate(0, 0, rise);
                if (free(b, lifted) && free(b, lifted.translate(axis, d))) {
                    b.z += rise;
                    shift(b, axis, d);
                    h.box = null;
                    h.allowed = d;
                    return h;
                }
            }
        }
        shift(b, axis, h.allowed);
        return h;
    }
}
