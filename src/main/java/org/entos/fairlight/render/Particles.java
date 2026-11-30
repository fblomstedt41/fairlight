package org.entos.fairlight.render;

import org.entos.fairlight.scene.Environment;
import org.entos.fairlight.scene.EnvironmentBuilder;
import org.entos.fairlight.scene.Light;
import org.entos.fairlight.scene.Noise;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

import static org.entos.fairlight.render.TexelRaster.*;

/**
 * Weather and life drawn after the light: rain with splashes, falling ash, rising embers, dust, sparks from
 * fires and birds. Particles keep no state: each one's place is worked out from the tick, so every replay
 * shows the same.
 */
final class Particles {
    private Particles() { }

    static void apply(int[] color, int[] aux, int w, int h, int ox, int oy, Scene scene, double visTop, double visBottom) {
        Environment env = scene.env;
        if (env == null || env.ambientOnly) return;
        long t = scene.tick;
        boolean[] outdoor = new boolean[8];
        outdoor[0] = scene.outdoors;
        outdoor[SKY_SLOT] = scene.outdoors;
        for (int k = 0; k < scene.glimpses.size() && k < 6; k++) outdoor[k + 1] = scene.glimpses.get(k).outdoors;
        float lum = (float) Math.min(1.2, EnvironmentBuilder.lum(env.skyLight) * 1.8 + 0.15);
        if (env.rain > 0.02) rain(color, aux, w, h, t, env, outdoor, lum);
        double[] b = scene.bounds;
        if (b != null) {
            String amb = scene.ambience;
            if ("ash".equals(amb) || "embers".equals(amb)) {
                ash(color, aux, w, h, ox, oy, b, t, env, lum);
                embers(color, aux, w, h, ox, oy, b, t, "embers".equals(amb) ? 60 : 30);
            }
            if ("dust".equals(amb) || (!scene.outdoors && !scene.glimpses.isEmpty() && env.night < 0.5)) {
                float room = (float) Math.min(1, EnvironmentBuilder.lum(env.ambient(scene.kind, scene.outdoors, 0)) * 2.4 + 0.1);
                dust(color, aux, w, h, ox, oy, b, t, shade(0xe8dcc0, room));
            }
        }
        for (Light l : scene.lights) {
            if (l.slot() != 0 || l.seed() == 0 || l.fire() || l.r() < l.g() * 1.3) continue;
            sparks(color, aux, w, h, ox, oy, l, t);
        }
        if (scene.outdoors && env.hour > 6.5 && env.hour < 18.5 && env.cloud < 0.7 && env.rain < 0.3) {
            birds(color, w, h, oy, visTop, t);
        }
    }

    private static void put(int[] color, int[] aux, int w, int h, int tx, int ty, int rgb, double alpha) {
        if (tx < 0 || ty < 0 || tx >= w || ty >= h) return;
        int i = ty * w + tx;
        color[i] = alpha >= 1 ? rgb : LightPass.mix(color[i], rgb, alpha);
    }

    /** True if the particle is in front of the surface in that pixel; points along the view line (2, 2, 1) are compared. */
    private static boolean inFront(int a, int ox, int oy, int tx, int ty, double px, double py, double pz) {
        if (a == 0 || slot(a) == SKY_SLOT) return true;
        double z = unpackZ(a);
        double ax = 2.0 * (ox + tx) + 1, ay = 2.0 * (oy + ty) + 1;
        double key = 2 * Projection.worldX(ax, ay, z) + 2 * Projection.worldY(ax, ay, z) + z;
        return 2 * px + 2 * py + pz >= key - 0.02;
    }

    private static void rain(int[] color, int[] aux, int w, int h, long t, Environment env, boolean[] outdoor, float lum) {
        int drop = shade(0x9fb2cc, lum);
        int n = (int) Math.min(1200, 0.010 * w * h * env.rain);
        double slant = env.windX * 0.9;
        for (int i = 0; i < n; i++) {
            int life = 18 + (int) (Noise.unit(i, 1, 501) * 10);
            long off = (long) (Noise.unit(i, 2, 502) * life);
            long g = Math.floorDiv(t + off, life), age = Math.floorMod(t + off, life);
            double x = Noise.unit(i, g, 503) * (w + 60) - 30 + age * slant, y = Noise.unit(i, g, 504) * (h + 60) - 60 + age * 3.2;
            for (int k = 0; k < 3; k++) {
                int tx = (int) Math.floor(x + k * slant / 3.2), ty = (int) Math.floor(y + k);
                if (tx < 0 || ty < 0 || tx >= w || ty >= h) continue;
                if (!outdoor[slot(aux[ty * w + tx])]) continue;
                put(color, aux, w, h, tx, ty, drop, 0.55);
            }
        }
        int m = (int) Math.min(400, 0.0035 * w * h * env.rain);
        int splash = shade(0xc8d6e8, lum);
        for (int i = 0; i < m; i++) {
            long g = Math.floorDiv(t + i * 3L, 9), age = Math.floorMod(t + i * 3L, 9);
            if (age > 4) continue;
            int tx = (int) (Noise.unit(i, g, 505) * w), ty = (int) (Noise.unit(i, g, 506) * h);
            if (tx < 1 || ty < 1 || tx >= w - 1 || ty >= h) continue;
            int a = aux[ty * w + tx];
            if (a == 0 || face(a) != TOP || slot(a) == SKY_SLOT || !outdoor[slot(a)]) continue;
            int spread = age < 2 ? 0 : 1;
            put(color, aux, w, h, tx, ty, splash, 0.7);
            put(color, aux, w, h, tx - 1 - spread, ty - 1, splash, 0.5);
            put(color, aux, w, h, tx + 1 + spread, ty - 1, splash, 0.5);
        }
    }

