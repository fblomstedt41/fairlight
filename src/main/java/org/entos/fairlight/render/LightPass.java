package org.entos.fairlight.render;

import org.entos.fairlight.scene.Environment;
import org.entos.fairlight.scene.Light;
import org.entos.fairlight.scene.Noise;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

import java.util.ArrayList;
import java.util.List;

import static org.entos.fairlight.render.TexelRaster.*;

/**
 * Lights the finished pixel frame. Each pixel's world point is rebuilt from its grid position and height;
 * it gets the ambient light of its space for its face orientation, darkened by shadow, plus the light sources
 * near it, and ground mist on top. Lights are sorted into 16 x 16 tiles with at most four per tile.
 */
final class LightPass {
    static final int TILE = 16;
    private static final int[] TONE = new int[2048];
    private static final float[] SIN = new float[1024];

    static {
        for (int v = 0; v < TONE.length; v++) {
            double out = v <= 210 ? v : 210 + 45 * (1 - Math.exp(-(v - 210) / 70.0));
            TONE[v] = (int) Math.round(Math.min(255, out));
        }
        for (int i = 0; i < SIN.length; i++) SIN[i] = (float) StrictMath.sin(i * 2 * Math.PI / SIN.length);
    }

    private static float sin(double x) { return SIN[(int) Math.floorMod((long) (x * SIN.length / (2 * Math.PI)), SIN.length)]; }

    /** Per-frame light data, flattened for speed. */
    private static final class L {
        double x, y, z, dx, dy, dz, len2, r2;
        float cr, cg, cb;
        boolean fire;
        int slot;
        int[] tile;
    }

