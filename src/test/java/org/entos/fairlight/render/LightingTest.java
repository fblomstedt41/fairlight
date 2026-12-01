package org.entos.fairlight.render;

import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.DaySettings;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.WeatherSettings;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.save.WorldSnapshot;
import org.entos.fairlight.core.sim.Los;
import org.entos.fairlight.game.Session;
import org.entos.fairlight.scene.Projection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/** Light and shadow: the player can always be seen, lights light, light stays in its space, shadows land right. */
class LightingTest {
    @AfterEach
    void restore() { Bands.setThreads(1); }

    private record Frame(int ox, int oy, int w, int h, int[] color, int[] aux) {
        int at(double x, double y, double z) {
            int tx = (int) Math.floor(Projection.sx(x, y) / 2) - ox, ty = (int) Math.floor(Projection.sy(x, y, z) / 2) - oy;
            return tx < 0 || ty < 0 || tx >= w || ty >= h ? -1 : ty * w + tx;
        }
    }

    private static Frame render(World w) { return render(w, true); }

    private static Frame render(World w, boolean post) {
        Session s = new Session(w);
        FrameComposer c = new FrameComposer();
        c.post = post;
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        c.draw(g, 1280, 720, s.scene(), s.director.camera, new PixelArt());
        g.dispose();
        int n = c.texelW * c.texelH;
        return new Frame(c.originX, c.originY, c.texelW, c.texelH, Arrays.copyOf(c.colors(), n), Arrays.copyOf(c.aux(), n));
    }

    private static double lum(int c) { return (0.3 * (c >> 16 & 255) + 0.59 * (c >> 8 & 255) + 0.11 * (c & 255)) / 255; }

    /**
     * In every space at midnight under full cloud, the player is bright enough, and her outline stands out:
     * most pixels on the edge of her figure differ clearly in colour from the pixel just outside.
     */
    @Test
    void thePlayerCanBeSeenInEverySpaceAtMidnightUnderCloud() {
        for (String id : WorldFactory.build(BaseLevel.def()).spaces.keySet()) {
            World w = WorldFactory.build(BaseLevel.def());
            placeInTheOpen(w, w.spaces.get(id));
            w.day = DaySettings.fixed(1);
            w.weather = new WeatherSettings(7, 0, 1);
            Frame f = render(w);
            double sum = 0;
            int n = 0, edges = 0, distinct = 0;
            for (int y = 1; y < f.h - 1; y++) {
                for (int x = 1; x < f.w - 1; x++) {
                    int i = y * f.w + x;
                    if ((f.aux[i] & TexelRaster.PLAYER) == 0) continue;
                    sum += lum(f.color[i]);
                    n++;
                    for (int j : new int[] { i - 1, i + 1, i - f.w, i + f.w }) {
                        if ((f.aux[j] & TexelRaster.PLAYER) != 0) continue;
                        edges++;
                        if (distance(f.color[i], f.color[j]) >= 28) distinct++;
                    }
                }
            }
            assertTrue(n > 100, "the player should be in view in " + id + ": " + n);
            double mean = sum / n, share = distinct / (double) Math.max(1, edges);
            assertTrue(mean >= 0.11, String.format("player too dark in %s: %.3f", id, mean));
            assertTrue(share >= 0.5, String.format("the player's outline blends in, in %s: %.0f %% of edge pixels stand out", id, share * 100));
        }
    }

    /**
     * The burnt forest and the ash field at midnight under full cloud: the ground is light enough to see what lies
     * on it, and varied enough that its cracks, ash and pits can be told apart.
     */
    @Test
    void theBurntGroundCanBeReadAtMidnight() {
        for (String id : new String[] { "F4", "FD" }) {
            World w = WorldFactory.build(BaseLevel.def());
            placeInTheOpen(w, w.spaces.get(id));
            w.day = DaySettings.fixed(1);
            w.weather = new WeatherSettings(7, 0, 1);
            Frame f = render(w, false);
            double sum = 0, sq = 0;
            int n = 0;
            for (int i = 0; i < f.aux.length; i++) {
                int a = f.aux[i];
                if (a == 0 || TexelRaster.slot(a) != 0 || TexelRaster.face(a) != TexelRaster.TOP || Math.abs(TexelRaster.unpackZ(a)) > 0.04) continue;
                double l = lum(f.color[i]);
                sum += l;
                sq += l * l;
                n++;
            }
            double mean = sum / n, spread = Math.sqrt(Math.max(0, sq / n - mean * mean));
            System.out.printf("ground in %s at midnight: mean %.3f, spread %.3f over %d pixels%n", id, mean, spread, n);
            assertTrue(n > 5000, "the ground should be in view in " + id);
            assertTrue(mean >= 0.09, String.format("the ground in %s is too dark at midnight: %.3f", id, mean));
            assertTrue(spread >= 0.025, String.format("the ground in %s is too even to read: %.3f", id, spread));
        }
    }

