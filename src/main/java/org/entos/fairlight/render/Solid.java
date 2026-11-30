package org.entos.fairlight.render;

/**
 * A round or turned shape for {@link TexelRaster#solid}. Every pixel looks along the line (x0 + 2t, y0 + 2t, t): the
 * view line through the pixel, where a larger t is nearer the viewer. A shape gives the height t of its surface point
 * nearest the viewer on that line, and the surface direction there, or NaN if the line misses it.
 */
public sealed interface Solid permits Solid.Ellipsoid, Solid.RoundCone, Solid.Cylinder, Solid.OBox, Solid.Sheet {
    /** World bounds {x0, y0, z0, x1, y1, z1}. */
    double[] box();

    /** Height of the visible surface point on the view line through (x0, y0, 0), or NaN; the unit normal goes in n. */
    double hit(double x0, double y0, double[] n);

    /** How far up the view line a ray starts when a shape is solved as a ray cast towards the scene. */
    double FAR = 40;
    double RD = -2 / 3.0, RDZ = -1 / 3.0;

    private static double norm(double[] n, double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        if (l < 1e-12) { n[0] = 0; n[1] = 0; n[2] = 1; return 0; }
        n[0] = x / l; n[1] = y / l; n[2] = z / l;
        return l;
    }

    /** An ellipsoid with centre c, three unit axes and their radii. */
    record Ellipsoid(double cx, double cy, double cz, double[] a1, double[] a2, double[] a3, double r1, double r2, double r3)
        implements Solid {
        /** Turned about the vertical by an angle given as its cosine and sine. */
        public static Ellipsoid of(double cx, double cy, double cz, double ru, double rv, double rw, double cos, double sin) {
            return new Ellipsoid(cx, cy, cz, new double[] { cos, sin, 0 }, new double[] { -sin, cos, 0 }, new double[] { 0, 0, 1 }, ru, rv, rw);
        }

        public static Ellipsoid ball(double cx, double cy, double cz, double r) { return of(cx, cy, cz, r, r, r, 1, 0); }

        public double[] box() {
            double ex = ext(0), ey = ext(1), ez = ext(2);
            return new double[] { cx - ex, cy - ey, cz - ez, cx + ex, cy + ey, cz + ez };
        }

        private double ext(int k) { return Math.sqrt(sq(r1 * a1[k]) + sq(r2 * a2[k]) + sq(r3 * a3[k])); }

        public double hit(double x0, double y0, double[] n) {
            double px = x0 - cx, py = y0 - cy, pz = -cz;
            double q1 = (px * a1[0] + py * a1[1] + pz * a1[2]) / r1, q2 = (px * a2[0] + py * a2[1] + pz * a2[2]) / r2,
                q3 = (px * a3[0] + py * a3[1] + pz * a3[2]) / r3;
            double d1 = (2 * a1[0] + 2 * a1[1] + a1[2]) / r1, d2 = (2 * a2[0] + 2 * a2[1] + a2[2]) / r2, d3 = (2 * a3[0] + 2 * a3[1] + a3[2]) / r3;
            double a = d1 * d1 + d2 * d2 + d3 * d3, b = 2 * (q1 * d1 + q2 * d2 + q3 * d3), c = q1 * q1 + q2 * q2 + q3 * q3 - 1;
            double disc = b * b - 4 * a * c;
            if (disc < 0) return Double.NaN;
            double t = (-b + Math.sqrt(disc)) / (2 * a);
            double h1 = (q1 + t * d1) / r1, h2 = (q2 + t * d2) / r2, h3 = (q3 + t * d3) / r3;
            norm(n, h1 * a1[0] + h2 * a2[0] + h3 * a3[0], h1 * a1[1] + h2 * a2[1] + h3 * a3[1], h1 * a1[2] + h2 * a2[2] + h3 * a3[2]);
            return t;
        }
    }

    /**
     * False only if the pixel at art coordinates (px, py) certainly misses the shape; lets long thin shapes skip
     * most of their bounding rectangle.
     */
    default boolean near(double px, double py) { return near(px, py, 0); }

    /** As near, for any point within margin art pixels of (px, py): lets a whole block of pixels be skipped. */
    default boolean near(double px, double py, double margin) { return true; }

