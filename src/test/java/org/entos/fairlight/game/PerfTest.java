package org.entos.fairlight.game;

import org.entos.fairlight.art.ArtPainter;
import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.render.FrameComposer;
import org.entos.fairlight.render.GalleryTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fart: ett simuleringssteg och en ritad bildruta ska rymmas med god marginal i 1/60 sekund. */
class PerfTest {
    @Test
    @Tag("perf")
    void stepAndFrameFitTheBudget() {
        World w = WorldFactory.build(BaseLevel.def());
        Session s = new Session(w);
        InputFrame in = InputFrame.of(Button.RIGHT);
        for (int i = 0; i < 2000; i++) s.step(i % 120 < 60 ? in : InputFrame.NONE);
        long t0 = System.nanoTime();
        int steps = 20000;
        for (int i = 0; i < steps; i++) s.step(i % 120 < 60 ? in : InputFrame.NONE);
        double stepMs = (System.nanoTime() - t0) / 1e6 / steps;

        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        FrameComposer composer = new FrameComposer();
        ArtPainter painter = new ArtPainter();
        double worst = 0;
        String worstSpace = "";
        for (String id : w.spaces.keySet()) {
            World ww = WorldFactory.build(BaseLevel.def());
            Space sp = ww.spaces.get(id);
            GalleryTest.placePlayer(ww, sp);
            Session ss = new Session(ww);
            for (int i = 0; i < 30; i++) composer.draw(g, 1280, 720, ss.scene(), ss.director.camera, painter);
            int frames = 60;
            long[] t = new long[frames];
            for (int i = 0; i < frames; i++) {
                long f0 = System.nanoTime();
                composer.draw(g, 1280, 720, ss.scene(), ss.director.camera, painter);
                t[i] = System.nanoTime() - f0;
            }
            java.util.Arrays.sort(t);
            double ms = t[frames / 2] / 1e6;
            if (ms > worst) { worst = ms; worstSpace = id; }
        }
        g.dispose();
        System.out.printf("fart: steg %.3f ms, långsammaste bildruta %.2f ms (i %s), %d lådor%n", stepMs, worst, worstSpace, w.bodies.size());
        assertTrue(stepMs < 0.5, "ett simuleringssteg tar för lång tid: " + stepMs + " ms");
        assertTrue(worst < 8.0, "en bildruta tar för lång tid: " + worst + " ms i " + worstSpace);
    }
}