    /** Puts the player on the free floor spot farthest from other things, so nothing stands in front of her. */
    private static void placeInTheOpen(World w, org.entos.fairlight.core.model.Space s) {
        Body p = w.player();
        org.entos.fairlight.core.sim.MoveResolver mover = new org.entos.fairlight.core.sim.MoveResolver(w);
        double best = -1, bx = 0, by = 0;
        for (double x = s.minX + 0.6; x <= s.maxX - 0.6; x += 0.25) {
            for (double y = s.minY + 0.6; y <= s.maxY - 0.6; y += 0.25) {
                var box = org.entos.fairlight.core.geom.Bounds3D.ofCentre(x, y, s.floorZ, p.sx, p.sy, p.sz);
                if (!mover.free(p, box) || mover.sweep(p, box, org.entos.fairlight.core.geom.Axis.Z, -0.05, null).box == null) continue;
                double near = Math.min(Math.min(x - s.minX, y - s.minY), Math.min(s.maxX - x, s.maxY - y)) - 0.5;
                for (Body o : w.bodies.values()) {
                    if (o == p || !o.present() || "step".equals(o.kind) || "plate".equals(o.kind)) continue;
                    if (Math.abs(o.z - s.floorZ) > 2) continue;
                    near = Math.min(near, Math.hypot(o.x - x, o.y - y) - Math.max(o.sx, o.sy) / 2);
                }
                if (near > best) { best = near; bx = x; by = y; }
            }
        }
        assertTrue(best >= 0, "no open spot in " + s.id);
        p.x = bx;
        p.y = by;
        p.z = s.floorZ;
        p.spaceId = s.id;
        p.grounded = true;
    }

    private static double distance(int a, int b) {
        return Math.sqrt(sq((a >> 16 & 255) - (b >> 16 & 255)) + sq((a >> 8 & 255) - (b >> 8 & 255)) + sq((a & 255) - (b & 255)));
    }

    private static void add(double[] acc, int c) {
        acc[0] += c >> 16 & 255;
        acc[1] += c >> 8 & 255;
        acc[2] += c & 255;
    }

    private static double sq(double v) { return v * v; }

