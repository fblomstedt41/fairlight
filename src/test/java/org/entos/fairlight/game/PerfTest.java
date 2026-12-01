package org.entos.fairlight.game;

import org.entos.fairlight.art.PixelArt;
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
        PixelArt painter = new PixelArt();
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
        // scenes with things in motion: the awake dragon, its fire against a stone, and a hall with walking guards
        for (String scenario : new String[] { "dragon-aim", "dragon-fire", "dragon-strafe", "hall-guards" }) {
            Scenario sc = scenario(scenario);
            for (int i = 0; i < 30; i++) { sc.advance(); composer.draw(g, 1280, 720, sc.session.scene(), sc.camera(), painter); }
            int frames = 90;
            long[] t = new long[frames];
            for (int i = 0; i < frames; i++) {
                sc.advance();
                long f0 = System.nanoTime();
                composer.draw(g, 1280, 720, sc.session.scene(), sc.camera(), painter);
                t[i] = System.nanoTime() - f0;
            }
            java.util.Arrays.sort(t);
            double ms = t[frames / 2] / 1e6;
            System.out.printf("fart: %s median %.2f ms, 95 %% %.2f ms%n", scenario, ms, t[(int) (frames * 0.95)] / 1e6);
            if (ms > worst) { worst = ms; worstSpace = scenario; }
        }
        g.dispose();
        System.out.printf("fart: steg %.3f ms, långsammaste bildruta %.2f ms (i %s), %d lådor%n", stepMs, worst, worstSpace, w.bodies.size());
        assertTrue(stepMs < 0.5, "ett simuleringssteg tar för lång tid: " + stepMs + " ms");
        assertTrue(worst < 8.0, "en bildruta tar för lång tid: " + worst + " ms i " + worstSpace);
    }

    private record Scenario(World world, Session session, org.entos.fairlight.scene.Camera fixed) {
        org.entos.fairlight.scene.Camera camera() { return fixed != null ? fixed : session.director.camera; }

        /** One tick on, as the game would: the clock and every creature's timer move together. */
        void advance() {
            world.tick++;
            for (org.entos.fairlight.core.model.Body b : world.bodies.values()) if (b.brain != null) b.brain.timer++;
        }
    }

    /** A scene in motion at night, when the most light is in use. */
    private static Scenario scenario(String name) {
        switch (name) {
            case "dragon-strafe" -> {
                // the dragon flying its pass, breathing fire down onto a burning trail
                org.entos.fairlight.render.DragonGalleryTest.Arena a = org.entos.fairlight.render.DragonGalleryTest.arena(1);
                org.entos.fairlight.render.DragonGalleryTest.pose(a, "strafe", 50);
                Session s = new Session(a.world());
                s.director.camera.zoom = 0.5;
                return new Scenario(a.world(), s, s.director.camera);
            }
            case "dragon-aim", "dragon-fire" -> {
                org.entos.fairlight.render.DragonGalleryTest.Arena a = org.entos.fairlight.render.DragonGalleryTest.arena(1);
                if (name.equals("dragon-fire")) {
                    a.player().x = 11;
                    a.player().y = 13.2;
                }
                org.entos.fairlight.render.DragonGalleryTest.pose(a, name.equals("dragon-fire") ? "fire" : "aim", 30);
                Session s = new Session(a.world());
                s.director.camera.zoom = 0.5;
                return new Scenario(a.world(), s, s.director.camera);
            }
            default -> {
                World w = WorldFactory.build(BaseLevel.def());
                GalleryTest.placePlayer(w, w.spaces.get("H"));
                w.day = org.entos.fairlight.core.model.DaySettings.fixed(1);
                for (org.entos.fairlight.core.model.Body b : w.bodies.values()) {
                    if (b.brain != null && "H".equals(b.spaceId)) {
                        b.brain.state = org.entos.fairlight.core.model.Brain.State.CHASE;
                        b.vx = 1.5;
                    }
                }
                return new Scenario(w, new Session(w), null);
            }
        }
    }
}
