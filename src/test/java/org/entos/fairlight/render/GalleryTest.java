package org.entos.fairlight.render;

import org.entos.fairlight.art.BoxPainter;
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
    public static ItemPainter painter = new BoxPainter();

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
}
