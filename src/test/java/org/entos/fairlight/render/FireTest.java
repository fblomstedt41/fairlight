package org.entos.fairlight.render;

import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.Los;
import org.entos.fairlight.scene.FireGeometry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The fire stops where the rules say it stops. */
class FireTest {
    @Test
    void whatStopsTheFlamesIsWhatProtectsTheRules() {
        WorldBuilder b = new WorldBuilder();
        b.room("F", SpaceKind.FIELD, 0, 0, 22, 16, 0, 6, 2.5);
        b.player(3, 14, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        b.thing("stoneblock", 11, 10, 0);
        b.thing("menhir", 14, 9.5, 0);
        b.thing("crate", 8, 10, 0);
        b.thing("barrel", 9, 12, 0);
        World w = b.build();
        Body head = w.bodies.get(d.brain.headId);
        FireGeometry geo = FireGeometry.of(w, d, head);
        int blocked = 0, open = 0;
        for (double x = 4; x <= 18; x += 0.17) {
            for (double y = 8.6; y <= 15.5; y += 0.13) {
                boolean rules = Los.covered(w, head.x, head.y, d.z + 0.5, x, y, 0.5, 1.0, d, head) || !Los.clear(w, head.x, head.y, d.z + 0.5, x, y, 0.5);
                boolean inside = false;
                for (Body o : w.bodies.values()) {
                    if (o != d && o != head && o.layer != org.entos.fairlight.core.model.Layer.ACTOR && o.bounds().containsPoint(x, y, 0.5)) inside = true;
                }
                if (inside) continue;
                assertEquals(rules, geo.blocked(x, y), "at " + x + ", " + y);
                if (rules) blocked++; else open++;
            }
        }
        assertTrue(blocked > 100 && open > 1000, "both kinds of ground should be tested: " + blocked + " behind cover, " + open + " open");
    }

    /** The fire from the air is drawn landing exactly where the rules burn, at every moment of the pass. */
    @Test
    void theFireFromTheAirLandsWhereTheRulesBurn() {
        WorldBuilder b = new WorldBuilder();
        b.room("F", SpaceKind.FIELD, 0, 0, 22, 16, 0, 6, 2.5);
        b.player(11, 12, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        World w = b.build();
        d.brain.phase = 1;
        d.brain.state = org.entos.fairlight.core.model.Brain.State.REST;
        d.brain.subStep = 1;
        d.brain.rests = 1;
        org.entos.fairlight.game.Session s = new org.entos.fairlight.game.Session(w);
        int seen = 0;
        for (int i = 0; i < 400; i++) {
            s.step(org.entos.fairlight.core.sim.InputFrame.NONE);
            if (d.brain.state != org.entos.fairlight.core.model.Brain.State.STRAFE) continue;
            org.entos.fairlight.scene.Scene sc = s.scene();
            assertNotNull(sc.airFire, "the fire from the air should show throughout the pass");
            Body head = w.bodies.get(d.brain.headId);
            double[] g = org.entos.fairlight.core.sim.DragonReach.strafeGround(head, org.entos.fairlight.core.sim.DragonReach.flightDirection(d.brain));
            assertEquals(g[0], sc.airFire.gx(), 1e-9);
            assertEquals(g[1], sc.airFire.gy(), 1e-9);
            assertEquals(d.brain.groundZ, sc.airFire.floorZ(), 1e-9, "the fire reaches the ground, not the dragon's height");
            assertTrue(sc.airFire.mz() > d.brain.groundZ + 2, "and comes out of the mouth up in the air");
            seen++;
        }
        assertTrue(seen > 30, "the pass should have been seen: " + seen);
    }
}
