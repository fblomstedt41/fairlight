package org.entos.fairlight.render;

/** A soft glow around flames and glowing embers: bright pixels are blurred at quarter size and added back. */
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
        float k = 0.55f / 16;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int j = (y >> 2) * bw + (x >> 2);
                if (r[j] < 1 && g[j] < 1) continue;
                int i = y * w + x, c = color[i];
                int cr = Math.min(255, (c >> 16 & 255) + (int) (r[j] * k)), cg = Math.min(255, (c >> 8 & 255) + (int) (g[j] * k)),
                    cb = Math.min(255, (c & 255) + (int) (b[j] * k));
                color[i] = cr << 16 | cg << 8 | cb;
            }
        }
    }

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
