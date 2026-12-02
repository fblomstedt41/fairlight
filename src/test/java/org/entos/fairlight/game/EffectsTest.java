package org.entos.fairlight.game;

import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.render.FrameComposer;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.testkit.Golden;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/** Sparks, dust and ash follow the events, vanish by themselves and do not affect the game. */
class EffectsTest {
    private static long effects(Session s, String kind) {
        return s.scene().items.stream().filter(i -> i.kind() == DrawItem.Kind.EFFECT && kind.equals(i.sprite())).count();
    }

    @Test
    void hitsLandingsAndDeathsLeaveEffectsThatFade() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.COURTYARD, 0, 0, 10, 10, 0, 6, 2.25);
        Body p = b.player(4, 5, 0);
        Body hound = b.enemy("hound", 5.2, 5, 0);
        b.fixture("ledge", 7, 8, 0, 1, 1, 1.2);
        Session s = new Session(b.build());
        s.world.inventory.hasSword = true;
        p.facing = org.entos.fairlight.core.geom.Dir8.E;
        boolean puff = false, ash = false;
        for (int i = 0; i < 400 && hound.alive; i++) {
            s.step(i % 20 == 0 ? InputFrame.of(Button.ATTACK) : InputFrame.NONE);
            puff |= effects(s, "puff:ash") > 0;
        }
        assertFalse(hound.alive, "the hound should have fallen");
        assertTrue(puff, "a blow into the ash hound should throw out ash");
        ash = effects(s, "ash") > 0;
        assertTrue(ash, "a fallen enemy should leave ash");
        for (int i = 0; i < 60; i++) s.step(InputFrame.NONE);
        assertEquals(0, s.effects().size(), "the effects should vanish by themselves");

        p.x = 7;
        p.y = 8;
        p.z = 1.2;
        p.airPeakZ = 1.2;
        for (int i = 0; i < 40; i++) s.step(InputFrame.of(Button.DOWN));
        assertTrue(s.effects().stream().anyMatch(fx -> fx.kind().startsWith("ring:")), "a fall should throw out dust in a ring");
    }

    @Test
    void theDragonShakesTheView() {
        WorldBuilder b = new WorldBuilder();
        b.room("F", SpaceKind.FIELD, 0, 0, 22, 16, 0, 6, 2.5);
        b.player(11, 10, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        b.thing("menhir", 11, 12, 0);
        Session s = new Session(b.build());
        d.brain.phase = 2;
        d.brain.state = org.entos.fairlight.core.model.Brain.State.TURN;
        d.actor.health = 30;
        for (int i = 0; i < 100; i++) s.step(InputFrame.NONE);
        for (int i = 0; i < 40; i++) s.step(InputFrame.of(Button.RIGHT, Button.RUN));
        double most = 0;
        for (int i = 0; i < 120; i++) {
            s.step(InputFrame.NONE);
            most = Math.max(most, Math.abs(s.director.camera.ox));
        }
        assertTrue(most > 1, "the view should shake when the dragon hits the stone: " + most);
        for (int i = 0; i < 60; i++) s.step(InputFrame.NONE);
        assertEquals(0, s.director.camera.ox, 1e-9, "the shaking should die away");
    }

    @Test
    void effectsPicture() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.ROOM, 0, 0, 6, 6, 0, 2.25, 2.25);
        b.player(3, 3, 0);
        Session s = new Session(b.build());
        s.effects().add(new Session.Effect("spark", 2, 3, 0.6, "A", s.world.tick - 3, 10));
        s.effects().add(new Session.Effect("dust", 4, 4, 0, "A", s.world.tick - 6, 22));
        s.effects().add(new Session.Effect("ash", 4, 2, 0.2, "A", s.world.tick - 10, 45));
        s.effects().add(new Session.Effect("ring:2", 1.5, 1.5, 0, "A", s.world.tick - 6, 30));
        s.effects().add(new Session.Effect("chips", 4.5, 3.2, 0.6, "A", s.world.tick - 4, 20));
        s.effects().add(new Session.Effect("puff:ash", 2.2, 4.5, 0.5, "A", s.world.tick - 3, 16));
        BufferedImage img = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        new FrameComposer().draw(g, 640, 360, s.scene(), s.director.camera, new PixelArt());
        g.dispose();
        Golden.assertMatches("effects", img);
    }

    @Test
    void whatEWouldDoIsShownAndOutlined() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.ROOM, 0, 0, 6, 6, 0, 2.25, 2.25);
        Body p = b.player(2, 3, 0);
        Body bread = b.thing("bread", 2.7, 3, 0);
        Session s = new Session(b.build());
        p.facing = org.entos.fairlight.core.geom.Dir8.E;
        assertEquals("E  Pick up Bread", s.usePrompt());
        assertEquals(bread.id, s.scene().focusBodyId, "the bread is the thing to outline");
        p.facing = org.entos.fairlight.core.geom.Dir8.W;
        assertNull(s.usePrompt(), "nothing to use behind her back");
        assertEquals(-1, s.scene().focusBodyId);
        // asking changes nothing in the game
        String before = org.entos.fairlight.core.save.WorldSnapshot.take(s.world, 0).fingerprint();
        for (int i = 0; i < 5; i++) s.usePrompt();
        assertEquals(before, org.entos.fairlight.core.save.WorldSnapshot.take(s.world, 0).fingerprint());
    }

    @Test
    void anOpenedDoorSwingsOpenOverAFifthOfASecond() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.ROOM, 0, 0, 6, 6, 0, 2.25, 2.25);
        b.room("B", SpaceKind.ROOM, 0, -6, 6, 0, 0, 2.25, 2.25);
        Body door = b.door("d", "A.N", 2.5, 3.5, 2.0);
        Body p = b.player(3, 0.6, 0);
        Session s = new Session(b.build());
        p.facing = org.entos.fairlight.core.geom.Dir8.N;
        assertEquals("E  Open the door", s.usePrompt());
        s.step(InputFrame.of(Button.USE));
        assertTrue(door.door.open);
        long swinging = s.scene().items.stream().filter(i -> i.kind() == DrawItem.Kind.DOOR && i.state().startsWith("opening:")).count();
        assertEquals(1, swinging, "the open door is drawn swinging");
        for (int i = 0; i < 20; i++) s.step(InputFrame.NONE);
        assertEquals(0, s.scene().items.stream().filter(i -> i.kind() == DrawItem.Kind.DOOR).count(), "and then it is gone from the doorway");
    }
}
