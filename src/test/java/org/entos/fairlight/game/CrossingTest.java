package org.entos.fairlight.game;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.core.sim.Invariants;
import org.entos.fairlight.testkit.Fixtures;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Changing space and the camera's glide. */
class CrossingTest {
    private static List<GameEvent> run(Session s, int ticks, Button... buttons) {
        List<GameEvent> out = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            out.addAll(s.step(InputFrame.of(buttons)).events());
            assertEquals(List.of(), Invariants.check(s.world, s.sim.rules));
        }
        return out;
    }

    private static long changes(List<GameEvent> events) {
        return events.stream().filter(e -> e instanceof GameEvent.SpaceChanged).count();
    }

    @Test
    void walkingThroughTheDoorChangesSpaceOnce() {
        WorldBuilder b = Fixtures.threeSpaces();
        Body p = b.player(3.5, 4.5, 0);
        Session s = new Session(b.build());
        List<GameEvent> ev = run(s, 150, Button.RIGHT);
        assertEquals(1, changes(ev));
        assertEquals("C", p.spaceId);
        assertTrue(p.x > 8, "the figure should have walked straight through the door without being moved: " + p.x);
        assertEquals(4.5, p.y, 1e-9);
    }

    @Test
    void standingOnTheThresholdDoesNotFlicker() {
        WorldBuilder b = Fixtures.threeSpaces();
        Body p = b.player(4.9, 4.5, 0);
        Session s = new Session(b.build());
        List<GameEvent> ev = new ArrayList<>();
        // rock back and forth over the edge at x = 5, within the margin
        for (int i = 0; i < 20; i++) {
            ev.addAll(run(s, 4, Button.RIGHT));
            ev.addAll(run(s, 4, Button.LEFT));
        }
        ev.addAll(run(s, 120));
        assertEquals(0, changes(ev), "the figure never left the margin");
        assertEquals("R", p.spaceId);
    }

    @Test
    void cameraGlidesInsteadOfCutting() {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(4.4, 4.5, 0);
        Session s = new Session(b.build());
        double x0 = s.director.camera.cx, y0 = s.director.camera.cy, z0 = s.director.camera.zoom;
        double biggest = 0;
        boolean changed = false;
        double atChange = 0;
        for (int i = 0; i < 240; i++) {
            double bx = s.director.camera.cx, by = s.director.camera.cy;
            boolean ch = changes(s.step(InputFrame.of(Button.RIGHT)).events()) > 0;
            double jump = Math.hypot(s.director.camera.cx - bx, s.director.camera.cy - by);
            if (ch) { changed = true; atChange = jump; }
            biggest = Math.max(biggest, jump);
        }
        double[] t = s.director.target(s.world);
        double total = Math.hypot(t[0] - x0, t[1] - y0);
        assertTrue(changed);
        assertTrue(total > 100, "the camera should have moved a good way: " + total);
        assertTrue(biggest < total * 0.15, "the camera jumped " + biggest + " of " + total + " pixels in one step");
        assertTrue(atChange < total * 0.15);
        assertEquals(t[0], s.director.camera.cx, 0.5);
        assertEquals(t[1], s.director.camera.cy, 0.5);
        assertEquals(0.75, s.director.camera.zoom, 1e-6, "the yard is shown zoomed out");
        assertEquals(1.0, z0, 1e-6, "the room is shown at full size");
    }

    @Test
    void stairsLeadToTheUpperFloorAndBack() {
        WorldBuilder b = Fixtures.threeSpaces();
        Body p = b.player(0.7, 2.625, 0);
        Session s = new Session(b.build());
        double cy0 = s.director.camera.cy;
        List<GameEvent> ev = run(s, 110, Button.RIGHT);
        assertEquals(2.5, p.z, 1e-9, "up on the top step");
        ev.addAll(run(s, 40, Button.DOWN));
        ev.addAll(run(s, 60));
        assertEquals("U", p.spaceId);
        assertEquals(1, changes(ev));
        assertTrue(s.director.camera.cy < cy0 - 100, "the camera should have glided upwards");
        // down again
        ev.clear();
        ev.addAll(run(s, 40, Button.UP));
        ev.addAll(run(s, 120, Button.LEFT));
        ev.addAll(run(s, 30));
        assertEquals("R", p.spaceId);
        assertEquals(0, p.z, 1e-9);
        assertEquals(20, p.actor.health, "the stair should cause no fall damage");
    }
}
