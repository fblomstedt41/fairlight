package org.entos.fairlight.render;

import org.entos.fairlight.scene.Environment;

import static org.entos.fairlight.render.TexelRaster.*;

/**
 * Edges of figures, after the light. Each pixel on a figure's edge against what lies behind it is either lit
 * from the side of the sun or moon (a rim of light, strongest at night, so figures stand out in the dark) or,
 * by day, darkened a little into an outline.
 */
final class Outline {
    private Outline() { }

    static void apply(int[] color, int[] aux, int[] owner, int w, int h, int oy, Environment env, boolean outdoors, int focus, long tick,
                      int x0, int y0, int x1, int y1) {
        if (x1 < 0) return;
        x0 = Math.max(0, x0); y0 = Math.max(0, y0); x1 = Math.min(w, x1); y1 = Math.min(h, y1);
        double lx = 0, ly = 0, lz = 1, night = 0;
        float rr = 0.75f, rg = 0.8f, rb = 0.95f;
        if (env != null) {
            lx = env.lightDir[0];
            ly = env.lightDir[1];
            lz = env.lightDir[2];
            night = env.night;
            float m = Math.max(env.direct[0], Math.max(env.direct[1], env.direct[2]));
            if (m > 0.02) { rr = env.direct[0] / m; rg = env.direct[1] / m; rb = env.direct[2] / m; }
        }
        // the screen direction towards the light
        double sx = (lx - ly) * 32, sy = (lx + ly) * 16 - lz * 64, sl = Math.sqrt(sx * sx + sy * sy);
        if (sl < 1e-6) { sx = 0; sy = -1; } else { sx /= sl; sy /= sl; }
        // indoors there is no moon to catch an edge, so the rim is only a hint
        float rim = (float) (outdoors ? 0.16 + 0.34 * night : 0.1), dark = (float) (1 - 0.28 * (1 - night));
        float pulse = 0.65f + 0.35f * (float) StrictMath.sin(tick * 0.15);
        int[] dx = { -1, 1, 0, 0 }, dy = { 0, 0, -1, 1 };
        for (int ty = y0; ty < y1; ty++) {
            double ay = 2.0 * (oy + ty) + 1;
            for (int tx = x0; tx < x1; tx++) {
                int i = ty * w + tx, o = owner[i];
                if (o == 0) continue;
                int a = aux[i];
                if ((a & EMISSIVE) != 0 || (a >> SLOT_SHIFT & 7) != 0) continue;
                double key = ay / 8 + 9 * unpackZ(a);
                double lit = -2;
                boolean edge = false;
                for (int k = 0; k < 4; k++) {
                    int nx = tx + dx[k], ny = ty + dy[k];
                    boolean behind;
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) behind = true;
                    else {
                        int j = ny * w + nx, b = aux[j];
                        if (owner[j] == o) continue;
                        behind = o == focus || b == 0 || (b >> SLOT_SHIFT & 7) != 0 || (2.0 * (oy + ny) + 1) / 8 + 9 * unpackZ(b) < key - 0.45;
                    }
                    if (!behind) continue;
                    edge = true;
                    lit = Math.max(lit, dx[k] * sx + dy[k] * sy);
                }
                if (!edge) continue;
                int c = color[i];
                if (o == focus) {
                    color[i] = LightPass.mix(c, 0xffd86a, 0.55 + 0.3 * pulse);
                } else if (lit > 0.25) {
                    int r = Math.min(255, (int) ((c >> 16 & 255) + 255 * rim * rr * lit));
                    int g = Math.min(255, (int) ((c >> 8 & 255) + 255 * rim * rg * lit));
                    int bl = Math.min(255, (int) ((c & 255) + 255 * rim * rb * lit));
                    color[i] = r << 16 | g << 8 | bl;
                } else if (dark < 1) {
                    color[i] = LightPass.scale(c, dark, dark, dark);
                }
            }
        }
    }
}
