package org.entos.fairlight.render;

import org.entos.fairlight.art.ArtPainter;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.MoveResolver;
import org.entos.fairlight.testkit.Shots;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Skriver en bild av varje utrymme till target/gallery, så att hela kartan går att bläddra igenom. */
public class GalleryTest {
    public static ItemPainter painter = new ArtPainter();

    /** Ställer spelaren på en fri plats i utrymmet, så nära mitten som möjligt. */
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

    @Test
    void everySpaceOfTheBaseLevel() throws Exception {
        Path dir = Path.of("target/gallery");
        Files.createDirectories(dir);
        for (String id : WorldFactory.build(BaseLevel.def()).spaces.keySet()) {
            World w = WorldFactory.build(BaseLevel.def());
            Space s = w.spaces.get(id);
            assertTrue(placePlayer(w, s), "ingen fri plats i " + id);
            Shots.Shot shot = Shots.of(w, painter, 2);
            assertEquals(0, shot.scene().unresolvedCycles, "ringar i djupordningen i " + id);
            ImageIO.write(shot.image(), "png", dir.resolve("space_" + id + ".png").toFile());
        }
    }

    /** Alla saker och figurer på ett ark, och spelets skärmlägen. */
    @Test
    void thingsAndScreens() throws Exception {
        Path dir = Path.of("target/gallery");
        Files.createDirectories(dir);
        java.util.List<String> kinds = new java.util.ArrayList<>(java.util.List.of("player"));
        kinds.addAll(org.entos.fairlight.core.def.Catalog.enemies().keySet());
        kinds.addAll(org.entos.fairlight.core.def.Catalog.things().keySet());
        int cols = 8, cell = 150, rows = (kinds.size() + cols - 1) / cols;
        java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(cols * cell, rows * cell, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = sheet.createGraphics();
        g.setColor(new java.awt.Color(0x2a2a34));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        org.entos.fairlight.core.level.WorldBuilder b = new org.entos.fairlight.core.level.WorldBuilder();
        for (int i = 0; i < kinds.size(); i++) {
            String kind = kinds.get(i);
            Body body = "player".equals(kind) ? b.player(0, 0, 0)
                : org.entos.fairlight.core.def.Catalog.enemy(kind) != null ? b.enemy(kind, 0, 0, 0) : b.thing(kind, 0, 0, 0);
            int cx = i % cols * cell + cell / 2, cy = i / cols * cell + cell - 44;
            org.entos.fairlight.render.ui.Ui.icon(g, painter, body, cx, cy);
            BitmapFont.drawCentred(g, org.entos.fairlight.core.def.Catalog.label(kind), cx, cy + 22, 1, java.awt.Color.WHITE);
            BitmapFont.drawCentred(g, org.entos.fairlight.render.ui.Ui.num(body.massKg) + " kg", cx, cy + 32, 1, new java.awt.Color(0xa0a0a0));
        }
        g.dispose();
        ImageIO.write(sheet, "png", dir.resolve("saker.png").toFile());

        org.entos.fairlight.game.GameFlow f = new org.entos.fairlight.game.GameFlow(new ScreensTest.MemoryHost(BaseLevel.def()));
        ImageIO.write(ScreensTest.screen(f, painter), "png", dir.resolve("skarm_titel.png").toFile());
        f.step(org.entos.fairlight.core.sim.InputFrame.of(org.entos.fairlight.core.sim.Button.CONFIRM));
        f.step(org.entos.fairlight.core.sim.InputFrame.NONE);
        ImageIO.write(ScreensTest.screen(f, painter), "png", dir.resolve("skarm_spel.png").toFile());
        f.step(org.entos.fairlight.core.sim.InputFrame.of(org.entos.fairlight.core.sim.Button.INVENTORY));
        f.step(org.entos.fairlight.core.sim.InputFrame.NONE);
        ImageIO.write(ScreensTest.screen(f, painter), "png", dir.resolve("skarm_inventory.png").toFile());
        f.step(org.entos.fairlight.core.sim.InputFrame.of(org.entos.fairlight.core.sim.Button.INVENTORY));
        f.step(org.entos.fairlight.core.sim.InputFrame.of(org.entos.fairlight.core.sim.Button.PAUSE));
        f.step(org.entos.fairlight.core.sim.InputFrame.NONE);
        ImageIO.write(ScreensTest.screen(f, painter), "png", dir.resolve("skarm_paus.png").toFile());
        assertTrue(Files.size(dir.resolve("saker.png")) > 5000);
    }

    /** Varje utrymme som spelet visar det i fönstret: pixelram och förstoring. */
    @Test
    void everySpaceAsTheWindowShowsIt() throws Exception {
        Path dir = Path.of("target/gallery");
        Files.createDirectories(dir);
        for (String id : WorldFactory.build(BaseLevel.def()).spaces.keySet()) {
            World w = WorldFactory.build(BaseLevel.def());
            assertTrue(placePlayer(w, w.spaces.get(id)));
            org.entos.fairlight.game.Session s = new org.entos.fairlight.game.Session(w);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(1280, 720, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = img.createGraphics();
            new org.entos.fairlight.render.FrameComposer().draw(g, 1280, 720, s.scene(), s.director.camera, painter);
            g.dispose();
            ImageIO.write(img, "png", dir.resolve("pixel_" + id + ".png").toFile());
        }
    }
}
