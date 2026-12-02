package org.entos.fairlight.game;

import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Motion on screen: legs follow the distance, stair steps glide, turns pass through the directions between, hurt and landing show. */
class MotionTest {
    private static WorldBuilder room() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.COURTYARD, 0, 0, 12, 12, 0, 4, 2.25);
        return b;
    }

    private static DrawItem drawn(Session s, int id) {
        Scene sc = s.scene();
        for (DrawItem it : sc.items) if (it.kind() == DrawItem.Kind.BODY && it.bodyId() == id) return it;
        return null;
    }

    private static void hold(Session s, int ticks, Button... b) {
        for (int i = 0; i < ticks; i++) s.step(InputFrame.of(b));
    }

    @Test
    void theLegsFollowTheDistanceWalkedAndStandStillAgainstAWall() {
        WorldBuilder b = room();
        Body p = b.player(0.6, 6, 0);
        Session s = new Session(b.build());
        hold(s, 20, Button.LEFT);
        assertTrue(drawn(s, p.id).state().startsWith("idle:"), "a figure walking into a wall stands still: " + drawn(s, p.id).state());
        Set<String> frames = new LinkedHashSet<>();
        double from = p.x;
        while (p.x - from < 1.7) {
            s.step(InputFrame.of(Button.RIGHT));
            frames.add(drawn(s, p.id).state().split(":")[1]);
        }
        assertEquals(8, frames.size(), "one full stride cycle over 1.6 tiles: " + frames);
    }

    @Test
    void aStepUpIsClimbedOverAFewTicksAndTheBodyLeansIntoTheStairs() {
        WorldBuilder b = room();
        b.stairs(3, 5, 0, 1, 0, 4, 0.5, 2);
        Body p = b.player(2, 6, 0);
        Session s = new Session(b.build());
        double last = 0;
        boolean leaned = false;
        for (int i = 0; i < 60; i++) {
            s.step(InputFrame.of(Button.RIGHT));
            double shown = s.motion().track(p.id).shownZ;
            assertTrue(Math.abs(shown - last) <= 0.13, "the height on screen does not jump: " + last + " -> " + shown);
            assertTrue(shown >= p.z - 0.12 - 1e-9, "the foot never sinks into the step");
            last = shown;
            leaned |= drawn(s, p.id).state().endsWith(":1");
        }
        assertTrue(p.z >= 0.99, "she got up: " + p.z);
        assertTrue(leaned, "going up the stairs she leans forward and lifts her knee");
        hold(s, 6);
        assertEquals(p.z, s.motion().track(p.id).shownZ, 1e-9, "the picture catches up");
    }

    @Test
    void aTurnGoesThroughTheDirectionsInBetween() {
        WorldBuilder b = room();
        Body p = b.player(6, 6, 0);
        Session s = new Session(b.build());
        assertEquals(Dir8.S, p.facing);
        List<Dir8> seen = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            s.step(InputFrame.of(Button.UP));
            Dir8 d = drawn(s, p.id).facing();
            if (seen.isEmpty() || seen.get(seen.size() - 1) != d) seen.add(d);
        }
        assertEquals(Dir8.N, seen.get(seen.size() - 1));
        assertTrue(seen.size() >= 4, "from south to north via at least two directions in between: " + seen);
        for (int i = 1; i < seen.size(); i++) {
            int step = Math.floorMod(seen.get(i).ordinal() - seen.get(i - 1).ordinal(), 8);
            assertTrue(step == 1 || step == 7, "one eighth at a time: " + seen);
        }
    }

    @Test
    void aBlowMakesTheFigureFlinchAndRedden() {
        WorldBuilder b = room();
        Body p = b.player(5, 6, 0);
        Body guard = b.enemy("guard", 6.1, 6, 0);
        Session s = new Session(b.build());
        s.world.inventory.hasSword = true;
        p.facing = Dir8.E;
        guard.facing = Dir8.W;
        guard.brain.faceX = -1;
        guard.brain.faceY = 0;
        s.step(InputFrame.of(Button.ATTACK));
        int tick = 0;
        while (s.motion().tint(guard.id) == 0 && tick++ < 30) s.step(InputFrame.NONE);
        assertTrue(s.motion().tint(guard.id) > 0, "the hit shows");
        DrawItem it = drawn(s, guard.id);
        assertTrue(it.state().startsWith("hurt:"), "the guard recoils: " + it.state());
        assertTrue(it.state().endsWith(":0"), "hit from the front it recoils backwards: " + it.state());
        int before = s.motion().tint(guard.id);
        boolean sawFade = false;
        for (int i = 0; i < 20; i++) {
            s.step(InputFrame.NONE);
            int t = s.motion().tint(guard.id);
            assertTrue(t <= before, "the red tint fades out, it does not blink");
            sawFade |= t > 0 && t < before;
            before = t;
        }
        assertTrue(sawFade);
        assertEquals(0, s.motion().tint(guard.id), "after 0.3 s it is gone");
    }

    @Test
    void aBlowFromBehindThrowsTheBodyForward() {
        WorldBuilder b = room();
        Body p = b.player(5, 6, 0);
        Body guard = b.enemy("guard", 6, 6, 0);
        guard.facing = Dir8.E;
        Session s = new Session(b.build());
        s.motion().step(s.world, List.of(new org.entos.fairlight.core.event.GameEvent.Hit(p.id, guard.id, 2, "guard")));
        assertTrue(drawn(s, guard.id).state().matches("hurt:\\d:1"), drawn(s, guard.id).state());
        guard.facing = Dir8.W;
        s.motion().step(s.world, List.of(new org.entos.fairlight.core.event.GameEvent.Hit(p.id, guard.id, 2, "guard")));
        assertTrue(drawn(s, guard.id).state().matches("hurt:\\d:0"), drawn(s, guard.id).state());
    }

    @Test
    void aLongFallBendsTheKneesAndRaisesDust() {
        WorldBuilder b = room();
        b.fixture("step", 3, 6, 0, 2, 2, 1.5);
        Body p = b.player(3.5, 6, 1.5);
        Session s = new Session(b.build());
        Set<String> poses = new LinkedHashSet<>();
        boolean ring = false;
        for (int i = 0; i < 70; i++) {
            s.step(i < 30 ? InputFrame.of(Button.RIGHT) : InputFrame.NONE);
            String st = drawn(s, p.id).state();
            poses.add(st.substring(0, st.indexOf(':')) + (st.startsWith("land:") ? st.substring(st.indexOf(':')) : ""));
            for (Session.Effect fx : s.effects()) ring |= fx.kind().equals("ring:2");
        }
        assertTrue(poses.stream().anyMatch(x -> x.startsWith("land:") && Integer.parseInt(x.substring(5)) >= 8), "deep landing after a long fall: " + poses);
        assertTrue(ring, "the dust is thrown out in a ring");
    }

    @Test
    void pickingUpBendsDownAndTheThingFliesToTheHand() {
        WorldBuilder b = room();
        Body p = b.player(5, 5, 0);
        Body bread = b.thing("bread", 5, 5.6, 0);
        Session s = new Session(b.build());
        s.step(InputFrame.of(Button.USE));
        assertEquals(p.id, bread.heldBy, "the bread was picked up");
        boolean bent = false, flew = false;
        for (int i = 0; i < 16; i++) {
            Scene sc = s.scene();
            for (DrawItem it : sc.items) {
                if (it.bodyId() == p.id && it.state().startsWith("pick:")) bent = true;
                if (it.bodyId() < 0 && "bread".equals(it.sprite()) && it.kind() == DrawItem.Kind.BODY) flew = true;
            }
            s.step(InputFrame.NONE);
        }
        assertTrue(bent, "she bends for the thing");
        assertTrue(flew, "the thing flies up to the hand");
        assertTrue(s.pickedAge(bread.id) >= 0, "the inventory slot welcomes the thing");
    }

    @Test
    void theStrokeHasNineFramesAndATrail() {
        WorldBuilder b = room();
        Body p = b.player(6, 6, 0);
        Session s = new Session(b.build());
        s.world.inventory.hasSword = true;
        Set<String> frames = new LinkedHashSet<>();
        boolean trail = false;
        s.step(InputFrame.of(Button.ATTACK));
        for (int i = 0; i < 30; i++) {
            Scene sc = s.scene();
            for (DrawItem it : sc.items) {
                if (it.bodyId() == p.id && it.kind() == DrawItem.Kind.BODY && it.state().startsWith("attack:")) frames.add(it.state());
                if (it.kind() == DrawItem.Kind.EFFECT && it.sprite().startsWith("swing")) trail = true;
            }
            s.step(InputFrame.NONE);
        }
        assertEquals(9, frames.size(), "nine frames: " + frames);
        assertTrue(trail, "the blade leaves a trail as it sweeps");
    }

    @Test
    void footprintsAreLeftInTheAsh() {
        WorldBuilder b = new WorldBuilder();
        b.space("A", "A", SpaceKind.FIELD, 0, 0, 12, 12, 0, 4, "ash");
        Body p = b.player(3, 6, 0);
        Session s = new Session(b.build());
        hold(s, 60, Button.RIGHT);
        long prints = s.scene().floors.stream().filter(it -> it.sprite().startsWith("print:")).count();
        assertTrue(prints >= 3, "prints in the ash: " + prints);
        assertTrue(p.x > 5);
    }
}
