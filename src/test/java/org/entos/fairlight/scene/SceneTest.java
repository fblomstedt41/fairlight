package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.testkit.Fixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SceneTest {
    @Test
    void projectionRoundTrips() {
        double px = Projection.sx(3.25, 7.5), py = Projection.sy(3.25, 7.5, 1.5);
        assertEquals(3.25, Projection.worldX(px, py, 1.5), 1e-9);
        assertEquals(7.5, Projection.worldY(px, py, 1.5), 1e-9);
        // the direction (2, 2, 1) points straight at the viewer
        assertEquals(px, Projection.sx(5.25, 9.5), 1e-9);
        assertEquals(py, Projection.sy(5.25, 9.5, 2.5), 1e-9);
    }

    @Test
    void theSameWallIsNearFromOneSideAndFarFromTheOther() {
        WorldBuilder b = Fixtures.threeSpaces();
        World w = b.build();
        Space r = w.spaces.get("R"), c = w.spaces.get("C"), u = w.spaces.get("U");
        assertEquals(WallPresentation.NEAR, WallPresentation.of(b.findWall("R.E"), r));
        assertEquals(WallPresentation.FAR, WallPresentation.of(b.findWall("R.E"), c));
        assertEquals(WallPresentation.FAR, WallPresentation.of(b.findWall("R.N"), r));
        assertEquals(WallPresentation.NONE, WallPresentation.of(b.findWall("U.N"), r), "the upper floor's wall is not the room's");
        assertEquals(WallPresentation.FAR, WallPresentation.of(b.findWall("U.E"), c), "from the yard the house shows two storeys");
        assertEquals(WallPresentation.NEAR, WallPresentation.of(b.findWall("U.E"), u));
    }

    @Test
    void nearWallsBecomePlinthAndFrame() {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(3, 5, 0);
        Scene s = SceneBuilder.build(b.build(), "R", false);
        assertEquals(0, s.unresolvedCycles);
        assertTrue(s.glimpses.isEmpty(), "the room's back walls have no openings");
        assertEquals(3, s.items.stream().filter(i -> i.kind() == DrawItem.Kind.FRAME).count(), "two posts and a lintel");
        double maxNear = s.items.stream().filter(i -> i.kind() == DrawItem.Kind.PLINTH)
            .mapToDouble(i -> i.box().sizeZ()).max().orElseThrow();
        assertEquals(SceneBuilder.PLINTH, maxNear, 1e-9);
        // no full wall piece on the front edges
        for (DrawItem i : s.items) {
            if (i.kind() == DrawItem.Kind.WALL) {
                assertTrue(i.box().centreX() < 0.2 || i.box().centreY() < 2.2, "full wall on a front edge: " + i.box());
            }
        }
    }

    @Test
    void yardShowsGlimpsesThroughDoorAndWindow() {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(8, 5, 0);
        Scene s = SceneBuilder.build(b.build(), "C", false);
        assertEquals(0, s.unresolvedCycles);
        assertEquals(List.of("R", "U"), s.glimpses.stream().map(g -> g.spaceId).sorted().toList());
        Scene.Glimpse door = s.glimpses.stream().filter(g -> g.spaceId.equals("R")).findFirst().orElseThrow();
        assertFalse(door.floors.isEmpty());
        assertTrue(door.items.stream().anyMatch(i -> "crate".equals(i.sprite())));
        assertTrue(door.items.stream().noneMatch(i -> i.kind() == DrawItem.Kind.PLINTH), "the neighbour's front walls are not drawn");
    }

    @Test
    void aBodyIsDrawnOnceEvenWhenItStandsInADoorway() {
        WorldBuilder b = Fixtures.threeSpaces();
        Body p = b.player(5.0, 4.5, 0);
        World w = b.build();
        for (String space : List.of("R", "C")) {
            p.spaceId = space;
            Scene s = SceneBuilder.build(w, space, false);
            long main = s.items.stream().filter(i -> i.bodyId() == p.id).count();
            long inGlimpse = s.glimpses.stream().flatMap(g -> g.items.stream()).filter(i -> i.bodyId() == p.id).count();
            assertEquals(1, main + inGlimpse, "in " + space);
        }
    }

    @Test
    void pairRuleOrdersBoxesOfVeryDifferentSize() {
        Bounds3D dragon = new Bounds3D(8, 4, 0, 13, 6, 2);
        Bounds3D behind = Bounds3D.ofCentre(10, 3.5, 0, 0.5, 0.5, 1);
        Bounds3D front = Bounds3D.ofCentre(10, 6.5, 0, 0.5, 0.5, 1);
        Bounds3D left = Bounds3D.ofCentre(7.5, 5, 0, 0.5, 0.5, 1);
        Bounds3D right = Bounds3D.ofCentre(13.5, 5, 0, 0.5, 0.5, 1);
        Bounds3D onTop = Bounds3D.ofCentre(10, 5, 2, 0.5, 0.5, 1);
        assertEquals(-1, DepthSorter.compare(behind, dragon));
        assertEquals(1, DepthSorter.compare(front, dragon));
        assertEquals(-1, DepthSorter.compare(left, dragon));
        assertEquals(1, DepthSorter.compare(right, dragon));
        assertEquals(1, DepthSorter.compare(onTop, dragon));
        assertEquals(0, DepthSorter.compare(Bounds3D.ofCentre(0, 20, 0, 1, 1, 1), dragon), "does not overlap on screen");
    }

    @Test
    void sortingAroundALargeBoxNeverLeavesACycle() {
        for (double px = 6; px <= 14; px += 0.5) {
            for (double py = 1; py <= 9; py += 0.5) {
                if (px > 7.6 && px < 13.4 && py > 3.6 && py < 6.4) continue;
                WorldBuilder b = Fixtures.threeSpaces();
                b.fixture("dragon", 10.5, 5, 0, 5, 2, 2);
                Body p = b.player(px, py, 0);
                Scene s = SceneBuilder.build(b.build(), "C", false);
                assertEquals(0, s.unresolvedCycles, "at " + px + ", " + py);
                // every pair that overlaps on screen is in the right order
                for (int i = 0; i < s.items.size(); i++) {
                    for (int j = i + 1; j < s.items.size(); j++) {
                        Bounds3D a = s.items.get(i).box(), c = s.items.get(j).box();
                        if (!a.intersects(c, 1e-6)) {
                            assertTrue(DepthSorter.compare(a, c) <= 0, "wrong order at " + px + ", " + py + ": " + a + " before " + c);
                        }
                    }
                }
                assertNotNull(p);
            }
        }
    }
}
