package org.entos.fairlight.render;

import org.entos.fairlight.art.BoxPainter;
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

/** Varje skärmläge som referensbild, ritat som fönstret ritar det. */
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

    /** Ritar spelets bild som fönstret gör: världen först, gränssnittet ovanpå. */
    public static BufferedImage screen(GameFlow flow, ItemPainter painter) {
        int w = 1280, h = 720;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        if (flow.session() != null && flow.mode() != GameFlow.Mode.TITLE && flow.mode() != GameFlow.Mode.EDIT) {
            flow.session().director.snap(flow.session().world);
            new FrameComposer().draw(g, w, h, flow.session().scene(), flow.session().director.camera, painter);
        } else {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, w, h);
        }
        Ui.draw(g, w, h, flow, painter);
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
        ItemPainter painter = new BoxPainter();
        GameFlow f = new GameFlow(new MemoryHost(MiniLevel.def()));
        Golden.assertMatches("screen_title", screen(f, painter));
        tap(f, Button.CONFIRM);
        // hämta svärd, bröd och rulle
        hold(f, 8, Button.UP);
        tap(f, Button.USE);
        Golden.assertMatches("screen_play", screen(f, painter));
        hold(f, 72, Button.RIGHT);
        tap(f, Button.USE);
        Golden.assertMatches("screen_reading", screen(f, painter));
        tap(f, Button.USE);
        tap(f, Button.INVENTORY);
        Golden.assertMatches("screen_inventory", screen(f, painter));
        tap(f, Button.INVENTORY);
        tap(f, Button.PAUSE);
        Golden.assertMatches("screen_pause", screen(f, painter));
        tap(f, Button.PAUSE);
        f.session().world.player().actor.health = 0;
        f.session().world.won = true;
        f.session().sim.step(InputFrame.NONE);
    }
}