    private static void ash(int[] color, int[] aux, int w, int h, int ox, int oy, double[] b, long t, Environment env, float lum) {
        int flake = shade(0xb8b0a8, lum);
        double area = (b[2] - b[0]) * (b[3] - b[1]);
        int n = (int) Math.min(500, area * 1.6);
        for (int i = 0; i < n; i++) {
            int life = 420;
            long off = (long) (Noise.unit(i, 3, 511) * life);
            long g = Math.floorDiv(t + off, life), age = Math.floorMod(t + off, life);
            double x = b[0] + Noise.unit(i, g, 512) * (b[2] - b[0]) + env.windX * age * 0.004;
            double y = b[1] + Noise.unit(i, g, 513) * (b[3] - b[1]) + env.windY * age * 0.004 + 0.15 * StrictMath.sin(age * 0.05 + i);
            double z = b[4] + 3.2 - age * 0.008;
            if (z < b[4]) continue;
            drawPoint(color, aux, w, h, ox, oy, x, y, z, flake, 0.85);
        }
    }

    private static void embers(int[] color, int[] aux, int w, int h, int ox, int oy, double[] b, long t, int n) {
        for (int i = 0; i < n; i++) {
            int life = 240;
            long off = (long) (Noise.unit(i, 4, 521) * life);
            long g = Math.floorDiv(t + off, life), age = Math.floorMod(t + off, life);
            if (Noise.unit(i, g, 524) < 0.3 && (t / 4 + i) % 3 == 0) continue;
            double x = b[0] + Noise.unit(i, g, 522) * (b[2] - b[0]) + 0.2 * StrictMath.sin(age * 0.07 + i);
            double y = b[1] + Noise.unit(i, g, 523) * (b[3] - b[1]);
            double z = b[4] + age * 0.012;
            int c = age < life * 0.6 ? 0xffa040 : 0xc85020;
            drawPoint(color, aux, w, h, ox, oy, x, y, z, c, 1);
        }
    }

    private static void dust(int[] color, int[] aux, int w, int h, int ox, int oy, double[] b, long t, int mote) {
        double area = (b[2] - b[0]) * (b[3] - b[1]);
        int n = (int) Math.min(50, area * 0.8);
        for (int i = 0; i < n; i++) {
            double x = b[0] + Noise.unit(i, 1, 531) * (b[2] - b[0]) + 0.3 * StrictMath.sin(t * 0.004 + i * 1.7);
            double y = b[1] + Noise.unit(i, 2, 532) * (b[3] - b[1]) + 0.3 * StrictMath.cos(t * 0.003 + i * 1.3);
            double z = b[4] + 0.3 + Noise.unit(i, 3, 533) * 1.6 + 0.2 * StrictMath.sin(t * 0.005 + i);
            drawPoint(color, aux, w, h, ox, oy, x, y, z, mote, 0.22);
        }
    }

    private static void sparks(int[] color, int[] aux, int w, int h, int ox, int oy, Light l, long t) {
        for (int i = 0; i < 6; i++) {
            int life = 50;
            long off = (long) (Noise.unit(i, l.seed(), 541) * life);
            long g = Math.floorDiv(t + off, life), age = Math.floorMod(t + off, life);
            if (Noise.unit(i, g, l.seed() + 9L) < 0.4) continue;
            double vx = (Noise.unit(i, g, 542) - 0.5) * 0.02, vy = (Noise.unit(i, g, 543) - 0.5) * 0.02;
            if (age > 34) continue;
            double x = l.x() + vx * age, y = l.y() + vy * age, z = l.z() + age * 0.016 - age * age * 0.00016;
            drawPoint(color, aux, w, h, ox, oy, x, y, z, age < 30 ? 0xffd070 : 0xff7a30, 1);
        }
    }

    private static void birds(int[] color, int w, int h, int oy, double visTop, long t) {
        long period = 2400, phase = Math.floorMod(t, period);
        if (phase > 1100) return;
        long flock = Math.floorDiv(t, period);
        int dark = 0x26252e;
        for (int i = 0; i < 5; i++) {
            double x = -12 + (w + 24) * phase / 1100.0 - i * 7 + Noise.unit(i, flock, 551) * 4;
            double y = visTop - oy + 14 + i % 2 * 4 + Noise.unit(i, flock, 552) * 10 + StrictMath.sin(phase * 0.02 + i) * 2;
            int tx = (int) x, ty = (int) y;
            boolean up = ((t / 7) + i) % 2 == 0;
            put(color, null, w, h, tx, ty, dark, 1);
            put(color, null, w, h, tx - 1, ty + (up ? -1 : 0), dark, 1);
            put(color, null, w, h, tx + 1, ty + (up ? -1 : 0), dark, 1);
            put(color, null, w, h, tx - 2, ty + (up ? -1 : 1), dark, 0.7);
            put(color, null, w, h, tx + 2, ty + (up ? -1 : 1), dark, 0.7);
        }
    }

    private static void drawPoint(int[] color, int[] aux, int w, int h, int ox, int oy, double x, double y, double z, int rgb, double a) {
        int tx = (int) Math.floor(Projection.sx(x, y) / 2) - ox, ty = (int) Math.floor(Projection.sy(x, y, z) / 2) - oy;
        if (tx < 0 || ty < 0 || tx >= w || ty >= h) return;
        if (!inFront(aux[ty * w + tx], ox, oy, tx, ty, x, y, z)) return;
        put(color, aux, w, h, tx, ty, rgb, a);
    }

    private static int shade(int rgb, float f) {
        return LightPass.scale(rgb, f, f, f);
    }
}
