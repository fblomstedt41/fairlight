package org.entos.fairlight.render;

import org.entos.fairlight.scene.Environment;
import org.entos.fairlight.scene.EnvironmentBuilder;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** The round shapes: each finds the same surface as a slow, plain search along the line of sight. */
class SolidsTest {
    /** The nearest point of a shape on a view line, found by stepping down the line and testing inside. */
    private static double search(Solid s, Predicate<double[]> inside, double x0, double y0) {
        double[] b = s.box();
        for (double t = b[5] + 0.001; t >= b[2] - 0.001; t -= 0.004) {
            if (!inside.test(new double[] { x0 + 2 * t, y0 + 2 * t, t })) continue;
            // narrow down between the last point outside and this one
            double lo = t, hi = t + 0.004;
            for (int k = 0; k < 24; k++) {
                double m = (lo + hi) / 2;
                if (inside.test(new double[] { x0 + 2 * m, y0 + 2 * m, m })) lo = m; else hi = m;
            }
            return lo;
        }
        return Double.NaN;
    }

    /** Compares a shape with the search over a grid of view lines through its box. */
    private static void matches(Solid s, Predicate<double[]> inside) {
        double[] b = s.box();
        int both = 0, differ = 0;
        double[] n = new double[4];
        // view lines through the box: x0 - y0 spans the screen across, x0 + y0 along with the height
        for (double d = (b[0] - b[4]) - 0.1; d <= (b[3] - b[1]) + 0.1; d += 0.061) {
            for (double sum = (b[0] + b[1] - 4 * b[5]) - 0.1; sum <= (b[3] + b[4] - 4 * b[2]) + 0.1; sum += 0.067) {
                double x0 = (sum + d) / 2, y0 = (sum - d) / 2;
                double a = s.hit(x0, y0, n), e = search(s, inside, x0, y0);
                if (!Double.isNaN(a) || !Double.isNaN(e)) {
                    assertTrue(s.near((x0 - y0) * 32, (x0 + y0) * 16), "the quick screen test must not drop a pixel the shape covers");
                }
                if (Double.isNaN(a) && Double.isNaN(e)) continue;
                if (Double.isNaN(a) != Double.isNaN(e)) {
                    // only lines that graze the edge may disagree
                    differ++;
                    continue;
                }
                both++;
                assertEquals(e, a, 0.004, "height on the line through " + x0 + ", " + y0 + " of " + s);
                assertEquals(1, Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]), 1e-6);
                assertTrue(2 * n[0] + 2 * n[1] + n[2] > -1e-6, "the normal must face the viewer: " + Arrays.toString(n));
            }
        }
        assertTrue(both > 60, "the shape should be seen: " + both);
        assertTrue(differ <= both * 0.03 + 3, "too many lines disagree on whether they hit: " + differ + " of " + both);
    }

    @Test
    void anEllipsoidTurnedAnyWay() {
        double c = Math.cos(0.7), s = Math.sin(0.7);
        Solid.Ellipsoid e = Solid.Ellipsoid.of(3, 4, 1, 0.9, 0.4, 0.5, c, s);
        matches(e, p -> {
            double dx = p[0] - 3, dy = p[1] - 4, dz = p[2] - 1;
            double u = (dx * c + dy * s) / 0.9, v = (-dx * s + dy * c) / 0.4, w = dz / 0.5;
            return u * u + v * v + w * w <= 1;
        });
    }

    /**
     * Inside a round cone: within the radius of some sphere between the ends. The distance to a sphere's centre
     * minus its radius is convex along the cone, so a ternary search finds the closest sphere.
     */
    private static boolean inCone(double[] p, double[] a, double ra, double[] b, double rb) {
        double lo = 0, hi = 1;
        for (int k = 0; k < 60; k++) {
            double m1 = lo + (hi - lo) / 3, m2 = hi - (hi - lo) / 3;
            if (gap(p, a, ra, b, rb, m1) < gap(p, a, ra, b, rb, m2)) hi = m2; else lo = m1;
        }
        return gap(p, a, ra, b, rb, (lo + hi) / 2) <= 0;
    }

    private static double gap(double[] p, double[] a, double ra, double[] b, double rb, double t) {
        double dx = p[0] - (a[0] + (b[0] - a[0]) * t), dy = p[1] - (a[1] + (b[1] - a[1]) * t), dz = p[2] - (a[2] + (b[2] - a[2]) * t);
        return Math.sqrt(dx * dx + dy * dy + dz * dz) - (ra + (rb - ra) * t);
    }

    @Test
    void roundConesInManyDirections() {
        double[][] ends = { { 1, 1, 0.5, 2.2, 1.4, 1.1 }, { 2, 2, 1, 2, 2, 2.2 }, { 1, 2, 1, 2.5, 0.5, 0.6 }, { 2, 1, 0.4, 1.6, 1.6, 0.4 },
            { 1, 1, 1, 1.6, 1.6, 1.3 } };
        double[][] radii = { { 0.35, 0.15 }, { 0.2, 0.2 }, { 0.12, 0.3 }, { 0.25, 0.1 }, { 0.3, 0.2 } };
        for (int i = 0; i < ends.length; i++) {
            double[] a = { ends[i][0], ends[i][1], ends[i][2] }, b = { ends[i][3], ends[i][4], ends[i][5] };
            double ra = radii[i][0], rb = radii[i][1];
            matches(new Solid.RoundCone(a[0], a[1], a[2], ra, b[0], b[1], b[2], rb), p -> inCone(p, a, ra, b, rb));
        }
    }

    @Test
    void cylindersStandingAndLying() {
        double[][] ends = { { 2, 2, 0, 2, 2, 1.2 }, { 1, 2, 0.5, 2.4, 2, 0.5 }, { 1, 1, 0.3, 2, 2.2, 0.9 } };
        for (double[] e : ends) {
            double[] a = { e[0], e[1], e[2] }, b = { e[3], e[4], e[5] };
            double r = 0.4;
            matches(new Solid.Cylinder(a[0], a[1], a[2], b[0], b[1], b[2], r), p -> {
                double bx = b[0] - a[0], by = b[1] - a[1], bz = b[2] - a[2], l2 = bx * bx + by * by + bz * bz;
                double px = p[0] - a[0], py = p[1] - a[1], pz = p[2] - a[2];
                double t = (px * bx + py * by + pz * bz) / l2;
                if (t < 0 || t > 1) return false;
                double qx = px - bx * t, qy = py - by * t, qz = pz - bz * t;
                return qx * qx + qy * qy + qz * qz <= r * r;
            });
        }
    }

    @Test
    void aTurnedBox() {
        double c = Math.cos(0.45), s = Math.sin(0.45);
        Solid.OBox o = Solid.OBox.of(3, 3, 0.6, 0.7, 0.3, 0.6, c, s);
        matches(o, p -> {
            double dx = p[0] - 3, dy = p[1] - 3, dz = p[2] - 0.6;
            return Math.abs(dx * c + dy * s) <= 0.7 && Math.abs(-dx * s + dy * c) <= 0.3 && Math.abs(dz) <= 0.6;
        });
    }

    @Test
    void aSheetAndItsBack() {
        Solid.Sheet sh = new Solid.Sheet(new double[][] { { 1, 1, 1 }, { 2.5, 1.2, 1.4 }, { 2, 2.4, 0.8 } });
        double[] n = new double[4];
        double cx = 5.5 / 3, cy = 4.6 / 3, cz = 3.2 / 3, x0 = cx - 2 * cz, y0 = cy - 2 * cz;
        double z = sh.hit(x0, y0, n);
        // a point inside: the hit lies on the plane through the three corners
        assertFalse(Double.isNaN(z));
        double[] p = { x0 + 2 * z, y0 + 2 * z, z };
        assertEquals(cz, z, 1e-9);
        double[] a = { 1.5, 0.2, 0.4 }, b = { 1, 1.4, -0.2 };
        double[] nn = { a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0] };
        assertEquals(0, nn[0] * (p[0] - 1) + nn[1] * (p[1] - 1) + nn[2] * (p[2] - 1), 1e-9);
        Solid.Sheet back = new Solid.Sheet(new double[][] { { 1, 1, 1 }, { 2, 2.4, 0.8 }, { 2.5, 1.2, 1.4 } });
        double[] m = new double[4];
        back.hit(x0, y0, m);
        assertEquals(n[3] == 0 ? 1 : 0, m[3], "the same sheet wound the other way shows its other side");
        assertArrayEquals(Arrays.copyOf(n, 3), Arrays.copyOf(m, 3), 1e-12);
    }

    @Test
    void everyTableDirectionMapsToItself() {
        for (int k = 1; k < 64; k++) {
            double d = 2 * TexelRaster.NX[k] + 2 * TexelRaster.NY[k] + TexelRaster.NZ[k];
            assertTrue(d >= -1e-6, "direction " + k + " faces away");
            for (int q = 0; q < 4; q++) {
                assertEquals(k == 0 ? 1 : k, TexelRaster.normalIndex(TexelRaster.NX[k], TexelRaster.NY[k], TexelRaster.NZ[k], q & 1, q >> 1),
                    "index " + k + " with dither " + q);
            }
        }
    }

    @Test
    void ambientForAnyDirectionAgreesWithTheFaces() {
        for (double hour : new double[] { 1, 9, 13, 19 }) {
            org.entos.fairlight.core.model.World w = new org.entos.fairlight.core.model.World();
            w.day = org.entos.fairlight.core.model.DaySettings.fixed(hour);
            Environment env = EnvironmentBuilder.build(w);
            double[][] faces = { { 0, 0, 1 }, { 1, 0, 0 }, { 0, 1, 0 } };
            for (boolean out : new boolean[] { true, false }) {
                for (int f = 0; f < 3; f++) {
                    float[] a = env.ambient("ROOM", out, f), b = env.ambientN("ROOM", out, faces[f][0], faces[f][1], faces[f][2]);
                    for (int c = 0; c < 3; c++) assertEquals(a[c], b[c], 1e-6);
                }
            }
        }
    }

    @Test
    void partsOfAFigureMeetTheSameInAnyOrder() {
        Solid a = Solid.Ellipsoid.ball(4, 4, 1, 0.5), b = Solid.Ellipsoid.ball(4.4, 4.3, 1.2, 0.45);
        int[][] first = draw(a, b), second = draw(b, a);
        assertArrayEquals(first[0], second[0]);
        assertArrayEquals(first[1], second[1]);
    }

    private static int[][] draw(Solid... parts) {
        int w = 120, h = 120;
        int[] color = new int[w * h], aux = new int[w * h];
        TexelRaster r = new TexelRaster(color, aux, w, w, h, -30, 0);
        r.beginFigure(0, 0, w, h);
        Surface grey = (face, u, v, z, tx, ty) -> 0x808080 + (int) (z * 40);
        for (Solid s : parts) r.solid(s, grey);
        r.endFigure();
        assertTrue(Arrays.stream(aux).filter(x -> x != 0).count() > 500, "the figure should be in the buffer");
        return new int[][] { color, aux };
    }
}