    static void apply(int[] color, int[] aux, int w, int h, int ox, int oy, Scene scene) {
        Environment env = scene.env;
        // ambient per slot and face
        float[][][] amb = new float[8][4][];
        double[] floorZ = new double[8], mist = new double[8];
        for (int s = 0; s < 8; s++) for (int f = 0; f < 4; f++) amb[s][f] = new float[] { 1, 1, 1 };
        fill(amb[0], env, scene.kind, scene.outdoors);
        floorZ[0] = scene.bounds == null ? 0 : scene.bounds[4];
        mist[0] = mistOf(env, scene.ambience);
        for (int k = 0; k < scene.glimpses.size() && k < 6; k++) {
            Scene.Glimpse g = scene.glimpses.get(k);
            fill(amb[k + 1], env, g.kind, g.outdoors);
            floorZ[k + 1] = g.bounds == null ? 0 : g.bounds[4];
            mist[k + 1] = mistOf(env, g.ambience);
        }
        // ambient for surfaces that carry their own direction, per slot and normal index
        float[][][] ambN = new float[8][64][];
        int slots = Math.min(7, scene.glimpses.size() + 1);
        for (int s = 0; s < 8; s++) {
            for (int k = 1; k < 64; k++) {
                if (s >= slots || env == null) { ambN[s][k] = amb[s][0]; continue; }
                Scene.Glimpse g = s == 0 ? null : scene.glimpses.get(s - 1);
                ambN[s][k] = env.ambientN(s == 0 ? scene.kind : g.kind, s == 0 ? scene.outdoors : g.outdoors, NX[k], NY[k], NZ[k]);
            }
        }
        // fire matters less in bright daylight: its light is scaled by how dark the space is
        float[] fireGain = new float[8];
        for (int k = 0; k < 8; k++) {
            float[] top = amb[k][0];
            double lum = 0.3 * top[0] + 0.59 * top[1] + 0.11 * top[2];
            fireGain[k] = (float) Math.max(0.3, Math.min(1, 1.25 - lum * 1.3));
        }
        long tick = scene.tick;
        // lights
        List<L> lights = new ArrayList<>();
        for (Light l : scene.lights) {
            L q = new L();
            q.x = l.x(); q.y = l.y(); q.z = l.z();
            q.dx = l.x2() - l.x(); q.dy = l.y2() - l.y(); q.dz = l.z2() - l.z();
            q.len2 = q.dx * q.dx + q.dy * q.dy + q.dz * q.dz;
            q.r2 = l.radius() * l.radius();
            float f = l.intensity() * Noise.flicker(tick, l.seed()) * fireGain[Math.max(0, Math.min(7, l.slot()))];
            q.cr = l.r() * f; q.cg = l.g() * f; q.cb = l.b() * f;
            q.fire = l.fire();
            q.slot = l.slot();
            lights.add(q);
            int[] rect = rect(l, ox, oy);
            q.tile = rect;
        }
        int tw = (w + TILE - 1) / TILE, th = (h + TILE - 1) / TILE;
        // each tile keeps every light that reaches it, strongest first; a pixel uses the four strongest of its own slot
        List<List<Integer>> lists = new ArrayList<>(tw * th);
        for (int t = 0; t < tw * th; t++) lists.add(null);
        for (int i = 0; i < lights.size(); i++) {
            int[] rc = lights.get(i).tile;
            for (int y = Math.max(0, rc[1] / TILE); y <= Math.min(th - 1, rc[3] / TILE); y++) {
                for (int x = Math.max(0, rc[0] / TILE); x <= Math.min(tw - 1, rc[2] / TILE); x++) {
                    int t = y * tw + x;
                    if (lists.get(t) == null) lists.set(t, new ArrayList<>(4));
                    lists.get(t).add(i);
                }
            }
        }
        int[][] bins = new int[tw * th][];
        int[] counts = new int[tw * th];
        for (int t = 0; t < tw * th; t++) {
            List<Integer> l = lists.get(t);
            if (l == null) continue;
            l.sort((a, b) -> {
                int c = Double.compare(strength(lights.get(b)), strength(lights.get(a)));
                return c != 0 ? c : Integer.compare(a, b);
            });
            bins[t] = l.stream().mapToInt(Integer::intValue).toArray();
            counts[t] = bins[t].length;
        }
        L[] all = lights.toArray(new L[0]);
        float fogR = 0.62f, fogG = 0.66f, fogB = 0.74f;
        double tt = tick / 60.0;
        Bands.run(h, (from, to) -> {
            for (int ty = from; ty < to; ty++) {
                double ay = 2.0 * (oy + ty) + 1;
                int row = ty * w, trow = (ty / TILE) * tw;
                for (int tx = 0; tx < w; tx++) {
                    int i = row + tx, a = aux[i];
                    int slot = a >> SLOT_SHIFT & 7;
                    if (a == 0 || slot == SKY_SLOT) continue;
                    int c = color[i];
                    int cls = a >> CLASS_SHIFT & 7;
                    if ((a & EMISSIVE) != 0) {
                        if (cls == EMBER) {
                            double ax = 2.0 * (ox + tx) + 1;
                            float p = 0.78f + 0.22f * sin(tt * 2.1 + ax * 0.37 + ay * 0.21);
                            color[i] = scale(c, p, p, p);
                        }
                        continue;
                    }
                    int face = a >> FACE_SHIFT & 3;
                    double z = ((a & Z_MASK) - 512) / 32.0;
                    double ax = 2.0 * (ox + tx) + 1;
                    double wx = Projection.worldX(ax, ay, z), wy = Projection.worldY(ax, ay, z);
                    int ni = a >>> NORMAL_SHIFT;
                    float[] am = ni == 0 ? amb[slot][face == FLAT ? 0 : face] : ambN[slot][ni];
                    float sh = 1 - 0.78f * ((a >> SHADOW_SHIFT & 15) / 15f);
                    float lr = am[0] * sh, lg = am[1] * sh, lb = am[2] * sh;
                    if (cls == GRASS) {
                        float wave = 1 + 0.07f * sin((wx + wy) * 1.4 - tt * 2.6);
                        lr *= wave; lg *= wave; lb *= wave;
                    }
                    int[] bin = bins[trow + tx / TILE];
                    int n = counts[trow + tx / TILE];
                    int used = 0;
                    for (int k = 0; k < n && used < 4; k++) {
                        L l = all[bin[k]];
                        if (l.slot != slot) continue;
                        used++;
                        if (l.fire && (a & FIRE_SHADOW) != 0) continue;
                        double px = l.x, py = l.y, pz = l.z;
                        if (l.len2 > 0) {
                            double t = ((wx - l.x) * l.dx + (wy - l.y) * l.dy + (z - l.z) * l.dz) / l.len2;
                            t = t < 0 ? 0 : t > 1 ? 1 : t;
                            px += l.dx * t; py += l.dy * t; pz += l.dz * t;
                        }
                        double vx = px - wx, vy = py - wy, vz = pz - z;
                        double d2 = vx * vx + vy * vy + vz * vz;
                        if (d2 >= l.r2) continue;
                        double q = 1 - d2 / l.r2;
                        double nd = ni != 0 ? NX[ni] * vx + NY[ni] * vy + NZ[ni] * vz : face == TOP || face == FLAT ? vz : face == XF ? vx : vy;
                        double hl = 0.35 + 0.65 * Math.max(0, nd / Math.sqrt(d2 + 1e-6));
                        float f = (float) (q * q * hl);
                        lr += l.cr * f; lg += l.cg * f; lb += l.cb * f;
                    }
                    int out = scale(c, lr, lg, lb);
                    double m = mist[slot];
                    if (m > 0) {
                        double above = z - floorZ[slot];
                        if (above < 1.6) {
                            double amt = m * Math.exp(-Math.max(0, above) / 0.55)
                                * (0.62 + 0.38 * sin(wx * 1.3 + tt * 0.25) * sin(wy * 1.1 - tt * 0.18));
                            if (amt > 0.01) {
                                float lum = (lr + lg + lb) / 3;
                                int fr = Math.min(255, (int) (fogR * lum * 230)), fg = Math.min(255, (int) (fogG * lum * 230)),
                                    fb = Math.min(255, (int) (fogB * lum * 230));
                                out = mix(out, fr << 16 | fg << 8 | fb, Math.min(0.85, amt));
                            }
                        }
                    }
                    color[i] = out;
                }
            }
        });
    }

