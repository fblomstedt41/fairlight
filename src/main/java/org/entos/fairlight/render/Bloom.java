package org.entos.fairlight.render;

/** A soft glow around flames and glowing embers: bright pixels are blurred at quarter size and added back smoothly. */
final class Bloom {
    private Bloom() { }

    static void apply(int[] color, int[] aux, int w, int h) {
        int bw = (w + 3) / 4, bh = (h + 3) / 4;
        float[] r = new float[bw * bh], g = new float[bw * bh], b = new float[bw * bh];
        boolean any = false;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if ((aux[i] & TexelRaster.EMISSIVE) == 0) continue;
                int c = color[i], k = (y >> 2) * bw + (x >> 2);
                r[k] += (c >> 16 & 255);
                g[k] += (c >> 8 & 255);
                b[k] += (c & 255);
                any = true;
            }
        }
        if (!any) return;
        for (int pass = 0; pass < 2; pass++) {
            blur(r, bw, bh);
            blur(g, bw, bh);
            blur(b, bw, bh);
        }
        // added back at full size by blending the four nearest cells, so the glow fades smoothly instead of in squares
        float k = 0.55f / 16;
        int[] cx0 = new int[w];
        float[] cfx = new float[w];
        for (int x = 0; x < w; x++) {
            float gx = (x + 0.5f) / 4 - 0.5f;
            int x0 = (int) Math.floor(gx);
            cfx[x] = gx - x0;
            cx0[x] = x0;
        }
        for (int y = 0; y < h; y++) {
            float gy = (y + 0.5f) / 4 - 0.5f;
            int y0 = (int) Math.floor(gy);
            float fy = gy - y0;
            int ra = Math.max(0, Math.min(bh - 1, y0)) * bw, rb = Math.max(0, Math.min(bh - 1, y0 + 1)) * bw;
            for (int x = 0; x < w; x++) {
                int xa = Math.max(0, Math.min(bw - 1, cx0[x])), xb = Math.max(0, Math.min(bw - 1, cx0[x] + 1));
                float fx = cfx[x];
                float vr = lerp(lerp(r[ra + xa], r[ra + xb], fx), lerp(r[rb + xa], r[rb + xb], fx), fy);
                float vg = lerp(lerp(g[ra + xa], g[ra + xb], fx), lerp(g[rb + xa], g[rb + xb], fx), fy);
                if (vr < 1 && vg < 1) continue;
                float vb = lerp(lerp(b[ra + xa], b[ra + xb], fx), lerp(b[rb + xa], b[rb + xb], fx), fy);
                int i = y * w + x, c = color[i];
                int cr = Math.min(255, (c >> 16 & 255) + (int) (vr * k)), cg = Math.min(255, (c >> 8 & 255) + (int) (vg * k)),
                    cb = Math.min(255, (c & 255) + (int) (vb * k));
                color[i] = cr << 16 | cg << 8 | cb;
            }
        }
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static void blur(float[] v, int w, int h) {
        float[] t = new float[v.length];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float s = v[y * w + x] * 2;
                if (x > 0) s += v[y * w + x - 1];
                if (x < w - 1) s += v[y * w + x + 1];
                t[y * w + x] = s / 4;
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float s = t[y * w + x] * 2;
                if (y > 0) s += t[(y - 1) * w + x];
                if (y < h - 1) s += t[(y + 1) * w + x];
                v[y * w + x] = s / 4;
            }
        }
    }
}
