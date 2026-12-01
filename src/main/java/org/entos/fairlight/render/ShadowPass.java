package org.entos.fairlight.render;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.scene.Environment;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.scene.Shadow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.entos.fairlight.render.TexelRaster.*;

/**
 * Writes shadows into the aux buffer: soft ovals under bodies, the shadows of walls and things from the
 * sun or moon, and the safe zone behind stones when the dragon breathes fire. Shadows only fall on the
 * floor and on the surface a body stands on, and overlapping shadows never darken twice.
 */
final class ShadowPass {
    /** Sun shadows of still things, kept per space and sun direction: world texel coordinates of covered floor. */
    private static final ConcurrentHashMap<String, long[]> SUN = new ConcurrentHashMap<>();

    private ShadowPass() { }

    static void apply(int[] aux, int w, int h, int ox, int oy, Scene scene) {
        for (Shadow s : scene.shadows) contact(aux, w, h, ox, oy, s);
        Environment env = scene.env;
        if (env != null && !env.ambientOnly && scene.outdoors && env.shadow > 0.04 && scene.bounds != null) {
            sun(aux, w, h, ox, oy, scene, (int) Math.round(env.shadow * 15));
        }
        if (scene.fireOrigin != null) fire(aux, w, h, ox, oy, scene);
    }

    private static void contact(int[] aux, int w, int h, int ox, int oy, Shadow s) {
        double sx0 = Projection.sx(s.x() - s.rx(), s.y() + s.ry()), sx1 = Projection.sx(s.x() + s.rx(), s.y() - s.ry());
        double sy0 = Projection.sy(s.x() - s.rx(), s.y() - s.ry(), s.z()), sy1 = Projection.sy(s.x() + s.rx(), s.y() + s.ry(), s.z());
        int tx0 = Math.max(0, (int) Math.floor(sx0 / 2) - ox), tx1 = Math.min(w - 1, (int) Math.ceil(sx1 / 2) - ox);
        int ty0 = Math.max(0, (int) Math.floor(sy0 / 2) - oy), ty1 = Math.min(h - 1, (int) Math.ceil(sy1 / 2) - oy);
        for (int ty = ty0; ty <= ty1; ty++) {
            double ay = 2.0 * (oy + ty) + 1;
            for (int tx = tx0; tx <= tx1; tx++) {
                int i = ty * w + tx, a = aux[i];
                if (a == 0 || slot(a) != 0 || face(a) != TOP) continue;
                double z = unpackZ(a);
                if (Math.abs(z - s.z()) > 1.6 / 32) continue;
                double ax = 2.0 * (ox + tx) + 1;
                double dx = (Projection.worldX(ax, ay, z) - s.x()) / s.rx(), dy = (Projection.worldY(ax, ay, z) - s.y()) / s.ry();
                double e = dx * dx + dy * dy;
                if (e >= 1) continue;
                int v = (int) Math.round(s.strength() * Math.pow(1 - e, 0.5) * 15);
                darken(aux, i, v);
            }
        }
    }

    private static void darken(int[] aux, int i, int v) {
        int a = aux[i], old = a >> SHADOW_SHIFT & 15;
        if (v > old) aux[i] = (a & ~SHADOW_MASK) | Math.min(15, v) << SHADOW_SHIFT;
    }

    /** Sun or moon shadows on the floor, from walls and things. Computed once per space and sun direction. */
    private static void sun(int[] aux, int w, int h, int ox, int oy, Scene scene, int strength) {
        Environment env = scene.env;
        double[] d = env.lightDir;
        double dz = Math.max(0.35, d[2]);
        double floor = scene.bounds[4];
        String key = scene.spaceId + "|" + Math.round(d[0] * 40) + "," + Math.round(d[1] * 40) + "," + Math.round(dz * 40) + "|"
            + scene.casters.size();
        long[] covered = SUN.computeIfAbsent(key, k -> sunMask(scene, d[0], d[1], dz, floor));
        for (long packed : covered) {
            int wx = (int) (packed >> 32), wy = (int) packed;
            int tx = wx - ox, ty = wy - oy;
            if (tx < 0 || ty < 0 || tx >= w || ty >= h) continue;
            int i = ty * w + tx, a = aux[i];
            if (a == 0 || slot(a) != 0 || face(a) != TOP || Math.abs(unpackZ(a) - floor) > 2.0 / 32) continue;
            darken(aux, i, strength);
        }
        if (SUN.size() > 400) SUN.clear();
    }

