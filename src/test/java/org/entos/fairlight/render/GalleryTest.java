package org.entos.fairlight.render;

import org.entos.fairlight.art.Icons;
import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.DaySettings;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.WeatherSettings;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.MoveResolver;
import org.entos.fairlight.game.Session;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Writes pictures of every space, thing and screen to target/gallery, to look through without playing. */
public class GalleryTest {
    static final PixelArt ART = new PixelArt();

    /** Puts the player on a free spot in the space, as close to the middle as possible. */
    public static boolean placePlayer(World w, Space s) {
        Body p = w.player();
        MoveResolver mover = new MoveResolver(w);
        double cx = (s.minX + s.maxX) / 2, cy = (s.minY + s.maxY) / 2;
        double best = Double.MAX_VALUE, bx = 0, by = 0;
        for (double x = s.minX + 0.5; x <= s.maxX - 0.5; x += 0.25) {
            for (double y = s.minY + 0.5; y <= s.maxY - 0.5; y += 0.25) {
                Bounds3D box = Bounds3D.ofCentre(x, y, s.floorZ, p.sx, p.sy, p.sz);
                if (!mover.free(p, box)) continue;
                if (mover.sweep(p, box, org.entos.fairlight.core.geom.Axis.Z, -0.05, null).box == null) continue;
                double d = Math.hypot(x - cx, y - cy);
                if (d < best) { best = d; bx = x; by = y; }
            }
        }
        if (best == Double.MAX_VALUE) return false;
        p.x = bx;
        p.y = by;
        p.z = s.floorZ;
        p.spaceId = s.id;
        p.grounded = true;
        return true;
    }

    /** A space as the window shows it, at a given hour, with or without weather. */
    public static BufferedImage space(String id, double hour, boolean weather) {
        World w = WorldFactory.build(BaseLevel.def());
        assertTrue(placePlayer(w, w.spaces.get(id)), "no free spot in " + id);
        w.day = DaySettings.fixed(hour);
        if (!weather) w.weather = WeatherSettings.CLEAR;
        w.tick = 600;
        Session s = new Session(w);
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        new FrameComposer().draw(g, 1280, 720, s.scene(), s.director.camera, ART);
        g.dispose();
        return img;
    }

    @Test
    void everySpaceAtNoonDuskAndNight() throws Exception {
        Path dir = Path.of("target/gallery");
        Files.createDirectories(dir);
        for (String id : WorldFactory.build(BaseLevel.def()).spaces.keySet()) {
            for (int hour : new int[] { 12, 19, 1 }) {
                ImageIO.write(space(id, hour, false), "png", dir.resolve(String.format("space_%s_%02d.png", id, hour)).toFile());
            }
        }
        ImageIO.write(space("C", 14, true), "png", dir.resolve("weather_C.png").toFile());
        ImageIO.write(space("F2", 6, true), "png", dir.resolve("weather_F2.png").toFile());
    }

    /** All things and figures on one sheet, and the game's screens. */
    @Test
    void thingsAndScreens() throws Exception {
        Path dir = Path.of("target/gallery");
        Files.createDirectories(dir);
        java.util.List<String> kinds = new java.util.ArrayList<>(java.util.List.of("player"));
        kinds.addAll(org.entos.fairlight.core.def.Catalog.enemies().keySet());
        kinds.addAll(org.entos.fairlight.core.def.Catalog.things().keySet());
        int cols = 8, cell = 150, rows = (kinds.size() + cols - 1) / cols;
        BufferedImage sheet = new BufferedImage(cols * cell, rows * cell, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x2a2a34));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        org.entos.fairlight.core.level.WorldBuilder b = new org.entos.fairlight.core.level.WorldBuilder();
        Icons icons = new Icons();
        for (int i = 0; i < kinds.size(); i++) {
            String kind = kinds.get(i);
            Body body = "player".equals(kind) ? b.player(0, 0, 0)
                : org.entos.fairlight.core.def.Catalog.enemy(kind) != null ? b.enemy(kind, 0, 0, 0) : b.thing(kind, 0, 0, 0);
            int cx = i % cols * cell + cell / 2, cy = i / cols * cell + cell / 2 - 10;
            BufferedImage img = icons.apply(body);
            int k = Math.max(1, Math.min(5, 110 / Math.max(img.getWidth(), img.getHeight())));
            g.drawImage(img, cx - img.getWidth() * k / 2, cy - img.getHeight() * k / 2, img.getWidth() * k, img.getHeight() * k, null);
            BitmapFont.drawCentred(g, org.entos.fairlight.core.def.Catalog.label(kind), cx, i / cols * cell + cell - 28, 1, Color.WHITE);
            BitmapFont.drawCentred(g, org.entos.fairlight.render.ui.Ui.num(body.massKg) + " kg", cx, i / cols * cell + cell - 18, 1,
                new Color(0xa0a0a0));
        }
        g.dispose();
        ImageIO.write(sheet, "png", dir.resolve("things.png").toFile());

        org.entos.fairlight.game.GameFlow f = new org.entos.fairlight.game.GameFlow(new ScreensTest.MemoryHost(BaseLevel.def()));
        ImageIO.write(ScreensTest.screen(f), "png", dir.resolve("screen_title.png").toFile());
        f.step(org.entos.fairlight.core.sim.InputFrame.of(org.entos.fairlight.core.sim.Button.CONFIRM));
        f.step(org.entos.fairlight.core.sim.InputFrame.NONE);
        ImageIO.write(ScreensTest.screen(f), "png", dir.resolve("screen_play.png").toFile());
        f.step(org.entos.fairlight.core.sim.InputFrame.of(org.entos.fairlight.core.sim.Button.INVENTORY));
        f.step(org.entos.fairlight.core.sim.InputFrame.NONE);
        ImageIO.write(ScreensTest.screen(f), "png", dir.resolve("screen_inventory.png").toFile());
        assertTrue(Files.size(dir.resolve("things.png")) > 5000);
    }
}
