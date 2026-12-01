package org.entos.fairlight.art;

/**
 * The path of a sword stroke in the figure's own frame (u forward, v to its left, w up as a share of its height),
 * over nine frames: the sword is drawn up behind the shoulder (0-2), swept down and across through the target (3-6),
 * and brought back to guard (7-8). The blow lands at frame 4. Between frames the path is a smooth curve, so the
 * figure and the trail of the blade follow the same arc.
 */
public final class SwordPath {
    private SwordPath() { }

    public static final int FRAMES = 9;

    // the right hand: raised behind, swept across the body, back to guard
    private static final double[][] HAND = {
        { -0.02, -0.20, 0.80 }, { -0.06, -0.22, 0.92 }, { -0.04, -0.20, 0.98 }, { 0.14, -0.16, 0.86 }, { 0.26, -0.02, 0.68 },
        { 0.24, 0.12, 0.54 }, { 0.16, 0.16, 0.48 }, { 0.12, 0.02, 0.48 }, { 0.08, -0.12, 0.50 } };
    // the tip of the blade
    private static final double[][] TIP = {
        { -0.20, -0.26, 1.05 }, { -0.34, -0.24, 1.18 }, { -0.30, -0.18, 1.28 }, { 0.30, -0.36, 1.10 }, { 0.80, -0.10, 0.72 },
        { 0.66, 0.40, 0.42 }, { 0.40, 0.52, 0.28 }, { 0.42, 0.18, 0.30 }, { 0.45, -0.10, 0.34 } };
    // the left hand balances: forward while the sword is raised, back as it falls
    private static final double[][] OFF = {
        { 0.12, 0.20, 0.62 }, { 0.16, 0.22, 0.68 }, { 0.18, 0.24, 0.70 }, { 0.10, 0.24, 0.62 }, { -0.04, 0.26, 0.56 },
        { -0.10, 0.26, 0.54 }, { -0.08, 0.24, 0.52 }, { 0.00, 0.20, 0.50 }, { 0.02, 0.18, 0.48 } };
    /** How far the shoulders turn about the spine, in radians: back for the wind-up, through for the blow. */
    private static final double[] TWIST = { -0.15, -0.35, -0.45, -0.10, 0.30, 0.45, 0.50, 0.30, 0.10 };
    /** How far the left foot steps forward. */
    private static final double[] STEP = { 0, -0.02, -0.03, 0.06, 0.12, 0.13, 0.12, 0.08, 0.03 };
    /** How far the body leans into the blow. */
    private static final double[] LEAN = { 0, -0.02, -0.03, 0.02, 0.06, 0.07, 0.06, 0.03, 0.01 };

    public static double[] hand(double f, double height) { return scaled(curve(HAND, f), height); }

    public static double[] tip(double f, double height) { return scaled(curve(TIP, f), height); }

    public static double[] offHand(double f, double height) { return scaled(curve(OFF, f), height); }

    public static double twist(double f) { return line(TWIST, f); }

    public static double step(double f) { return line(STEP, f); }

    public static double lean(double f) { return line(LEAN, f); }

    private static double[] scaled(double[] p, double height) { return new double[] { p[0], p[1], p[2] * height }; }

    /** A Catmull-Rom curve through the frames, so the arc has no corners. */
    private static double[] curve(double[][] k, double f) {
        f = Math.max(0, Math.min(FRAMES - 1, f));
        int i = Math.min(FRAMES - 2, (int) Math.floor(f));
        double t = f - i;
        double[] p0 = k[Math.max(0, i - 1)], p1 = k[i], p2 = k[i + 1], p3 = k[Math.min(FRAMES - 1, i + 2)];
        double[] out = new double[3];
        for (int c = 0; c < 3; c++) {
            out[c] = 0.5 * (2 * p1[c] + (-p0[c] + p2[c]) * t + (2 * p0[c] - 5 * p1[c] + 4 * p2[c] - p3[c]) * t * t
                + (-p0[c] + 3 * p1[c] - 3 * p2[c] + p3[c]) * t * t * t);
        }
        return out;
    }

    private static double line(double[] k, double f) {
        f = Math.max(0, Math.min(FRAMES - 1, f));
        int i = Math.min(FRAMES - 2, (int) Math.floor(f));
        double t = f - i;
        return k[i] + (k[i + 1] - k[i]) * t;
    }
}
