package org.entos.fairlight.render;

import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.MoveResolver;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.testkit.Fixtures;
import org.entos.fairlight.testkit.Shots;
import org.junit.jupiter.api.Test;

import java.awt.Polygon;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/** Checks how the picture is built up using colour-coded images, without reference images. */
class StructureTest {
    /** Returns {the figure's pixels, covered by plinth, covered by frame, covered by full wall, highest plinth row above the feet}. */
    static int[] coverage(World w) {
        Shots.Shot shot = Shots.ids(w);
        Body p = w.player();
        Polygon sil = Iso.silhouette(p.bounds());
        BufferedImage img = shot.image();
        int total = 0, plinth = 0, frame = 0, wall = 0, plinthRows = 0;
        int feet = sil.getBounds().y + sil.getBounds().height;
        for (int ay = sil.getBounds().y; ay < feet; ay++) {
            for (int ax = sil.getBounds().x; ax < sil.getBounds().x + sil.getBounds().width; ax++) {
                if (!sil.contains(ax + 0.5, ay + 0.5)) continue;
                int ix = (int) shot.imgX(ax), iy = (int) shot.imgY(ay);
                if (ix < 0 || iy < 0 || ix >= img.getWidth() || iy >= img.getHeight()) continue;
                total++;
                DrawItem top = shot.ids().at(img.getRGB(ix, iy));
                if (top == null || top.bodyId() == p.id) continue;
                switch (top.kind()) {
                    case PLINTH -> { plinth++; plinthRows = Math.max(plinthRows, feet - ay); }
                    case FRAME, DOOR -> frame++;
                    case WALL -> wall++;
                    default -> { }
                }
            }
        }
        return new int[] { total, plinth, frame, wall, plinthRows };
    }

    @Test
    void theFigureIsNeverHiddenByANearWall() {
        for (String id : new String[] { "R", "C", "U" }) {
            WorldBuilder b0 = Fixtures.threeSpaces();
            Space s = b0.build().spaces.get(id);
            int checked = 0;
            for (double x = s.minX + 0.5; x <= s.maxX - 0.4; x += 0.5) {
                for (double y = s.minY + 0.5; y <= s.maxY - 0.4; y += 0.5) {
                    WorldBuilder b = Fixtures.threeSpaces();
                    Body p = b.player(x, y, s.floorZ);
                    World w = b.build();
                    p.spaceId = id;
                    if (!new MoveResolver(w).free(p, p.bounds()) || !p.grounded) continue;
                    int[] c = coverage(w);
                    String where = id + " at " + x + ", " + y;
                    assertTrue(c[0] > 500, "the figure is not visible in " + where);
                    assertEquals(0, c[3], "full wall in front of the figure in " + where);
                    assertTrue(c[4] <= 20, "the plinth reaches too high up the figure in " + where + ": " + c[4] + " rows");
                    assertTrue(c[2] <= c[0] * 0.35, "the door frame hides too much in " + where + ": " + c[2] + " of " + c[0]);
                    checked++;
                }
            }
            assertTrue(checked > 20, "too few positions tried in " + id);
        }
    }

    @Test
    void glimpsesStayInsideTheirOpenings() {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(8, 5, 0);
        Shots.Shot shot = Shots.ids(b.build());
        Area holes = new Area();
        for (Scene.Glimpse g : shot.scene().glimpses) {
            Area a = new Area(Iso.poly(g.front));
            a.intersect(new Area(Iso.poly(g.back)));
            holes.add(a);
        }
        BufferedImage img = shot.image();
        int dim = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (!shot.ids().dimAt(img.getRGB(x, y))) continue;
                dim++;
                double ax = (x + 0.5 - shot.imgX(0)) / shot.k(), ay = (y + 0.5 - shot.imgY(0)) / shot.k();
                assertTrue(holes.contains(ax, ay) || holes.intersects(ax - 1, ay - 1, 2, 2),
                    "glimpse outside its opening at " + x + ", " + y);
            }
        }
        assertTrue(dim > 100, "no glimpse showed at all: " + dim);
    }
}
