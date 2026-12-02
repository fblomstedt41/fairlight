package org.entos.fairlight.render;

import org.entos.fairlight.scene.Projection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A measurement ahead of phase 3: what does per-pixel light cost in the worst case, the ash field at zoom 0.5?
 * Each pixel gets its position in the world from its height and is lit by eight light sources with no culling.
 * This is an upper bound: the real lighting counts at most four lights per tile.
 */
class LightCostProbeTest {
    @AfterEach
    void restore() { Bands.setThreads(1); }

    static double run(int[] albedo, int[] aux, int[] out, int w, int h, float[][] lights, int ox, int oy) {
        long t0 = System.nanoTime();
        Bands.run(h, (from, to) -> {
            for (int y = from; y < to; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x, a = aux[i];
                    double z = (a & 1023) / 32.0;
                    double ax = (ox + x) * 2 + 1, ay = (oy + y) * 2 + 1;
                    double wx = Projection.worldX(ax, ay, z), wy = Projection.worldY(ax, ay, z);
                    float r = 0.25f, g = 0.24f, b = 0.30f;
                    for (float[] l : lights) {
                        double dx = wx - l[0], dy = wy - l[1], dz = z - l[2];
                        double t = (dx * dx + dy * dy + dz * dz) * l[3];
                        if (t >= 1) continue;
                        float f = (float) ((1 - t) * (1 - t)) * l[4];
                        r += f * l[5];
                        g += f * l[6];
                        b += f * l[7];
                    }
                    int c = albedo[i];
                    int cr = Math.min(255, (int) ((c >> 16 & 255) * r)), cg = Math.min(255, (int) ((c >> 8 & 255) * g)),
                        cb = Math.min(255, (int) ((c & 255) * b));
                    out[i] = cr << 16 | cg << 8 | cb;
                }
            }
        });
        return (System.nanoTime() - t0) / 1e6;
    }

    @Test
    @Tag("perf")
    void lightPerPixelFitsTheBudget() {
        int w = 643, h = 363;
        Random rnd = new Random(1);
        int[] albedo = new int[w * h], aux = new int[w * h], out = new int[w * h];
        for (int i = 0; i < albedo.length; i++) {
            albedo[i] = rnd.nextInt() & 0xffffff;
            aux[i] = rnd.nextInt(96);
        }
        float[][] lights = new float[8][];
        for (int k = 0; k < 8; k++) {
            float r = 3 + rnd.nextFloat() * 3;
            lights[k] = new float[] { 4 + rnd.nextFloat() * 20, rnd.nextFloat() * 14, 1, 1 / (r * r), 1.5f, 1f, 0.7f, 0.4f };
        }
        double one = Double.MAX_VALUE, many = Double.MAX_VALUE;
        for (int k = 0; k < 30; k++) {
            Bands.setThreads(1);
            one = Math.min(one, run(albedo, aux, out, w, h, lights, -10, 40));
            Bands.setThreads(4);
            many = Math.min(many, run(albedo, aux, out, w, h, lights, -10, 40));
        }
        System.out.printf("light: %d pixels, 8 lights each: %.2f ms on one thread, %.2f ms on %d threads%n", w * h, one, many,
            Bands.threads());
        assertTrue(many < 6, "the lighting takes too long: " + many + " ms");
    }
}