    private static long[] sunMask(Scene scene, double dx, double dy, double dz, double floor) {
        double[] b = scene.bounds;
        List<Long> out = new ArrayList<>();
        java.util.HashSet<Long> seen = new java.util.HashSet<>();
        for (Bounds3D c : scene.casters) {
            double[][] pts = new double[8][];
            int n = 0;
            for (double x : new double[] { c.minX(), c.maxX() }) {
                for (double y : new double[] { c.minY(), c.maxY() }) {
                    for (double z : new double[] { Math.max(c.minZ(), floor), c.maxZ() }) {
                        double t = (z - floor) / dz;
                        pts[n++] = new double[] { x - dx * t, y - dy * t };
                    }
                }
            }
            double[][] hull = hull(pts);
            double minx = 1e9, miny = 1e9, maxx = -1e9, maxy = -1e9;
            for (double[] p : hull) {
                minx = Math.min(minx, p[0]); maxx = Math.max(maxx, p[0]);
                miny = Math.min(miny, p[1]); maxy = Math.max(maxy, p[1]);
            }
            minx = Math.max(minx, b[0]); miny = Math.max(miny, b[1]); maxx = Math.min(maxx, b[2]); maxy = Math.min(maxy, b[3]);
            if (minx >= maxx || miny >= maxy) continue;
            int tx0 = (int) Math.floor(Projection.sx(minx, maxy) / 2), tx1 = (int) Math.ceil(Projection.sx(maxx, miny) / 2);
            int ty0 = (int) Math.floor(Projection.sy(minx, miny, floor) / 2), ty1 = (int) Math.ceil(Projection.sy(maxx, maxy, floor) / 2);
            for (int ty = ty0; ty <= ty1; ty++) {
                double ay = 2.0 * ty + 1;
                for (int tx = tx0; tx <= tx1; tx++) {
                    double ax = 2.0 * tx + 1;
                    double wx = Projection.worldX(ax, ay, floor), wy = Projection.worldY(ax, ay, floor);
                    if (wx < b[0] || wy < b[1] || wx > b[2] || wy > b[3]) continue;
                    if (c.minX() <= wx && wx <= c.maxX() && c.minY() <= wy && wy <= c.maxY()) continue;
                    if (!inside(hull, wx, wy)) continue;
                    long k = (long) tx << 32 | (ty & 0xffffffffL);
                    if (seen.add(k)) out.add(k);
                }
            }
        }
        long[] arr = new long[out.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = out.get(i);
        return arr;
    }

    /** The safe zone behind stones when the dragon breathes fire: a wedge behind each stone, seen from the head. */
    private static void fire(int[] aux, int w, int h, int ox, int oy, Scene scene) {
        double[] o = scene.fireOrigin;
        double len = Catalog.Dragon.FIRE_LENGTH + 1;
        for (Bounds3D c : scene.fireCasters) {
            double[][] corners = { { c.minX(), c.minY() }, { c.maxX(), c.minY() }, { c.minX(), c.maxY() }, { c.maxX(), c.maxY() } };
            double[][] pts = new double[8][];
            for (int k = 0; k < 4; k++) {
                double vx = corners[k][0] - o[0], vy = corners[k][1] - o[1], d = Math.max(1e-6, Math.hypot(vx, vy));
                pts[k] = corners[k];
                pts[4 + k] = new double[] { o[0] + vx / d * len, o[1] + vy / d * len };
            }
            double[][] hull = hull(pts);
            double minx = 1e9, miny = 1e9, maxx = -1e9, maxy = -1e9;
            for (double[] p : hull) {
                minx = Math.min(minx, p[0]); maxx = Math.max(maxx, p[0]);
                miny = Math.min(miny, p[1]); maxy = Math.max(maxy, p[1]);
            }
            double floor = o[2];
            int tx0 = Math.max(0, (int) Math.floor(Projection.sx(minx, maxy) / 2) - ox);
            int tx1 = Math.min(w - 1, (int) Math.ceil(Projection.sx(maxx, miny) / 2) - ox);
            int ty0 = Math.max(0, (int) Math.floor(Projection.sy(minx, miny, floor + 1) / 2) - oy);
            int ty1 = Math.min(h - 1, (int) Math.ceil(Projection.sy(maxx, maxy, floor) / 2) - oy);
            for (int ty = ty0; ty <= ty1; ty++) {
                double ay = 2.0 * (oy + ty) + 1;
                for (int tx = tx0; tx <= tx1; tx++) {
                    int i = ty * w + tx, a = aux[i];
                    if (a == 0 || slot(a) != 0) continue;
                    double z = unpackZ(a);
                    double ax = 2.0 * (ox + tx) + 1;
                    double wx = Projection.worldX(ax, ay, z), wy = Projection.worldY(ax, ay, z);
                    if (z > floor + c.sizeZ() + 0.05) continue;
                    if (c.minX() - 0.01 <= wx && wx <= c.maxX() + 0.01 && c.minY() - 0.01 <= wy && wy <= c.maxY() + 0.01) continue;
                    if (!inside(hull, wx, wy)) continue;
                    aux[i] = a | FIRE_SHADOW;
                }
            }
        }
    }

    /** Convex hull of points, counter-clockwise (monotone chain). */
    static double[][] hull(double[][] pts) {
        double[][] p = pts.clone();
        Arrays.sort(p, (a, b) -> a[0] != b[0] ? Double.compare(a[0], b[0]) : Double.compare(a[1], b[1]));
        int n = p.length, k = 0;
        double[][] out = new double[2 * n][];
        for (int i = 0; i < n; i++) {
            while (k >= 2 && cross(out[k - 2], out[k - 1], p[i]) <= 0) k--;
            out[k++] = p[i];
        }
        for (int i = n - 2, t = k + 1; i >= 0; i--) {
            while (k >= t && cross(out[k - 2], out[k - 1], p[i]) <= 0) k--;
            out[k++] = p[i];
        }
        return Arrays.copyOf(out, Math.max(1, k - 1));
    }

    private static double cross(double[] o, double[] a, double[] b) {
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
    }

    static boolean inside(double[][] hull, double x, double y) {
        int n = hull.length;
        if (n < 3) return false;
        for (int i = 0; i < n; i++) {
            double[] a = hull[i], b = hull[(i + 1) % n];
            if ((b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0]) < 0) return false;
        }
        return true;
    }
}
