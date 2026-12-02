package org.entos.fairlight.core;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.Trigger;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.testkit.Bot;
import org.entos.fairlight.testkit.Harness;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Weight, pushing, pulling, picking up, dropping, doors, keys and mechanisms. */
class HandlingTest {
    private static WorldBuilder room() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.ROOM, 0, 0, 8, 8, 0, 4, 2.25);
        return b;
    }

    private static int carried(World w) {
        int n = 0;
        for (int id : w.inventory.slots) if (id >= 0) n++;
        return n;
    }

    @Test
    void picksUpWhatWeighsTenOrLessAndLeavesTheRest() {
        WorldBuilder b = room();
        Body p = b.player(2, 4, 0);
        Body stool = b.thing("stool", 2.6, 4, 0);
        Body crate = b.thing("crate", 4, 6, 0);
        Harness h = new Harness(b.build());
        new Bot(h).face(Dir8.E).tap(Button.USE);
        assertEquals(p.id, stool.heldBy, "the stool weighs 8 kg and can be carried");
        assertEquals(8, h.world.inventory.carriedKg(h.world), 1e-9);
        new Bot(h).walkTo(3.2, 6).face(Dir8.E).tap(Button.USE);
        assertEquals(-1, crate.heldBy, "the crate weighs 40 kg and stays put");
        assertEquals(1, carried(h.world));
    }

    @Test
    void carriesExactlyTwentyFiveButNotMore() {
        WorldBuilder b = room();
        b.player(2, 4, 0);
        b.thing("weight", 2.5, 4, 0);
        b.thing("weight", 3.5, 4, 0);
        b.thing("ingot", 4.5, 4, 0);
        Body bread = b.thing("bread", 5.5, 4, 0);
        Harness h = new Harness(b.build());
        Bot bot = new Bot(h);
        bot.face(Dir8.E).tap(Button.USE);
        bot.walkTo(3, 4).tap(Button.USE);
        bot.walkTo(4, 4).tap(Button.USE);
        assertEquals(25, h.world.inventory.carriedKg(h.world), 1e-9);
        bot.walkTo(5, 4).tap(Button.USE);
        assertEquals(-1, bread.heldBy, "the bread would make 25.5 kg");
        assertEquals(1, h.count(GameEvent.PickupRefused.class));
        assertEquals(3, h.count(GameEvent.PickedUp.class));
    }

    @Test
    void fiveSlotsAndNoMore() {
        WorldBuilder b = room();
        b.player(1, 4, 0);
        for (int i = 0; i < 6; i++) b.thing("bread", 1.6 + i, 4, 0);
        Harness h = new Harness(b.build());
        Bot bot = new Bot(h);
        bot.face(Dir8.E);
        for (int i = 0; i < 6; i++) bot.walkTo(1.05 + i, 4).tap(Button.USE);
        assertEquals(5, carried(h.world));
        assertEquals(1, h.count(GameEvent.PickupRefused.class));
    }

    @Test
    void heavyLoadStopsRunningAndShortensJumps() {
        WorldBuilder b = room();
        Body p = b.player(1, 4, 0);
        b.thing("weight", 1.5, 4, 0);
        b.thing("weight", 1.5, 4.2, 0);
        Harness h = new Harness(b.build());
        new Bot(h).face(Dir8.E).tap(Button.USE).tap(Button.USE);
        assertEquals(16, h.world.inventory.carriedKg(h.world), 1e-9);
        double x0 = p.x;
        h.hold(60, Button.RIGHT, Button.RUN);
        assertEquals(2.5, p.x - x0, 1e-6, "above 12.5 kg the figure walks, even with the run button held");
        double peak = 0;
        h.step(org.entos.fairlight.core.sim.InputFrame.of(Button.JUMP));
        for (int i = 0; i < 60; i++) { h.idle(1); peak = Math.max(peak, p.z); }
        assertEquals(0.4, peak, 0.04);
    }

    @Test
    void pushSpeedDependsOnWeightAndTheImmovableStays() {
        assertEquals(1.5, pushedDistanceInOneSecond("crate"), 0.05);
        assertEquals(0.8, pushedDistanceInOneSecond("barrel"), 0.05);
        assertEquals(0.8, pushedDistanceInOneSecond("stoneblock"), 0.05);
        assertEquals(0.0, pushedDistanceInOneSecond("altar"), 1e-9);
    }

    private static double pushedDistanceInOneSecond(String kind) {
        WorldBuilder b = room();
        b.player(1, 4, 0);
        Body t = b.thing(kind, 3, 4, 0);
        Harness h = new Harness(b.build());
        h.hold(60, Button.RIGHT);
        double x0 = t.x;
        h.hold(60, Button.RIGHT);
        return t.x - x0;
    }

    @Test
    void whatStandsOnAPushedThingFollowsAlong() {
        WorldBuilder b = room();
        b.player(1, 4, 0);
        Body crate = b.thing("crate", 3, 4, 0);
        Body bread = b.thing("bread", 3, 4, 0.5);
        Harness h = new Harness(b.build());
        h.hold(120, Button.RIGHT);
        assertTrue(crate.x > 3.5);
        assertEquals(crate.x, bread.x, 1e-9);
        assertEquals(0.5, bread.z, 1e-9);
    }

    @Test
    void grippingAndBackingPullsTheThingAlong() {
        WorldBuilder b = room();
        Body p = b.player(4, 4, 0);
        Body crate = b.thing("crate", 5, 4, 0);
        Harness h = new Harness(b.build());
        h.hold(20, Button.RIGHT);
        double gap = crate.x - p.x;
        h.hold(60, Button.USE, Button.LEFT);
        assertEquals(gap, crate.x - p.x, 0.03, "the crate should follow");
        assertTrue(crate.x < 4.2, "the crate should have been pulled back: " + crate.x);
        assertEquals(Dir8.E, p.facing, "the figure keeps its grip and its facing");
        h.hold(30, Button.LEFT);
        assertTrue(crate.x - p.x > gap + 0.5, "without a grip the crate stays put");
    }

    @Test
    void pushedThingsStopAtWallsAndStayOutOfDoorways() {
        WorldBuilder b = room();
        b.doorway("A.E", 3.5, 4.5);
        b.space("B", "B", SpaceKind.ROOM, 8, 0, 16, 8, 0, 4, "plank");
        b.wall("B.N", true, 0, 8, 16, 0, 2.25, "ashlar");
        b.wall("B.S", true, 8, 8, 16, 0, 2.25, "ashlar");
        b.wall("B.E", false, 16, 0, 8, 0, 2.25, "ashlar");
        b.player(2, 4, 0);
        Body crate = b.thing("crate", 4, 4, 0);
        Body other = b.thing("crate", 4, 6.5, 0);
        Harness h = new Harness(b.build());
        h.hold(400, Button.RIGHT);
        assertEquals(8 - 0.75 - 0.5, crate.x, 1e-6, "the crate stops outside the doorway");
        assertEquals("A", crate.spaceId);
        new Bot(h).walkTo(2.5, 4).walkTo(2.5, 6.5).walkTo(3.2, 6.5);
        h.hold(400, Button.RIGHT);
        assertEquals(8 - 0.125 - 0.5, other.x, 1e-6, "the crate stops against the wall");
    }

    @Test
    void aKeyOpensItsDoorAndIsUsedUp() {
        WorldBuilder b = room();
        b.space("B", "B", SpaceKind.ROOM, 8, 0, 12, 8, 0, 4, "plank");
        b.wall("B.N", true, 0, 8, 12, 0, 2.25, "ashlar");
        b.wall("B.S", true, 8, 8, 12, 0, 2.25, "ashlar");
        b.wall("B.E", false, 12, 0, 8, 0, 2.25, "ashlar");
        Body door = b.lockedDoor("east", "A.E", 3.5, 4.5);
        b.lockedDoor("other", "A.S", 3.5, 4.5);
        Body p = b.player(6.5, 4, 0);
        Body wrong = b.key("Wrong key", "other", 5, 2, 0);
        Body right = b.key("Right key", "east", 5, 6, 0);
        Harness h = new Harness(b.build());
        Bot bot = new Bot(h);
        h.hold(60, Button.RIGHT);
        assertTrue(p.x < 7.7, "the door is shut and in the way");
        bot.tap(Button.USE);
        assertEquals(1, h.count(GameEvent.DoorLocked.class));
        bot.walkTo(5, 2.5).face(Dir8.N).tap(Button.USE);
        bot.walkTo(7, 4);
        h.hold(40, Button.RIGHT);
        bot.tap(Button.USE);
        assertFalse(door.door.open, "the wrong key does not open it");
        bot.walkTo(5, 5.5).face(Dir8.S).tap(Button.USE);
        bot.walkTo(7, 4);
        h.hold(40, Button.RIGHT);
        bot.tap(Button.USE);
        assertTrue(door.door.open);
        assertFalse(right.alive, "the key is used up in its door");
        assertTrue(wrong.alive);
        h.hold(120, Button.RIGHT);
        assertEquals("B", p.spaceId);
    }

    @Test
    void aBoltOnlyOpensFromItsOwnSide() {
        WorldBuilder b = room();
        b.space("B", "B", SpaceKind.ROOM, 8, 0, 12, 8, 0, 4, "plank");
        b.wall("B.N", true, 0, 8, 12, 0, 2.25, "ashlar");
        b.wall("B.S", true, 8, 8, 12, 0, 2.25, "ashlar");
        b.wall("B.E", false, 12, 0, 8, 0, 2.25, "ashlar");
        Body door = b.door("bolted", "A.E", 3.5, 4.5, 1.5);
        door.door.boltSide = 1;
        b.player(7, 4, 0);
        Harness h = new Harness(b.build());
        h.hold(30, Button.RIGHT);
        new Bot(h).tap(Button.USE);
        assertFalse(door.door.open);
        // from the other side
        WorldBuilder b2 = room();
        b2.space("B", "B", SpaceKind.ROOM, 8, 0, 12, 8, 0, 4, "plank");
        b2.wall("B.N", true, 0, 8, 12, 0, 2.25, "ashlar");
        b2.wall("B.S", true, 8, 8, 12, 0, 2.25, "ashlar");
        b2.wall("B.E", false, 12, 0, 8, 0, 2.25, "ashlar");
        Body door2 = b2.door("bolted", "A.E", 3.5, 4.5, 1.5);
        door2.door.boltSide = 1;
        b2.player(9, 4, 0);
        Harness h2 = new Harness(b2.build());
        h2.hold(30, Button.LEFT);
        new Bot(h2).tap(Button.USE);
        assertTrue(door2.door.open);
    }

    @Test
    void aPlateHoldsTheGateOpenOnlyWhileLoaded() {
        WorldBuilder b = room();
        Body gate = b.door("gate", "A.N", 3.5, 4.5, 1.5);
        gate.door.mechanical = true;
        gate.door.grille = true;
        Trigger plate = b.plate("plate", 4, 4, 0, 40, "gate");
        Body p = b.player(1.5, 4, 0);
        Body barrel = b.thing("barrel", 2.6, 4, 0);
        Harness h = new Harness(b.build());
        assertFalse(gate.door.open);
        new Bot(h).walkTo(1.5, 2).walkTo(4, 2).walkTo(4, 4);
        assertTrue(gate.door.open, "the figure weighs 70 kg");
        new Bot(h).walkTo(4, 2).walkTo(1.5, 2).walkTo(1.5, 4);
        assertFalse(gate.door.open, "the grille drops when the plate is relieved");
        h.hold(150, Button.RIGHT);
        assertTrue(Math.abs(barrel.x - 4) < 0.5, "the barrel should stand on the plate: " + barrel.x);
        new Bot(h).walkTo(1.5, 4).walkTo(1.5, 1.5);
        assertTrue(gate.door.open, "the barrel weighs 60 kg and holds the grille up");
        assertEquals(60, plate.loadKg, 1e-9);
        new Bot(h).tap(Button.USE);
        assertTrue(h.count(GameEvent.TriggerChanged.class) >= 3);
        assertNotNull(p);
    }

    @Test
    void aBasketLatchesOpenAtFifteenKilos() {
        WorldBuilder b = room();
        Body grille = b.door("grille", "A.E", 3.5, 4.5, 1.5);
        grille.door.mechanical = true;
        Trigger t = b.basket("basket", 4, 4, 0, 15, "grille");
        b.player(1, 4, 0);
        b.thing("weight", 1.6, 4, 0);
        b.thing("stool", 1.6, 5.2, 0);
        Harness h = new Harness(b.build());
        Bot bot = new Bot(h);
        bot.face(Dir8.E).tap(Button.USE);
        bot.walkTo(3.3, 4).face(Dir8.E).tap(Button.DROP);
        h.idle(30);
        assertEquals(8, t.loadKg, 1e-9);
        assertFalse(grille.door.open, "8 kg is not enough");
        bot.walkTo(1.6, 4.6).face(Dir8.S).tap(Button.USE);
        bot.walkTo(3.3, 4).face(Dir8.E).tap(Button.DROP);
        h.idle(30);
        assertEquals(16, t.loadKg, 1e-9, "weight and stool");
        assertTrue(grille.door.open);
        // empty the basket: the grille stays open
        bot.tap(Button.USE);
        h.idle(30);
        assertTrue(grille.door.open, "the basket latches for good");
        assertTrue(t.latched);
    }

    @Test
    void scrollSwordFoodAndWell() {
        WorldBuilder b = room();
        Body p = b.player(1, 4, 0);
        b.scroll("s1", "The way goes through the castle.", 1.6, 4, 0);
        b.thing("sword", 2.6, 4, 0);
        Body bread = b.thing("bread", 3.6, 4, 0);
        b.thing("well", 6, 4, 0);
        Harness h = new Harness(b.build());
        Bot bot = new Bot(h);
        bot.face(Dir8.E).tap(Button.USE);
        assertEquals(java.util.List.of("The way goes through the castle."), h.world.inventory.journal);
        assertEquals(1, h.count(GameEvent.ScrollRead.class));
        assertEquals(0, carried(h.world), "the scroll takes no slot");
        bot.walkTo(2, 4).tap(Button.USE);
        assertTrue(h.world.inventory.hasSword);
        bot.walkTo(3, 4).tap(Button.USE);
        p.actor.health = 3;
        bot.tap(Button.EAT);
        assertEquals(8, p.actor.health);
        assertFalse(bread.alive);
        bot.walkTo(5.1, 4).face(Dir8.E).tap(Button.USE);
        assertEquals(10, p.actor.health, "the well fills up to ten");
        bot.tap(Button.USE);
        assertEquals(10, p.actor.health);
    }

    @Test
    void droppingInFrontPutsTheThingOnTheTable() {
        WorldBuilder b = room();
        b.player(2, 4, 0);
        Body bread = b.thing("bread", 2.6, 4, 0);
        Body table = b.thing("table", 4.5, 4, 0);
        Harness h = new Harness(b.build());
        Bot bot = new Bot(h);
        bot.face(Dir8.E).tap(Button.USE);
        h.hold(40, Button.RIGHT);
        double tx = table.x;
        bot.tap(Button.DROP);
        h.idle(30);
        assertEquals(-1, bread.heldBy);
        assertEquals(0.5, bread.z, 1e-9, "the bread should lie on the table");
        assertEquals(table.id, bread.supportId);
        assertTrue(tx >= 4.5);
    }

    @Test
    void theHighNicheNeedsSomethingToStandOn() {
        WorldBuilder b = room();
        Body p = b.player(5, 4, 0);
        b.fixture("niche", 0.4, 4, 0, 0.5, 0.5, 1.6);
        Body key = b.key("Tower key", "tower", 0.4, 4, 1.6);
        Body pew = b.thing("pew", 3, 4, 0);
        Harness h = new Harness(b.build());
        Bot bot = new Bot(h);
        // push the pew up to the niche
        h.hold(200, Button.LEFT);
        assertEquals(0.65 + 0.75, pew.x, 1e-6, "the pew stands against the niche");
        bot.tap(Button.USE);
        assertEquals(-1, key.heldBy, "from the floor the figure cannot reach");
        h.tap(Button.JUMP, Button.LEFT);
        h.idle(40);
        assertEquals(0.5, p.z, 1e-9, "up on the pew");
        h.hold(40, Button.LEFT);
        bot.tap(Button.USE);
        assertEquals(p.id, key.heldBy);
    }
}
