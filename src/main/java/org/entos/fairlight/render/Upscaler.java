package org.entos.fairlight.render;

/**
 * Förstorar pixelramen till fönstret. Varje bildpunkt i fönstret får färgen av de pixlar den täcker,
 * vägda efter hur stor del den täcker. Hela pixlar blir därför skarpa, och bara bildpunkter
 * som ligger på en pixelgräns blandas. Det ger jämna pixlar även när förstoringen inte är ett heltal.
 */
public final class Upscaler {
    private int[] colA = new int[0], colB = new int[0], colW = new int[0];
    private int[] rowA = new int[0], rowW = new int[0];
    private int[][] rows = new int[0][];

    /**
     * @param src    pixelramen, radvis med radlängden stride
     * @param sw     antal använda pixlar per rad
     * @param sh     antal rader
     * @param dst    fönstrets bildpunkter, dw x dh
     * @param offX   var i fönstret pixelramens vänstra kant hamnar, i bildpunkter
     * @param offY   var dess övre kant hamnar
     * @param s      bildpunkter per pixel, minst 1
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
        // vågrätt: varje använd rad i pixelramen förstoras en gång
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
        // lodrätt: varje rad i fönstret är en förstorad rad, eller en blandning av två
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

    /** För varje bildpunkt: pixeln den börjar i, nästa pixel, och nästa pixels andel i 1/256. */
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

    /** Blandar två färger; w är den andra färgens andel i 1/256. */
    static int mix(int a, int b, int w) {
        int iw = 256 - w;
        int rb = (((a & 0xff00ff) * iw + (b & 0xff00ff) * w) >>> 8) & 0xff00ff;
        int g = (((a & 0x00ff00) * iw + (b & 0x00ff00) * w) >>> 8) & 0x00ff00;
        return rb | g;
    }
}