    private static double strength(L l) { return l.cr + l.cg + l.cb + (l.fire ? 10 : 0); }

    private static double mistOf(Environment env, String ambience) {
        if (env == null || !"mist".equals(ambience)) return 0;
        return 0.5 * env.mist;
    }

    private static void fill(float[][] out, Environment env, String kind, boolean outdoors) {
        for (int f = 0; f < 3; f++) out[f] = env == null ? new float[] { 1, 1, 1 } : env.ambient(kind, outdoors, f);
        out[3] = out[0];
    }

    /** Screen rectangle in buffer texels that a light can reach: {x0, y0, x1, y1}. */
    private static int[] rect(Light l, int ox, int oy) {
        double r = l.radius();
        double x0 = Math.min(l.x(), l.x2()) - r, x1 = Math.max(l.x(), l.x2()) + r;
        double y0 = Math.min(l.y(), l.y2()) - r, y1 = Math.max(l.y(), l.y2()) + r;
        double z0 = Math.min(l.z(), l.z2()) - r, z1 = Math.max(l.z(), l.z2()) + r;
        double sx0 = Projection.sx(x0, y1), sx1 = Projection.sx(x1, y0);
        double sy0 = Projection.sy(x0, y0, z1), sy1 = Projection.sy(x1, y1, z0);
        return new int[] { (int) Math.floor(sx0 / 2) - ox, (int) Math.floor(sy0 / 2) - oy, (int) Math.ceil(sx1 / 2) - ox,
            (int) Math.ceil(sy1 / 2) - oy };
    }

    static int scale(int c, float r, float g, float b) {
        int cr = (int) ((c >> 16 & 255) * r), cg = (int) ((c >> 8 & 255) * g), cb = (int) ((c & 255) * b);
        return TONE[Math.min(2047, cr)] << 16 | TONE[Math.min(2047, cg)] << 8 | TONE[Math.min(2047, cb)];
    }

    static int mix(int a, int b, double t) {
        int w = (int) (t * 256);
        return Upscaler.mix(a, b, Math.max(0, Math.min(256, w)));
    }
}
