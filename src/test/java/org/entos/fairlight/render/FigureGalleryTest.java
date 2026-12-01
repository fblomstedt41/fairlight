package org.entos.fairlight.render;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.DepthSorter;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.EnvironmentBuilder;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** A sheet of every figure in its poses and directions, to look through without playing. */
public class FigureGalleryTest {
    private static final double[] SIZE_PLAYER = { 0.5, 0.5, 1.0 }, SIZE_GUARD = { 0.5, 0.5, 1.1 }, SIZE_CAPTAIN = { 0.6, 0.6, 1.25 },
        SIZE_HOUND = { 0.5, 0.5, 0.5 };

    private static double[] size(String kind) {
        return switch (kind) {
            case "guard" -> SIZE_GUARD;
            case "captain" -> SIZE_CAPTAIN;
            case "hound" -> SIZE_HOUND;
            default -> SIZE_PLAYER;
        };
    }

    /** Rows of figures: kind, then states, all facing south unless the state names a direction after '@'. */
    static final String[][] ROWS = {
        { "player", "idle:0", "idle:2", "walk:0", "walk:1", "walk:2", "walk:3", "walk:4", "walk:5", "walk:6", "walk:7" },
        { "player", "attack:0@E", "attack:1@E", "attack:2@E", "attack:3@E", "attack:4@E", "attack:5@E", "attack:6@E", "attack:7@E", "attack:8@E", "run:0", "run:4" },
        { "player", "hurt:0", "hurt:1", "hurt:3", "hurt:1:1", "land:0", "land:5", "land:8", "land:10", "jump:0", "jump:1", "jump:2" },
        { "player", "fall:0", "fall:1", "pick:1", "pick:3", "pick:5", "eat:1", "drink:2", "well:1", "well:4", "use:2", "pull:2@E" },
        { "player", "climb:0@E", "climb:1@E", "climb:2@E", "climb:3@E", "climb:4@E", "climb:5@E", "walk:2:1@E", "walk:6:1@E", "walk:2:2@E", "walk:2:3@E", "push:4@E" },
        { "player", "walk:2@N", "walk:2@NE", "walk:2@E", "walk:2@SE", "walk:2@S", "walk:2@SW", "walk:2@W", "walk:2@NW", "dead:0", "idle:0@N", "idle:0@W" },
        { "guard", "idle:0", "walk:0", "walk:4", "attack:0@E", "attack:2@E", "attack:3@E", "attack:4@E", "attack:6@E", "hurt:1", "stagger:0", "alert:0" },
        { "captain", "idle:0", "walk:1", "walk:5", "attack:1@E", "attack:3@E", "attack:4@E", "attack:5@E", "hurt:1:1", "stagger:0", "walk:2@E", "walk:2@NW" },
        { "hound", "idle:0", "idle:3", "run:0", "run:2", "run:4", "run:6", "attack:1", "attack:3", "attack:4", "hurt:1", "run:2@N" } };

    @Test
    void everyFigure() throws Exception {
        Scene s = new Scene();
        s.kind = "COURTYARD";
        s.outdoors = true;
        s.tick = 600;
        double cols = 12, rows = ROWS.length;
        s.bounds = new double[] { -24, -24, 56, 56, 0 };
        s.env = EnvironmentBuilder.daylight(600);
        s.floors.add(DrawItem.fixed(DrawItem.Kind.FLOOR, new Bounds3D(-24, -24, -0.1, 56, 56, 0), "flagstone"));
        List<DrawItem> items = new ArrayList<>();
        for (int r = 0; r < ROWS.length; r++) {
            for (int c = 1; c < ROWS[r].length; c++) {
                String st = ROWS[r][c];
                Dir8 face = Dir8.S;
                int at = st.indexOf('@');
                if (at > 0) {
                    face = Dir8.valueOf(st.substring(at + 1));
                    st = st.substring(0, at);
                }
                double[] sz = size(ROWS[r][0]);
                // a grid on the screen: columns across, rows down
                double across = c * 2.1, down = r * 6.2;
                double x = (across + down) / 2, y = (down - across) / 2;
                int flags = "player".equals(ROWS[r][0]) ? DrawItem.PLAYER | DrawItem.SWORD : 0;
                items.add(new DrawItem(DrawItem.Kind.BODY, Bounds3D.ofCentre(x, y, 0, sz[0], sz[1], sz[2]), ROWS[r][0], 100 + r * 20 + c, face,
                    st, 600, flags));
            }
        }
        s.items.addAll(DepthSorter.sort(items).order());
        Camera cam = new Camera();
        cam.zoom = 1.0;
        double ma = 6.5 * 2.1, md = (ROWS.length - 1) / 2.0 * 6.2 + 0.4, mx = (ma + md) / 2, my = (md - ma) / 2;
        cam.cx = Projection.sx(mx, my);
        cam.cy = Projection.sy(mx, my, 0.5);
        int height = 300 * ROWS.length;
        BufferedImage img = new BufferedImage(1800, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        new FrameComposer().draw(g, 1800, height, s, cam, GalleryTest.ART);
        g.dispose();
        Path dir = Path.of("target/gallery");
        Files.createDirectories(dir);
        ImageIO.write(img, "png", dir.resolve("figures.png").toFile());
        assertTrue(Files.size(dir.resolve("figures.png")) > 5000);
    }
}
