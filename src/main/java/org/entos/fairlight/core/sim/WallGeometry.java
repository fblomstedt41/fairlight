package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Opening;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.Wall;
import org.entos.fairlight.core.model.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

/**
 * Works out the world's fixed pieces. A wall becomes its box minus the openings,
 * a floor becomes its slab minus the holes. The same pieces are used by collision, drawing and line of sight.
 */
public final class WallGeometry {
    private WallGeometry() { }

    public static List<Piece> solidPieces(Wall w) {
        List<Piece> out = new ArrayList<>();
        List<Opening> ops = new ArrayList<>(w.openings);
        ops.sort(Comparator.comparingDouble(o -> o.from));
        double cursor = w.from;
        for (Opening o : ops) {
            if (o.from > cursor + Bounds3D.EPS) {
                out.add(new Piece(w.box(cursor, o.from, w.baseZ, w.topZ()), Piece.Part.WALL, w, null, null));
            }
            if (o.z0 > w.baseZ + Bounds3D.EPS) {
                out.add(new Piece(w.box(o.from, o.to, w.baseZ, o.z0), Piece.Part.SILL, w, null, o));
            }
            if (o.z1 < w.topZ() - Bounds3D.EPS) {
                out.add(new Piece(w.box(o.from, o.to, o.z1, w.topZ()), Piece.Part.LINTEL, w, null, o));
            }
            if (o.barred) {
                out.add(new Piece(w.box(o.from, o.to, o.z0, Math.min(o.z1, w.topZ())), Piece.Part.BARS, w, null, o));
            }
            cursor = Math.max(cursor, o.to);
        }
        if (w.to > cursor + Bounds3D.EPS) {
            out.add(new Piece(w.box(cursor, w.to, w.baseZ, w.topZ()), Piece.Part.WALL, w, null, null));
        }
        return out;
    }

    /** The floor slab split into rectangles along the edges of the holes, without those that lie in a hole. */
    public static List<Piece> floorPieces(Space s) {
        TreeSet<Double> xs = new TreeSet<>(List.of(s.minX, s.maxX));
        TreeSet<Double> ys = new TreeSet<>(List.of(s.minY, s.maxY));
        for (double[] h : s.floorHoles) {
            xs.add(clamp(h[0], s.minX, s.maxX));
            xs.add(clamp(h[2], s.minX, s.maxX));
            ys.add(clamp(h[1], s.minY, s.maxY));
            ys.add(clamp(h[3], s.minY, s.maxY));
        }
        List<Double> xl = new ArrayList<>(xs), yl = new ArrayList<>(ys);
        List<Piece> out = new ArrayList<>();
        for (int i = 0; i + 1 < xl.size(); i++) {
            for (int j = 0; j + 1 < yl.size(); j++) {
                double x0 = xl.get(i), x1 = xl.get(i + 1), y0 = yl.get(j), y1 = yl.get(j + 1);
                double mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
                boolean hole = false;
                for (double[] h : s.floorHoles) {
                    if (mx > h[0] && mx < h[2] && my > h[1] && my < h[3]) { hole = true; break; }
                }
                if (!hole) {
                    out.add(new Piece(new Bounds3D(x0, y0, s.floorZ - Space.SLAB, x1, y1, s.floorZ),
                        Piece.Part.FLOOR, null, s, null));
                }
            }
        }
        return out;
    }

    public static List<Piece> buildStatics(World world) {
        List<Piece> out = new ArrayList<>();
        for (Space s : world.spaces.values()) out.addAll(floorPieces(s));
        for (Wall w : world.walls) out.addAll(solidPieces(w));
        return out;
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
