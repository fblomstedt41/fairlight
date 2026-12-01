package org.entos.fairlight.scene;

/** Deterministic hash and value noise. Used wherever pictures must be the same every time. */
public final class Noise {
    private Noise() { }

    public static int hash(long a, long b, long c) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 29;
        return (int) h;
    }

    /** A number in [0, 1) from three integers. */
    public static double unit(long a, long b, long c) { return (hash(a, b, c) >>> 8) / (double) (1 << 24); }

    private static double fade(double t) { return t * t * (3 - 2 * t); }

    /** Smooth noise in one dimension, [0, 1). */
    public static double smooth1(double x, long seed) {
        long i = (long) Math.floor(x);
        double f = fade(x - i);
        double a = unit(i, seed, 1), b = unit(i + 1, seed, 1);
        return a + (b - a) * f;
    }

    /** Smooth noise in two dimensions, [0, 1). */
    public static double smooth2(double x, double y, long seed) {
        long i = (long) Math.floor(x), j = (long) Math.floor(y);
        double fx = fade(x - i), fy = fade(y - j);
        double a = unit(i, j, seed), b = unit(i + 1, j, seed), c = unit(i, j + 1, seed), d = unit(i + 1, j + 1, seed);
        double ab = a + (b - a) * fx, cd = c + (d - c) * fx;
        return ab + (cd - ab) * fy;
    }

    /** Flicker for a light: around 1, changing smoothly over ticks. */
    public static float flicker(long tick, int seed) {
        if (seed == 0) return 1f;
        double v = 0.80 + 0.14 * smooth1(tick / 7.0, seed) + 0.08 * smooth1(tick / 2.3, seed * 13L + 5);
        return (float) v;
    }
}