    /** Two spheres and everything between them: a capsule when the radii are equal, a tapered limb otherwise. */
    record RoundCone(double ax, double ay, double az, double ra, double bx, double by, double bz, double rb) implements Solid {
        @Override
        public boolean near(double px, double py, double margin) {
            // a sphere of radius r covers at most 46 r across and 72 r up and down on the screen
            double sax = (ax - ay) * 32, say = (ax + ay) * 16 - az * 64, sbx = (bx - by) * 32, sby = (bx + by) * 16 - bz * 64;
            double r = Math.max(ra, rb);
            double dx = (sbx - sax), dy = (sby - say) / 1.6, l2 = dx * dx + dy * dy;
            double qx = px - sax, qy = (py - say) / 1.6;
            double t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, (qx * dx + qy * dy) / l2));
            double ex = qx - dx * t, ey = qy - dy * t;
            double lim = r * 46 + 3 + margin;
            return ex * ex + ey * ey <= lim * lim;
        }

        public double[] box() {
            return new double[] { Math.min(ax - ra, bx - rb), Math.min(ay - ra, by - rb), Math.min(az - ra, bz - rb),
                Math.max(ax + ra, bx + rb), Math.max(ay + ra, by + rb), Math.max(az + ra, bz + rb) };
        }

        public double hit(double x0, double y0, double[] n) {
            double rox = x0 + 2 * FAR, roy = y0 + 2 * FAR, roz = FAR;
            double bax = bx - ax, bay = by - ay, baz = bz - az;
            double oax = rox - ax, oay = roy - ay, oaz = roz - az, obx = rox - bx, oby = roy - by, obz = roz - bz;
            double rr = ra - rb;
            double m0 = bax * bax + bay * bay + baz * baz;
            double m3 = RD * oax + RD * oay + RDZ * oaz, m5 = oax * oax + oay * oay + oaz * oaz;
            double m6 = RD * obx + RD * oby + RDZ * obz, m7 = obx * obx + oby * oby + obz * obz;
            double d2 = m0 - rr * rr;
            if (d2 > 1e-12) {
                double m1 = bax * oax + bay * oay + baz * oaz, m2 = bax * RD + bay * RD + baz * RDZ;
                double k2 = d2 - m2 * m2, k1 = d2 * m3 - m1 * m2 + m2 * rr * ra, k0 = d2 * m5 - m1 * m1 + m1 * rr * ra * 2 - m0 * ra * ra;
                double h = k1 * k1 - k0 * k2;
                if (h >= 0 && Math.abs(k2) > 1e-12) {
                    double t = (-Math.sqrt(h) - k1) / k2;
                    double y = m1 - ra * rr + t * m2;
                    if (y > 0 && y < d2) {
                        norm(n, d2 * (oax + t * RD) - bax * y, d2 * (oay + t * RD) - bay * y, d2 * (oaz + t * RDZ) - baz * y);
                        return FAR + t * RDZ;
                    }
                }
            }
            double h1 = m3 * m3 - m5 + ra * ra, h2 = m6 * m6 - m7 + rb * rb;
            double best = Double.POSITIVE_INFINITY;
            if (h1 >= 0) {
                best = -m3 - Math.sqrt(h1);
                norm(n, oax + best * RD, oay + best * RD, oaz + best * RDZ);
            }
            if (h2 >= 0) {
                double t = -m6 - Math.sqrt(h2);
                if (t < best) {
                    best = t;
                    norm(n, obx + t * RD, oby + t * RD, obz + t * RDZ);
                }
            }
            return best == Double.POSITIVE_INFINITY ? Double.NaN : FAR + best * RDZ;
        }
    }

    /** A cylinder with flat ends, from a to b. */
    record Cylinder(double ax, double ay, double az, double bx, double by, double bz, double r) implements Solid {
        public double[] box() {
            return new double[] { Math.min(ax, bx) - r, Math.min(ay, by) - r, Math.min(az, bz) - r,
                Math.max(ax, bx) + r, Math.max(ay, by) + r, Math.max(az, bz) + r };
        }

        public double hit(double x0, double y0, double[] n) {
            double rox = x0 + 2 * FAR, roy = y0 + 2 * FAR, roz = FAR;
            double bax = bx - ax, bay = by - ay, baz = bz - az, ocx = rox - ax, ocy = roy - ay, ocz = roz - az;
            double baba = bax * bax + bay * bay + baz * baz, bard = bax * RD + bay * RD + baz * RDZ, baoc = bax * ocx + bay * ocy + baz * ocz;
            double k2 = baba - bard * bard, k1 = baba * (ocx * RD + ocy * RD + ocz * RDZ) - baoc * bard,
                k0 = baba * (ocx * ocx + ocy * ocy + ocz * ocz) - baoc * baoc - r * r * baba;
            if (Math.abs(k2) < 1e-12) {
                // looking straight down the axis: only an end can be seen
                if (k0 > 0) return Double.NaN;
                double t = ((bard > 0 ? 0 : baba) - baoc) / bard;
                double s = Math.sqrt(baba) * (bard > 0 ? -1 : 1);
                n[0] = bax / s; n[1] = bay / s; n[2] = baz / s;
                return FAR + t * RDZ;
            }
            double h = k1 * k1 - k2 * k0;
            if (h < 0) return Double.NaN;
            h = Math.sqrt(h);
            double t = (-k1 - h) / k2;
            double y = baoc + t * bard;
            if (y > 0 && y < baba) {
                norm(n, ocx + t * RD - bax * y / baba, ocy + t * RD - bay * y / baba, ocz + t * RDZ - baz * y / baba);
                return FAR + t * RDZ;
            }
            if (Math.abs(bard) < 1e-12) return Double.NaN;
            t = ((y < 0 ? 0 : baba) - baoc) / bard;
            if (Math.abs(k1 + k2 * t) < h) {
                double s = Math.sqrt(baba) * (y < 0 ? -1 : 1);
                n[0] = bax / s; n[1] = bay / s; n[2] = baz / s;
                return FAR + t * RDZ;
            }
            return Double.NaN;
        }
    }

    /** A box turned in any way: centre, three unit axes and half sizes along them. */
    record OBox(double cx, double cy, double cz, double[] a1, double[] a2, double[] a3, double h1, double h2, double h3) implements Solid {
        public static OBox of(double cx, double cy, double cz, double hu, double hv, double hw, double cos, double sin) {
            return new OBox(cx, cy, cz, new double[] { cos, sin, 0 }, new double[] { -sin, cos, 0 }, new double[] { 0, 0, 1 }, hu, hv, hw);
        }

        public double[] box() {
            double ex = Math.abs(h1 * a1[0]) + Math.abs(h2 * a2[0]) + Math.abs(h3 * a3[0]);
            double ey = Math.abs(h1 * a1[1]) + Math.abs(h2 * a2[1]) + Math.abs(h3 * a3[1]);
            double ez = Math.abs(h1 * a1[2]) + Math.abs(h2 * a2[2]) + Math.abs(h3 * a3[2]);
            return new double[] { cx - ex, cy - ey, cz - ez, cx + ex, cy + ey, cz + ez };
        }

        public double hit(double x0, double y0, double[] n) {
            double px = x0 - cx, py = y0 - cy, pz = -cz;
            double lo = Double.NEGATIVE_INFINITY, hi = Double.POSITIVE_INFINITY;
            int axis = -1;
            double sign = 1;
            double[][] axes = { a1, a2, a3 };
            double[] half = { h1, h2, h3 };
            for (int k = 0; k < 3; k++) {
                double[] a = axes[k];
                double o = px * a[0] + py * a[1] + pz * a[2], d = 2 * a[0] + 2 * a[1] + a[2];
                if (Math.abs(d) < 1e-12) {
                    if (Math.abs(o) > half[k]) return Double.NaN;
                    continue;
                }
                double t1 = (-half[k] - o) / d, t2 = (half[k] - o) / d;
                double near = Math.min(t1, t2), far = Math.max(t1, t2);
                if (near > lo) lo = near;
                if (far < hi) { hi = far; axis = k; sign = d > 0 ? 1 : -1; }
            }
            if (lo > hi || axis < 0) return Double.NaN;
            double[] a = axes[axis];
            n[0] = a[0] * sign; n[1] = a[1] * sign; n[2] = a[2] * sign;
            return hi;
        }
    }

    /**
     * A thin flat sheet bounded by a polygon of world points, such as a wing's skin. The normal always faces the
     * viewer; n[3] is set to 1 when the viewer sees the sheet's back.
     */
    final class Sheet implements Solid {
        private final double[][] pts;
        private final double nx, ny, nz, nd, ux, uy, uz;
        private final int i0, i1;

        public Sheet(double[][] pts) {
            this.pts = pts;
            int m = pts.length;
            double ax = 0, ay = 0, az = 0;
            for (int i = 0, j = m - 1; i < m; j = i++) {
                double[] a = pts[j], b = pts[i];
                ax += (a[1] - b[1]) * (a[2] + b[2]);
                ay += (a[2] - b[2]) * (a[0] + b[0]);
                az += (a[0] - b[0]) * (a[1] + b[1]);
            }
            nx = ax; ny = ay; nz = az;
            nd = 2 * nx + 2 * ny + nz;
            double l = Math.sqrt(nx * nx + ny * ny + nz * nz), s = nd > 0 ? 1 : -1;
            ux = l < 1e-12 ? 0 : nx * s / l;
            uy = l < 1e-12 ? 0 : ny * s / l;
            uz = l < 1e-12 ? 1 : nz * s / l;
            // the inside test drops the axis the normal leans on most
            double fx = Math.abs(nx), fy = Math.abs(ny), fz = Math.abs(nz);
            int drop = fz >= fx && fz >= fy ? 2 : fx >= fy ? 0 : 1;
            i0 = drop == 0 ? 1 : 0;
            i1 = drop == 2 ? 1 : 2;
        }

        public double[] pts(int i) { return pts[i]; }

        @Override
        public boolean near(double px, double py, double margin) {
            int m = pts.length;
            boolean in = false;
            double best = Double.MAX_VALUE;
            for (int i = 0, j = m - 1; i < m; j = i++) {
                double xi = (pts[i][0] - pts[i][1]) * 32, yi = (pts[i][0] + pts[i][1]) * 16 - pts[i][2] * 64;
                double xj = (pts[j][0] - pts[j][1]) * 32, yj = (pts[j][0] + pts[j][1]) * 16 - pts[j][2] * 64;
                if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) in = !in;
                double dx = xj - xi, dy = yj - yi, l2 = dx * dx + dy * dy;
                double t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - xi) * dx + (py - yi) * dy) / l2));
                double ex = px - xi - dx * t, ey = py - yi - dy * t;
                best = Math.min(best, ex * ex + ey * ey);
            }
            double lim = margin + 3;
            return in || best <= lim * lim;
        }

        public double[] box() {
            double[] b = { 1e9, 1e9, 1e9, -1e9, -1e9, -1e9 };
            for (double[] p : pts) {
                for (int k = 0; k < 3; k++) {
                    b[k] = Math.min(b[k], p[k]);
                    b[k + 3] = Math.max(b[k + 3], p[k]);
                }
            }
            return b;
        }

        public double hit(double x0, double y0, double[] n) {
            if (Math.abs(nd) < 1e-12) return Double.NaN;
            double t = (nx * (pts[0][0] - x0) + ny * (pts[0][1] - y0) + nz * pts[0][2]) / nd;
            double h0 = i0 == 0 ? x0 + 2 * t : y0 + 2 * t, h1 = i1 == 1 ? y0 + 2 * t : t;
            int m = pts.length;
            boolean in = false;
            for (int i = 0, j = m - 1; i < m; j = i++) {
                double yi = pts[i][i1], yj = pts[j][i1];
                if ((yi > h1) != (yj > h1) && h0 < (pts[j][i0] - pts[i][i0]) * (h1 - yi) / (yj - yi) + pts[i][i0]) in = !in;
            }
            if (!in) return Double.NaN;
            n[0] = ux; n[1] = uy; n[2] = uz;
            if (n.length > 3) n[3] = nd > 0 ? 0 : 1;
            return t;
        }
    }

    private static double sq(double v) { return v * v; }
}
