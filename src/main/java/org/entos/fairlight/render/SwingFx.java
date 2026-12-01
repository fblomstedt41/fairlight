package org.entos.fairlight.render;

import org.entos.fairlight.art.SwordPath;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

/**
 * The trail of a sword stroke: a pale, see-through band that follows the outer part of the blade along its arc
 * and fades towards where the blade was a moment ago, as the eye sees a fast blade. Drawn after the light, so it
 * reads the same by day and by night. The arc is the same SwordPath the figure's arm follows.
 */
public final class SwingFx {
    private SwingFx() { }

    /** How many frames of the stroke the trail reaches back. */
    static final double TAIL = 2.2;
    private static final int SEGMENTS = 16, COLOUR = 0xe4ecf6;

    public static void apply(int[] color, int[] aux, int w, int h, int ox, int oy, Scene scene) {
        for (DrawItem it : scene.items) {
            if (it.kind() != DrawItem.Kind.EFFECT || !it.sprite().startsWith("swing")) continue;
            String[] p = it.state().split("\\|");
            double f = Double.parseDouble(p[0]), height = Double.parseDouble(p[1]);
            double from = Math.max(2.6, f - TAIL);
            if (f <= from + 0.05) continue;
            Bounds3D b = it.box();
            double l = Math.hypot(it.facing().dx, it.facing().dy), fx = it.facing().dx / l, fy = it.facing().dy / l;
            double[] inner0 = null, outer0 = null;
            for (int i = 0; i <= SEGMENTS; i++) {
                double s = from + (f - from) * i / SEGMENTS;
                double[] hand = SwordPath.hand(s, height), tip = SwordPath.tip(s, height);
                double[] inner = screen(lerp(hand, tip, 0.3), b, fx, fy, ox, oy), outer = screen(lerp(hand, tip, 1.04), b, fx, fy, ox, oy);
                if (i > 0) {
                    // newest part strongest, the tail fading out
                    double a = 0.7 * Math.pow((i - 0.5) / SEGMENTS, 1.4);
                    fill(color, w, h, inner0, outer0, outer, inner, a);
                }
                inner0 = inner;
                outer0 = outer;
            }
        }
    }

    private static double[] lerp(double[] a, double[] b, double t) {
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t };
    }

    /** A point in the figure's frame to texel coordinates in the frame being drawn. */
    private static double[] screen(double[] uvw, Bounds3D b, double fx, double fy, int ox, int oy) {
        double x = b.centreX() + uvw[0] * fx - uvw[1] * fy, y = b.centreY() + uvw[0] * fy + uvw[1] * fx, z = b.minZ() + uvw[2];
        return new double[] { Projection.sx(x, y) / FrameComposer.TEXEL - ox, Projection.sy(x, y, z) / FrameComposer.TEXEL - oy };
    }

    /** Blends a four-cornered piece of the band into the picture, at the pixel centres inside it. */
    private static void fill(int[] color, int w, int h, double[] a, double[] b, double[] c, double[] d, double alpha) {
        int x0 = (int) Math.floor(Math.min(Math.min(a[0], b[0]), Math.min(c[0], d[0]))), x1 = (int) Math.ceil(Math.max(Math.max(a[0], b[0]), Math.max(c[0], d[0])));
        int y0 = (int) Math.floor(Math.min(Math.min(a[1], b[1]), Math.min(c[1], d[1]))), y1 = (int) Math.ceil(Math.max(Math.max(a[1], b[1]), Math.max(c[1], d[1])));
        int k = (int) Math.round(alpha * 256);
        if (k <= 0) return;
        for (int y = Math.max(0, y0); y <= Math.min(h - 1, y1); y++) {
            for (int x = Math.max(0, x0); x <= Math.min(w - 1, x1); x++) {
                double px = x + 0.5, py = y + 0.5;
                if (!inside(px, py, a, b, c) && !inside(px, py, a, c, d)) continue;
                int i = y * w + x;
                color[i] = Upscaler.mix(color[i], COLOUR, k);
            }
        }
    }

    private static boolean inside(double px, double py, double[] a, double[] b, double[] c) {
        double d1 = (px - b[0]) * (a[1] - b[1]) - (a[0] - b[0]) * (py - b[1]);
        double d2 = (px - c[0]) * (b[1] - c[1]) - (b[0] - c[0]) * (py - c[1]);
        double d3 = (px - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (py - a[1]);
        boolean neg = d1 < 0 || d2 < 0 || d3 < 0, pos = d1 > 0 || d2 > 0 || d3 > 0;
        return !(neg && pos);
    }
}
