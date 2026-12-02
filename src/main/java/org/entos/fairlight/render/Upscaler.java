package org.entos.fairlight.render;

/**
 * Scales the pixel frame up to the window. Each window pixel gets the colour of the pixels it covers,
 * weighted by how much of each it covers. Whole pixels therefore stay sharp, and only window pixels
 * that lie on a pixel boundary are blended. That gives even pixels even when the scale is not a whole number.
 */
public final class Upscaler {
    private int[] colA = new int[0], colB = new int[0], colW = new int[0];
    private int[] rowA = new int[0], rowW = new int[0];
    private int[][] rows = new int[0][];

    /**
     * @param src    the pixel frame, row by row with the row length stride
     * @param sw     the number of pixels used per row
     * @param sh     the number of rows
     * @param dst    the window's pixels, dw x dh
     * @param offX   where in the window the pixel frame's left edge lands, in window pixels
     * @param offY   where its top edge lands
     * @param s      window pixels per pixel, at least 1
     */
    public void scale(int[] src, int stride, int sw, int sh, int[] dst, int dw, int dh, double offX, double offY, double s) {
        if (colA.length < dw) {
            colA = new int[dw];
            colB = new int[dw];
            colW = new int[dw];
        }
        if (rowA.length < dh) {
            rowA = new int[dh];
            rowW = new int[dh];
        }
        table(dw, offX, s, sw, colA, colB, colW);
        int[] rowB = new int[dh];
        table(dh, offY, s, sh, rowA, rowB, rowW);
        int r0 = Integer.MAX_VALUE, r1 = -1;
        for (int y = 0; y < dh; y++) {
            r0 = Math.min(r0, rowA[y]);
            r1 = Math.max(r1, rowW[y] > 0 ? rowB[y] : rowA[y]);
        }
        if (rows.length < sh) rows = new int[sh][];
        int first = r0, last = r1;
        // horizontally: each used row of the pixel frame is scaled up once
        Bands.run(last - first + 1, (from, to) -> {
            for (int r = first + from; r < first + to; r++) {
                int[] out = rows[r];
                if (out == null || out.length < dw) rows[r] = out = new int[dw];
                int base = r * stride;
                for (int x = 0; x < dw; x++) {
                    int w = colW[x];
                    int a = src[base + colA[x]];
                    out[x] = w == 0 ? a : mix(a, src[base + colB[x]], w);
                }
            }
        });
        // vertically: each row in the window is a scaled-up row, or a blend of two
        Bands.run(dh, (from, to) -> {
            for (int y = from; y < to; y++) {
                int w = rowW[y];
                int[] a = rows[rowA[y]];
                int at = y * dw;
                if (w == 0) {
                    System.arraycopy(a, 0, dst, at, dw);
                } else {
                    int[] b = rows[rowB[y]];
                    for (int x = 0; x < dw; x++) dst[at + x] = mix(a[x], b[x], w);
                }
            }
        });
    }

    /** For each window pixel: the pixel it starts in, the next pixel, and the next pixel's share in 1/256. */
    private static void table(int n, double off, double s, int size, int[] a, int[] b, int[] w) {
        for (int i = 0; i < n; i++) {
            double lo = (i - off) / s, hi = (i + 1 - off) / s;
            int p = (int) Math.floor(lo);
            int weight = 0;
            if (hi > p + 1) weight = (int) Math.round((hi - (p + 1)) / (hi - lo) * 256);
            a[i] = clamp(p, size);
            b[i] = clamp(p + 1, size);
            w[i] = Math.min(256, weight);
        }
    }

    private static int clamp(int v, int size) { return v < 0 ? 0 : v >= size ? size - 1 : v; }

    /** Blends two colours; w is the second colour's share in 1/256. */
    static int mix(int a, int b, int w) {
        int iw = 256 - w;
        int rb = (((a & 0xff00ff) * iw + (b & 0xff00ff) * w) >>> 8) & 0xff00ff;
        int g = (((a & 0x00ff00) * iw + (b & 0x00ff00) * w) >>> 8) & 0x00ff00;
        return rb | g;
    }
}
