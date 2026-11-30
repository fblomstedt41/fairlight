package org.entos.fairlight.render;

import org.entos.fairlight.art.ArtPainter;
import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.game.Session;
import org.entos.fairlight.scene.Scene;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/** Pixelramen sitter fast i världen: kamerarörelse och zoom flyttar bara utsnittet. */
class TexelFrameTest {
    private static int[] frame(FrameComposer c, Session s, double cx, double cy, double zoom) {
        s.director.camera.cx = cx;
        s.director.camera.cy = cy;
        s.director.camera.zoom = zoom;
        BufferedImage win = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = win.createGraphics();
        c.draw(g, 1280, 720, s.scene(), s.director.camera, new ArtPainter());
        g.dispose();
        BufferedImage t = c.renderTexels(s.scene(), c.originX, c.originY, c.texelW, c.texelH, new ArtPainter());
        int[] out = new int[c.texelW * c.texelH];
        t.getRGB(0, 0, c.texelW, c.texelH, out, 0, c.texelW);
        return out;
    }

    /** Jämför två pixelramar där de överlappar i världens rutnät, i den del som syns i fönstret. */
    private static int differing(int[] a, int ax, int ay, int aw, int ah, int[] b, int bx, int by, int bw, int bh) {
        int bad = 0, m = FrameComposer.MARGIN;
        for (int y = Math.max(ay, by) + m; y < Math.min(ay + ah, by + bh) - m; y++) {
            for (int x = Math.max(ax, bx) + m; x < Math.min(ax + aw, bx + bw) - m; x++) {
                int p = a[(y - ay) * aw + x - ax] & 0xffffff, q = b[(y - by) * bw + x - bx] & 0xffffff;
                if (p != q && !(sky(p) && sky(q))) bad++;
            }
        }
        return bad;
    }

    @Test
    void movingTheCameraOrZoomingOnlyShiftsTheFrame() {
        for (String space : new String[] { "K", "C", "FD" }) shiftOnly(space);
    }

    /** Himlen sitter fast i bilden, inte i världen, så den räknas bort utomhus. */
    private static final java.util.Set<Integer> SKY = java.util.Set.of(0x7f9fb8, 0x8eabc1, 0x9db7c9, 0xacc2d0, 0xbccdd6);

    private static boolean sky(int rgb) { return SKY.contains(rgb & 0xffffff); }

    private static void shiftOnly(String space) {
        World w = WorldFactory.build(BaseLevel.def());
        GalleryTest.placePlayer(w, w.spaces.get(space));
        Session s = new Session(w);
        double cx = s.director.camera.cx, cy = s.director.camera.cy;
        FrameComposer c = new FrameComposer();
        int[] a = frame(c, s, cx, cy, 0.75);
        int ax = c.originX, ay = c.originY, aw = c.texelW, ah = c.texelH;
        java.util.Random rnd = new java.util.Random(space.hashCode());
        for (int k = 0; k < 8; k++) {
            double dx = (rnd.nextDouble() - 0.5) * 60, dy = (rnd.nextDouble() - 0.5) * 40;
            int[] b = frame(c, s, cx + dx, cy + dy, 0.75);
            int bx = c.originX, by = c.originY, bw = c.texelW, bh = c.texelH;
            int bad = differing(a, ax, ay, aw, ah, b, bx, by, bw, bh);
            String what = String.format("kamerarörelse (%.1f, %.1f) i %s", dx, dy, space);
            if (bx == ax && by == ay) {
                assertEquals(0, bad, what + " inom samma ruta får inte ändra en enda pixel");
            } else {
                // Fas 1 ritar med Javas vanliga linjer, som skiljer sig nära ramens kant. Fas 2 ska få detta till noll.
                assertTrue(bad <= 24, what + " över en rutgräns ändrade " + bad + " pixlar");
            }
        }
        int[] z = frame(c, s, cx, cy, 0.8);
        int bad = differing(a, ax, ay, aw, ah, z, c.originX, c.originY, c.texelW, c.texelH);
        assertTrue(bad <= 24, "zoom ändrade " + bad + " pixlar i " + space);
    }

    @Test
    void theFrameIsTheSameEveryTime() {
        World w = WorldFactory.build(BaseLevel.def());
        Session s = new Session(w);
        FrameComposer c = new FrameComposer();
        Scene scene = s.scene();
        int[] a = frame(c, s, s.director.camera.cx, s.director.camera.cy, 1.0);
        int[] b = frame(new FrameComposer(), s, s.director.camera.cx, s.director.camera.cy, 1.0);
        assertArrayEquals(a, b);
        assertNotNull(scene);
    }
}
