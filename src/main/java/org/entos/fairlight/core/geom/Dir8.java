package org.entos.fairlight.core.geom;

/**
 * Eight directions in the floor plane. North is lowest Y, which is up and to the right on screen.
 * East is highest X, down and to the right.
 */
public enum Dir8 {
    N(0, -1), NE(1, -1), E(1, 0), SE(1, 1), S(0, 1), SW(-1, 1), W(-1, 0), NW(-1, -1);

    public final int dx;
    public final int dy;

    Dir8(int dx, int dy) { this.dx = dx; this.dy = dy; }

    public double ux() { return dx / Math.sqrt(dx * dx + dy * dy); }
    public double uy() { return dy / Math.sqrt(dx * dx + dy * dy); }

    public static Dir8 of(int dx, int dy, Dir8 fallback) {
        for (Dir8 d : values()) if (d.dx == Integer.signum(dx) && d.dy == Integer.signum(dy)) return d;
        return fallback;
    }

    /** The nearest of the eight directions for any vector. */
    public static Dir8 nearest(double vx, double vy, Dir8 fallback) {
        if (Math.abs(vx) < 1e-9 && Math.abs(vy) < 1e-9) return fallback;
        double a = StrictMath.atan2(vy, vx);
        int k = (int) Math.round(a / (Math.PI / 4));
        return switch (((k % 8) + 8) % 8) {
            case 0 -> E; case 1 -> SE; case 2 -> S; case 3 -> SW;
            case 4 -> W; case 5 -> NW; case 6 -> N; default -> NE;
        };
    }

    /** The nearest of the four cardinal directions. */
    public Dir8 cardinal() {
        return switch (this) {
            case N, NE -> N; case E, SE -> E; case S, SW -> S; default -> W;
        };
    }
}
