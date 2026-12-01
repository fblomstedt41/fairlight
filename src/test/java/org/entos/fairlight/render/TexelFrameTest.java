package org.entos.fairlight.render;

import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.DaySettings;
import org.entos.fairlight.core.model.WeatherSettings;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.game.Session;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/** The pixel frame is fixed to the world: moving the camera or zooming only moves what is shown. */
class TexelFrameTest {
    private record Frame(int ox, int oy, int w, int h, int[] color, int[] aux) { }

    private static Frame frame(FrameComposer c, Session s, double cx, double cy, double zoom) {
        s.director.camera.cx = cx;
        s.director.camera.cy = cy;
        s.director.camera.zoom = zoom;
        BufferedImage win = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = win.createGraphics();
        c.draw(g, 1280, 720, s.scene(), s.director.camera, new PixelArt());
        g.dispose();
        int n = c.texelW * c.texelH;
        return new Frame(c.originX, c.originY, c.texelW, c.texelH, Arrays.copyOf(c.colors(), n), Arrays.copyOf(c.aux(), n));
    }

    /** Pixels that differ where both frames show the world (the sky follows the window, so it is left out). */
    private static int differing(Frame a, Frame b) {
        int bad = 0, m = FrameComposer.MARGIN;
        for (int y = Math.max(a.oy, b.oy) + m; y < Math.min(a.oy + a.h, b.oy + b.h) - m; y++) {
            for (int x = Math.max(a.ox, b.ox) + m; x < Math.min(a.ox + a.w, b.ox + b.w) - m; x++) {
                int i = (y - a.oy) * a.w + x - a.ox, j = (y - b.oy) * b.w + x - b.ox;
                if (TexelRaster.slot(a.aux[i]) == TexelRaster.SKY_SLOT || TexelRaster.slot(b.aux[j]) == TexelRaster.SKY_SLOT) continue;
                if (a.color[i] != b.color[j]) bad++;
            }
        }
        return bad;
    }

    private static Session session(String space) {
        World w = WorldFactory.build(BaseLevel.def());
        GalleryTest.placePlayer(w, w.spaces.get(space));
        w.day = DaySettings.fixed(21);
        w.weather = WeatherSettings.CLEAR;
        w.tick = 600;
        return new Session(w);
    }

    @Test
    void movingTheCameraOrZoomingDoesNotChangeASinglePixel() {
        for (String space : new String[] { "K", "C", "FD", "H" }) {
            Session s = session(space);
            double cx = s.director.camera.cx, cy = s.director.camera.cy;
            FrameComposer c = new FrameComposer();
            Frame a = frame(c, s, cx, cy, 0.75);
            java.util.Random rnd = new java.util.Random(space.hashCode());
            for (int k = 0; k < 6; k++) {
                double dx = (rnd.nextDouble() - 0.5) * 60, dy = (rnd.nextDouble() - 0.5) * 40;
                Frame b = frame(c, s, cx + dx, cy + dy, 0.75);
                assertEquals(0, differing(a, b), String.format("camera moved (%.1f, %.1f) in %s", dx, dy, space));
            }
            Frame z = frame(c, s, cx, cy, 0.8);
            assertEquals(0, differing(a, z), "zoom in " + space);
        }
    }

    @Test
    void theFrameIsTheSameEveryTimeWithOrWithoutTheCache() {
        Session s = session("C");
        double cx = s.director.camera.cx, cy = s.director.camera.cy;
        Frame warm1 = frame(new FrameComposer(), s, cx, cy, 1.0);
        Frame warm2 = frame(new FrameComposer(), s, cx, cy, 1.0);
        assertArrayEquals(warm1.color, warm2.color);
        SpriteCache.setEnabled(false); FigureCache.setEnabled(false);
        try {
            Frame cold = frame(new FrameComposer(), s, cx, cy, 1.0);
            assertArrayEquals(warm1.color, cold.color, "kept pictures must give exactly what drawing from scratch gives");
            assertArrayEquals(warm1.aux, cold.aux);
        } finally {
            SpriteCache.setEnabled(true); FigureCache.setEnabled(true);
        }
    }
}
