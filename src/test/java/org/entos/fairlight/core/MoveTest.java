package org.entos.fairlight.core;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.Wall;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.testkit.Harness;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Walking, jumping, landing, stepping up, climbing and falling. */
class MoveTest {
    private static WorldBuilder room() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.ROOM, 0, 0, 6, 6, 0, 4, 2.25);
        return b;
    }

    @Test
    void standsStillOnTheFloor() {
        WorldBuilder b = room();
        Body p = b.player(3, 3, 0);
        Harness h = new Harness(b.build());
        h.idle(60);
        assertEquals(0, p.z, 1e-9);
        assertTrue(p.grounded);
        assertEquals("flagstone", p.surface);
    }

    @Test
    void walksAtWalkSpeedAndStopsFlushAgainstTheWall() {
        WorldBuilder b = room();
        Body p = b.player(3, 3, 0);
        Harness h = new Harness(b.build());
        h.hold(60, Button.RIGHT);
        assertEquals(3 + 2.5, p.x, 1e-6);
        h.hold(120, Button.RIGHT);
        assertEquals(6 - Wall.T / 2 - 0.25, p.x, 1e-9, "the figure's edge should lie against the wall");
        assertEquals(3, p.y, 1e-9);
    }

    @Test
    void diagonalIsNotFaster() {
        WorldBuilder b = room();
        Body p = b.player(2, 2, 0);
        Harness h = new Harness(b.build());
        h.hold(30, Button.RIGHT, Button.DOWN);
        double d = Math.hypot(p.x - 2, p.y - 2);
        assertEquals(1.25, d, 1e-6);
    }

    @Test
    void jumpRisesAboutSixTenthsAndLandsAgain() {
        WorldBuilder b = room();
        Body p = b.player(3, 3, 0);
        Harness h = new Harness(b.build());
        h.idle(2);
        double peak = 0;
        h.step(org.entos.fairlight.core.sim.InputFrame.of(Button.JUMP));
        for (int i = 0; i < 90; i++) {
            h.idle(1);
            peak = Math.max(peak, p.z);
        }
        assertEquals(0.6, peak, 0.05);
        assertEquals(0, p.z, 1e-9, "the figure should have landed");
        assertTrue(p.grounded);
        assertEquals(1, h.count(GameEvent.Jumped.class));
        assertEquals(1, h.count(GameEvent.Landed.class));
        // and it should be able to walk again after landing
        h.hold(30, Button.LEFT);
        assertTrue(p.x < 2.9);
    }

    @Test
    void holdingJumpDoesNotJumpAgain() {
        WorldBuilder b = room();
        b.player(3, 3, 0);
        Harness h = new Harness(b.build());
        h.hold(200, Button.JUMP);
        assertEquals(1, h.count(GameEvent.Jumped.class));
    }

    @Test
    void stepsUpAQuarterButNotMore() {
        WorldBuilder b = room();
        Body p = b.player(1, 3, 0);
        b.fixture("step", 3, 3, 0, 1, 1, 0.25);
        b.fixture("block", 5, 3, 0, 1, 1, 0.5);
        Harness h = new Harness(b.build());
        h.hold(48, Button.RIGHT);
        assertEquals(0.25, p.z, 1e-9, "should have stepped up onto the step");
        h.hold(120, Button.RIGHT);
        assertEquals(0, p.z, 1e-9, "should have walked down off the step");
        assertEquals(4.5 - 0.25, p.x, 1e-9, "should stand against the block that is too high");
        assertEquals(0, h.count(GameEvent.Landed.class), "a quarter step down is no landing");
    }

    @Test
    void walksUpAndDownAStair() {
        WorldBuilder b = room();
        Body p = b.player(0.75, 3, 0);
        b.stairs(1.5, 3, 0, 1, 0, 6, 0.5, 1.0);
        Harness h = new Harness(b.build());
        h.hold(84, Button.RIGHT);
        assertEquals(1.5, p.z, 1e-9, "six steps of a quarter each");
        h.hold(200, Button.LEFT);
        assertEquals(0, p.z, 1e-9);
    }

    @Test
    void climbsOntoABoxOneHigh() {
        WorldBuilder b = room();
        Body p = b.player(2, 3, 0);
        b.fixture("crate", 3.5, 3, 0, 1, 1, 1.0);
        Harness h = new Harness(b.build());
        h.hold(60, Button.RIGHT);
        assertEquals(3 - 0.25, p.x, 1e-9);
        h.tap(Button.JUMP, Button.RIGHT);
        h.idle(40);
        assertEquals(1.0, p.z, 1e-9);
        assertTrue(p.x > 3.0, "should stand on top of the crate");
        assertEquals(1, h.count(GameEvent.Climbed.class));
        assertEquals(0, h.count(GameEvent.Jumped.class));
    }

    @Test
    void doesNotClimbWhatIsTooHigh() {
        WorldBuilder b = room();
        Body p = b.player(2, 3, 0);
        b.fixture("crate", 3.5, 3, 0, 1, 1, 1.3);
        Harness h = new Harness(b.build());
        h.hold(60, Button.RIGHT);
        h.tap(Button.JUMP, Button.RIGHT);
        h.hold(60, Button.RIGHT);
        assertEquals(0, p.z, 1e-9);
        assertEquals(0, h.count(GameEvent.Climbed.class));
        assertEquals(1, h.count(GameEvent.Jumped.class));
    }

    @Test
    void fallDamageFollowsTheTable() {
        assertEquals(0, damageAfterFallFrom(1.0));
        assertEquals(1, damageAfterFallFrom(1.25));
        assertEquals(3, damageAfterFallFrom(1.75));
        assertEquals(6, damageAfterFallFrom(2.5));
    }

    private static int damageAfterFallFrom(double height) {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.ROOM, 0, 0, 6, 6, 0, 8, 2.25);
        Body p = b.player(2, 3, height);
        b.fixture("ledge", 2, 3, 0, 1, 1, height);
        Harness h = new Harness(b.build());
        h.idle(5);
        assertEquals(height, p.z, 1e-9);
        h.hold(120, Button.RIGHT);
        assertEquals(0, p.z, 1e-9);
        return 20 - p.actor.health;
    }

    @Test
    void aBoxFallsAndRestsOnAnother() {
        WorldBuilder b = room();
        Body lower = b.solid("crate", 3, 3, 0, 1, 1, 0.5, 40);
        Body upper = b.solid("crate", 3, 3, 2, 1, 1, 0.5, 40);
        Harness h = new Harness(b.build());
        h.idle(120);
        assertEquals(0.5, upper.z, 1e-9);
        assertEquals(lower.id, upper.supportId);
    }
}
