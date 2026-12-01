package org.entos.fairlight.render;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Förstoringen av pixelramen: varje pixel behåller sin yta, hela förstoringar är exakta, trådar ändrar inget. */
class UpscalerTest {
    @AfterEach
    void restore() { Bands.setThreads(1); }

    @Test
    void everyPixelKeepsItsAreaAtAnyScale() {
        Random rnd = new Random(5);
        for (int k = 0; k < 40; k++) {
            double s = 1.2 + rnd.nextDouble() * 3.8, offX = -rnd.nextDouble() * 3, offY = -rnd.nextDouble() * 3;
            int sw = 12, sh = 10;
            int[] src = new int[sw * sh];
            src[5 * sw + 6] = 0xff0000;
            int dw = (int) Math.ceil(sw * s) - 6, dh = (int) Math.ceil(sh * s) - 6;
            int[] dst = new int[dw * dh];
            new Upscaler().scale(src, sw, sw, sh, dst, dw, dh, offX, offY, s);
            double sum = 0;
            for (int v : dst) sum += (v >> 16 & 255) / 255.0;
            assertEquals(s * s, sum, 2 * s / 256 * s + 0.6, "skala " + s);
        }
    }

    @Test
    void wholeScalesCopyPixelsExactly() {
        int sw = 7, sh = 5;
        int[] src = new int[sw * sh];
        for (int i = 0; i < src.length; i++) src[i] = i * 0x010203 + 0x101010;
        int s = 4, dw = sw * s, dh = sh * s;
        int[] dst = new int[dw * dh];
        new Upscaler().scale(src, sw, sw, sh, dst, dw, dh, 0, 0, s);
        for (int y = 0; y < dh; y++) {
            for (int x = 0; x < dw; x++) assertEquals(src[(y / s) * sw + x / s], dst[y * dw + x]);
        }
    }

    @Test
    void threadsDoNotChangeTheResult() {
        Random rnd = new Random(9);
        int sw = 330, sh = 190;
        int[] src = new int[sw * sh];
        for (int i = 0; i < src.length; i++) src[i] = rnd.nextInt() & 0xffffff;
        int[] one = new int[1280 * 720], many = new int[1280 * 720];
        Bands.setThreads(1);
        new Upscaler().scale(src, sw, sw, sh, one, 1280, 720, -2.6, -1.3, 3.9);
        Bands.setThreads(4);
        new Upscaler().scale(src, sw, sw, sh, many, 1280, 720, -2.6, -1.3, 3.9);
        assertArrayEquals(one, many);
    }
}