    private static WorldBuilder darkRoom() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.ROOM, 0, 0, 8, 8, 0, 2.25, 2.25);
        b.player(7.2, 7.2, 0);
        return b;
    }

    @Test
    void aTorchLightsTheFloorAroundIt() {
        WorldBuilder b = darkRoom();
        Body torch = b.thing("torch", 3, 3, 0);
        World w = b.build();
        w.day = DaySettings.fixed(1);
        Frame lit = render(w);
        torch.alive = false;
        Frame dark = render(w);
        double[] ratio = new double[4];
        for (int d = 1; d <= 3; d++) {
            int i = lit.at(3 + d, 3, 0);
            assertTrue(i >= 0);
            ratio[d] = lum(lit.color[i]) / Math.max(1e-3, lum(dark.color[i]));
        }
        assertTrue(ratio[1] >= 2, "one unit from the torch the floor should be at least twice as bright: " + ratio[1]);
        assertTrue(ratio[1] > ratio[2] && ratio[2] > ratio[3], "the light should fall off: " + Arrays.toString(ratio));
    }

    @Test
    void lightDoesNotLeakIntoAGlimpse() {
        World w = WorldFactory.build(BaseLevel.def());
        assertTrue(GalleryTest.placePlayer(w, w.spaces.get("C")));
        w.day = DaySettings.fixed(1);
        w.weather = WeatherSettings.CLEAR;
        Frame with = render(w, false);
        for (Body b : w.bodies.values()) if ("brazier".equals(b.kind) && "C".equals(b.spaceId)) b.alive = false;
        Frame without = render(w, false);
        int glimpse = 0, changed = 0;
        for (int i = 0; i < with.aux.length; i++) {
            int slot = TexelRaster.slot(with.aux[i]);
            if (slot == 0 || slot == TexelRaster.SKY_SLOT) continue;
            glimpse++;
            if (with.color[i] != without.color[i]) changed++;
        }
        assertTrue(glimpse > 100, "the courtyard should show glimpses: " + glimpse);
        assertEquals(0, changed, "the courtyard's braziers must not light what is seen through openings");
    }

    @Test
    void aShadowOnATableStaysOnTheTable() {
        WorldBuilder b = darkRoom();
        b.thing("table", 3, 3, 0);
        b.thing("bread", 3, 3, 0.5);
        World w = b.build();
        w.day = DaySettings.fixed(12);
        Frame f = render(w);
        int onTop = 0;
        for (int i = 0; i < f.aux.length; i++) {
            int a = f.aux[i];
            if ((a >> TexelRaster.SHADOW_SHIFT & 15) == 0 || TexelRaster.face(a) != TexelRaster.TOP) continue;
            double z = TexelRaster.unpackZ(a);
            if (Math.abs(z - 0.5) > 0.05) continue;
            onTop++;
            double ax = 2.0 * (f.ox + i % f.w) + 1, ay = 2.0 * (f.oy + i / f.w) + 1;
            double x = Projection.worldX(ax, ay, z), y = Projection.worldY(ax, ay, z);
            assertTrue(x >= 2.25 - 0.01 && x <= 3.75 + 0.01 && y >= 2.5 - 0.01 && y <= 3.5 + 0.01, "shadow off the table at " + x + ", " + y);
        }
        assertTrue(onTop > 4, "the bread should throw a shadow on the table top: " + onTop);
    }

    @Test
    void theFireShadowCoversTheZoneTheRulesCallSafe() {
        WorldBuilder b = new WorldBuilder();
        b.room("F", SpaceKind.FIELD, 0, 0, 22, 16, 0, 6, 2.5);
        Body p = b.player(11, 13, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        b.thing("stoneblock", 11, 9.5, 0);
        World w = b.build();
        w.day = DaySettings.fixed(1);
        d.brain.state = Brain.State.FIRE;
        d.brain.phase = 1;
        d.brain.aimX = 11;
        d.brain.aimY = 14;
        Body head = w.bodies.get(d.brain.headId);
        head.z = 2;
        Frame f = render(w);
        int covered = 0, marked = 0;
        for (double x = 8; x <= 14; x += 0.25) {
            for (double y = 10.2; y <= 14.5; y += 0.25) {
                if (!Los.covered(w, head.x, head.y, d.z + 0.5, x, y, 0.5, 1.0, d, head)) continue;
                int i = f.at(x, y, 0);
                if (i < 0 || TexelRaster.face(f.aux[i]) != TexelRaster.TOP || Math.abs(TexelRaster.unpackZ(f.aux[i])) > 0.05) continue;
                covered++;
                if ((f.aux[i] & TexelRaster.FIRE_SHADOW) != 0) marked++;
            }
        }
        assertTrue(covered > 20, "the stone should protect some ground: " + covered);
        assertTrue(marked >= covered * 0.95, "fire shadow covers " + marked + " of " + covered + " safe points");
        assertNotNull(p);
    }

    @Test
    void savingAtDuskGivesTheSamePicture() {
        World a = WorldFactory.build(BaseLevel.def());
        a.day = new DaySettings(18.5, 72, Double.NaN);
        a.tick = 4321;
        assertTrue(GalleryTest.placePlayer(a, a.spaces.get("C")));
        Frame before = render(a);
        WorldSnapshot snap = WorldSnapshot.take(a, 0);
        World b = WorldFactory.build(BaseLevel.def());
        b.day = a.day;
        snap.applyTo(b);
        assertArrayEquals(before.color, render(b).color);
    }

    @Test
    void threadsDoNotChangeThePicture() {
        World w = WorldFactory.build(BaseLevel.def());
        assertTrue(GalleryTest.placePlayer(w, w.spaces.get("C")));
        w.day = DaySettings.fixed(20);
        Bands.setThreads(1);
        Frame one = render(w);
        Bands.setThreads(4);
        Frame four = render(w);
        assertArrayEquals(one.color, four.color);
    }
}
