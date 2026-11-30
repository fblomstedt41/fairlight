package org.entos.fairlight.render;

import org.entos.fairlight.art.Icons;
import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.MiniLevel;
import org.entos.fairlight.core.save.WorldSnapshot;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.game.GameFlow;
import org.entos.fairlight.render.ui.Ui;
import org.entos.fairlight.testkit.Golden;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every screen as a reference image, drawn the way the window draws it. */
public class ScreensTest {
    public static final class MemoryHost implements GameFlow.Host {
        public final LevelDef level;
        public final Map<String, WorldSnapshot> saved = new HashMap<>();
        public boolean sound = true;

        public MemoryHost(LevelDef level) { this.level = level; }
        @Override public LevelDef level() { return level; }
        @Override public List<String> saves() { return new ArrayList<>(saved.keySet()); }
        @Override public WorldSnapshot load(String slot) { return saved.get(slot); }
        @Override public void save(String slot, WorldSnapshot s) { saved.put(slot, s); }
        @Override public void quit() { }
        @Override public boolean sound() { return sound; }
        @Override public void setSound(boolean on) { sound = on; }
    }

    private static final PixelArt ART = new PixelArt();
    private static final Icons ICONS = new Icons();

    /** Draws the game's picture as the window does: the world first, the interface on top. */
    public static BufferedImage screen(GameFlow flow) {
        int w = 1280, h = 720;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        if (flow.session() != null && flow.mode() != GameFlow.Mode.TITLE && flow.mode() != GameFlow.Mode.EDIT) {
            flow.session().director.snap(flow.session().world);
            new FrameComposer().draw(g, w, h, flow.session().scene(), flow.session().director.camera, ART);
        } else {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, w, h);
        }
        Ui.draw(g, w, h, flow, ICONS);
        g.dispose();
        return img;
    }

    private static void tap(GameFlow f, Button... b) {
        f.step(InputFrame.of(b));
        f.step(InputFrame.NONE);
    }

    private static void hold(GameFlow f, int n, Button... b) {
        for (int i = 0; i < n; i++) f.step(InputFrame.of(b));
        f.step(InputFrame.NONE);
    }

    @Test
    void everyScreen() {
        GameFlow f = new GameFlow(new MemoryHost(MiniLevel.def()));
        Golden.assertMatches("screen_title", screen(f));
        tap(f, Button.CONFIRM);
        hold(f, 8, Button.UP);
        tap(f, Button.USE);
        Golden.assertMatches("screen_play", screen(f));
        hold(f, 72, Button.RIGHT);
        tap(f, Button.USE);
        Golden.assertMatches("screen_reading", screen(f));
        tap(f, Button.USE);
        tap(f, Button.INVENTORY);
        Golden.assertMatches("screen_inventory", screen(f));
        tap(f, Button.INVENTORY);
        tap(f, Button.PAUSE);
        Golden.assertMatches("screen_pause", screen(f));
    }
}
