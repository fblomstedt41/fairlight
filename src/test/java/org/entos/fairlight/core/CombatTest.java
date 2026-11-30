package org.entos.fairlight.core;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.testkit.Bot;
import org.entos.fairlight.testkit.DragonTactics;
import org.entos.fairlight.testkit.Harness;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Hugg, fiender och draken. */
class CombatTest {
    private static WorldBuilder arena() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.COURTYARD, 0, 0, 12, 12, 0, 4, 2.25);
        return b;
    }

    private static Harness armed(WorldBuilder b) {
        Harness h = new Harness(b.build());
        h.world.inventory.hasSword = true;
        return h;
    }

    @Test
    void noSwordNoSwing() {
        WorldBuilder b = arena();
        b.player(6, 6, 0);
        Harness h = new Harness(b.build());
        h.tap(Button.ATTACK);
        assertEquals(0, h.count(GameEvent.Swing.class));
    }

    @Test
    void fourHitsFellAGuardAndSwingsTakeHalfASecond() {
        WorldBuilder b = arena();
        b.player(5, 6, 0);
        Body guard = b.enemy("guard", 6, 6, 0);
        Harness h = armed(b);
        long start = h.world.tick;
        new Bot(h).fight(guard, 600);
        assertFalse(guard.alive);
        long hits = h.all(GameEvent.Hit.class).stream().filter(e -> e.target() == guard.id).count();
        assertEquals(4, hits, "åtta i hälsa, två per hugg");
        assertTrue(h.world.tick - start >= 3 * 30, "minst en halv sekund mellan huggen");
        assertEquals(1, h.all(GameEvent.Died.class).stream().filter(e -> e.body() == guard.id).count());
    }

    @Test
    void aGuardSeesAheadButNotBehindUnlessClose() {
        assertTrue(noticedFrom(6, 10), "fyra rutor rakt framför");
        assertFalse(noticedFrom(6, 2), "fyra rutor bakom ryggen");
        assertTrue(noticedFrom(6, 4.8), "tätt bakom ryggen");
        assertFalse(noticedFrom(11.5, 11.5), "utom synhåll");
    }

    private static boolean noticedFrom(double x, double y) {
        WorldBuilder b = arena();
        b.player(x, y, 0);
        Body g = b.enemy("guard", 6, 6, 0);
        g.brain.faceX = 0;
        g.brain.faceY = 1;
        Harness h = new Harness(b.build());
        h.idle(10);
        return h.count(GameEvent.Noticed.class) > 0;
    }

    @Test
    void aGuardHurtsAndGivesUpAtTheDoor() {
        WorldBuilder b = arena();
        b.doorway("A.E", 5.5, 6.5);
        b.space("B", "B", SpaceKind.ROOM, 12, 0, 18, 12, 0, 4, "plank");
        b.wall("B.N", true, 0, 12, 18, 0, 2.25, "ashlar");
        b.wall("B.S", true, 12, 12, 18, 0, 2.25, "ashlar");
        b.wall("B.E", false, 18, 0, 12, 0, 2.25, "ashlar");
        Body p = b.player(8, 6, 0);
        Body g = b.enemy("guard", 5, 6, 0);
        g.brain.faceX = 1;
        g.brain.faceY = 0;
        Harness h = new Harness(b.build());
        h.idle(240);
        assertTrue(p.actor.health < 20, "knekten ska ha huggit");
        assertTrue(h.all(GameEvent.Hurt.class).stream().allMatch(e -> e.damage() == 2));
        int after = p.actor.health;
        new Bot(h).walkTo(11, 6).walkTo(16, 6);
        h.idle(600);
        assertEquals("A", g.spaceId, "knekten lämnar inte sitt utrymme");
        assertEquals(Brain.State.IDLE, g.brain.state);
        assertEquals(5, g.x, 0.2);
        assertEquals(6, g.y, 0.2);
        assertTrue(p.actor.health >= after - 2, "ingen mer skada efter flykten");
    }

    @Test
    void aHoundBitesForOne() {
        WorldBuilder b = arena();
        Body p = b.player(8, 6, 0);
        b.enemy("hound", 4, 6, 0);
        Harness h = new Harness(b.build());
        h.idle(300);
        assertTrue(p.actor.health <= 17, "hunden ska ha bitit några gånger: " + p.actor.health);
        assertTrue(h.all(GameEvent.Hurt.class).stream().allMatch(e -> e.damage() == 1));
    }

    @Test
    void theCaptainDropsWhatHeCarries() {
        WorldBuilder b = arena();
        Body p = b.player(5, 6, 0);
        Body cap = b.enemy("captain", 6.1, 6, 0);
        Body key = b.key("Rustnyckeln", "armoury", 0, 0, 0);
        b.carries(cap, key);
        Harness h = armed(b);
        p.actor.health = p.actor.maxHealth = 60;
        new Bot(h).fight(cap, 1500);
        assertFalse(cap.alive);
        assertTrue(key.present(), "nyckeln ska ligga kvar där hövdingen föll");
        h.idle(30);
        new Bot(h).walkTo(key.x - 0.5, key.y).face(Dir8.E).tap(Button.USE);
        assertEquals(p.id, key.heldBy);
    }

    @Test
    void thePlayerDiesAtZero() {
        WorldBuilder b = arena();
        Body p = b.player(8, 6, 0);
        b.enemy("guard", 7, 6, 0);
        Harness h = new Harness(b.build());
        p.actor.health = 2;
        h.idle(200);
        assertEquals(0, p.actor.health);
        assertEquals(1, h.count(GameEvent.PlayerDied.class));
        double x = p.x;
        h.hold(60, Button.RIGHT);
        assertEquals(x, p.x, 0.6, "en död figur styrs inte");
    }

    // ---- draken ------------------------------------------------------------

    private static WorldBuilder field() {
        WorldBuilder b = new WorldBuilder();
        b.room("F", SpaceKind.FIELD, 0, 0, 22, 16, 0, 6, 2.5);
        return b;
    }

    @Test
    void theDragonSleepsUntilApproached() {
        WorldBuilder b = field();
        b.player(11, 14, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        Harness h = new Harness(b.build());
        h.idle(300);
        assertEquals(Brain.State.SLEEP, d.brain.state);
        new Bot(h).walkTo(11, 10.6);
        assertEquals(0, h.count(GameEvent.Dragon.class));
        new Bot(h).walkTo(11, 10.3);
        assertEquals(Brain.State.AIM, d.brain.state);
        assertEquals("wake", h.all(GameEvent.Dragon.class).get(0).what());
    }

    @Test
    void fireBurnsInTheOpenButNotBehindStone() {
        assertEquals(6, fireDamage(false), "två träffar om tre under en eldstöt");
        assertEquals(0, fireDamage(true), "bakom ett stenblock bränns ingen");
    }

    private static int fireDamage(boolean cover) {
        WorldBuilder b = field();
        Body p = b.player(11, 10.3, 0);
        b.dragon("askvinge", 11, 5, 0);
        if (cover) b.thing("stoneblock", 11, 9.2, 0);
        Harness h = new Harness(b.build());
        h.idle(Catalog.Dragon.AIM > 0 ? 60 * 4 : 0);
        return 20 - p.actor.health;
    }

    @Test
    void onlyTheLoweredHeadTakesDamage() {
        WorldBuilder b = field();
        b.player(11, 9, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        Harness h = armed(b);
        Bot bot = new Bot(h);
        // kroppen är osårbar
        bot.walkTo(13, 9).walkTo(13, 6.8);
        bot.walkTo(12.8, 5).face(Dir8.W).tap(Button.ATTACK);
        h.idle(20);
        assertEquals(1, h.count(GameEvent.Blocked.class));
        assertEquals(60, d.actor.health);
        assertTrue(h.count(GameEvent.Hit.class) == 0 || h.all(GameEvent.Hit.class).stream().noneMatch(e -> e.target() == d.id));
    }

    @Test
    void chargingIntoAStoneStunsAndDoublesTheDamage() {
        WorldBuilder b = field();
        Body p = b.player(11, 10, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        b.thing("menhir", 11, 12, 0);
        Harness h = armed(b);
        d.brain.phase = 2;
        d.brain.state = Brain.State.TURN;
        d.actor.health = 30;
        h.idle(60 + 42 - 2);
        assertEquals(Brain.State.CROUCH, d.brain.state);
        // kliv ur banan
        h.hold(40, Button.RIGHT, Button.RUN);
        h.idle(120);
        assertEquals(Brain.State.STUNNED, d.brain.state, "draken ska ha rusat in i stenen");
        assertEquals(20, p.actor.health, "figuren hann undan");
        Body head = h.world.bodies.get(d.brain.headId);
        assertEquals(0, head.z, 1e-9, "huvudet ligger på marken");
        new DragonTactics(h, d).fight(100);
        long hits = h.all(GameEvent.Hit.class).stream().filter(e -> e.target() == d.id).count();
        assertTrue(hits >= 2, "ska ha hunnit hugga: " + hits);
        assertTrue(h.all(GameEvent.Hit.class).stream().filter(e -> e.target() == d.id).allMatch(e -> e.damage() == 4));
    }

    @Test
    void theTestPlayerDefeatsTheDragon() {
        WorldBuilder b = field();
        Body p = b.player(11, 12, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        b.world.winBody = "askvinge";
        Harness h = armed(b);
        assertTrue(new DragonTactics(h, d).fight(60 * 60 * 6), "draken ska gå att besegra, hälsa kvar " + d.actor.health);
        assertTrue(p.actor.health > 0);
        assertFalse(h.world.won, "segern räknas först efter tre sekunder");
        h.idle(181);
        assertTrue(h.world.won);
        assertEquals(1, h.count(GameEvent.Won.class));
        assertTrue(h.all(GameEvent.Dragon.class).stream().anyMatch(e -> e.what().equals("rage")), "skede två ska ha nåtts");
        assertTrue(h.all(GameEvent.Dragon.class).stream().anyMatch(e -> e.what().equals("claw_raise")), "the claw should have been raised");
        System.out.println("drakstrid: " + h.world.tick / 60 + " s, spelarens hälsa kvar " + p.actor.health);
    }

    // ---- the dragon's claw and tail ------------------------------------------

    /** A field with the awake dragon facing south at (11, 5), its head up, and the player at x, y. */
    private static Harness awake(double x, double y, Brain.State state) {
        WorldBuilder b = field();
        b.player(x, y, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        Harness h = armed(b);
        d.brain.phase = 1;
        d.brain.state = state;
        d.brain.subStep = 600;
        return h;
    }

    private static Body dragonOf(Harness h) {
        return h.world.bodies.values().stream().filter(b -> "dragon".equals(b.kind)).findFirst().orElseThrow();
    }

    private static long said(Harness h, String what) {
        return h.all(GameEvent.Dragon.class).stream().filter(e -> e.what().equals(what)).count();
    }

    @Test
    void theClawIsRaisedFirstAndHitsWhoStays() {
        Harness h = awake(11, 8.2, Brain.State.AIM);
        Body p = h.player();
        h.idle(1);
        assertEquals(1, said(h, "claw_raise"), "the paw goes up as soon as someone stands in front");
        h.idle(41);
        assertEquals(20, p.actor.health, "nothing happens while the paw is raised");
        h.idle(1);
        assertEquals(1, said(h, "claw"));
        assertEquals(17, p.actor.health, "the claw lands after 42 ticks");
        h.idle(8);
        assertTrue(p.y > 8.9, "the blow throws the player back: " + p.y);
    }

    @Test
    void whoRunsWhenThePawGoesUpIsNotHit() {
        Harness h = awake(11, 8.2, Brain.State.AIM);
        Body p = h.player();
        h.idle(1);
        assertEquals(1, said(h, "claw_raise"));
        h.hold(32, Button.RIGHT, Button.RUN);
        h.idle(15);
        assertEquals(1, said(h, "claw"), "the claw still swings");
        assertEquals(20, p.actor.health, "but hits only air");
    }

    @Test
    void theTailCoilsThenSweepsWhoStandsBehind() {
        Harness h = awake(11, 1.5, Brain.State.AIM);
        Body p = h.player();
        h.idle(1);
        assertEquals(1, said(h, "tail_coil"));
        h.idle(47);
        assertEquals(20, p.actor.health);
        h.idle(1);
        assertEquals(1, said(h, "tail"));
        assertEquals(17, p.actor.health, "the tail lands after 48 ticks");
    }

    @Test
    void whoRunsFromTheTailIsNotHit() {
        WorldBuilder b = field();
        Body p = b.player(11, 5, 0);
        Body d = b.dragon("askvinge", 11, 8, 0);
        Harness h = armed(b);
        d.brain.phase = 1;
        d.brain.state = Brain.State.AIM;
        h.idle(1);
        assertEquals(1, said(h, "tail_coil"));
        h.hold(40, Button.UP, Button.RUN);
        h.idle(10);
        assertEquals(1, said(h, "tail"));
        assertEquals(20, p.actor.health);
    }

    @Test
    void noBlowsWhileTheHeadIsDown() {
        for (Brain.State state : new Brain.State[] { Brain.State.REST, Brain.State.STUNNED }) {
            Harness h = awake(11, 8.2, state);
            h.idle(100);
            assertEquals(0, said(h, "claw_raise"), "no claw in " + state);
            Harness behind = awake(11, 1.5, state);
            behind.idle(100);
            assertEquals(0, said(behind, "tail_coil"), "no tail in " + state);
        }
        WorldBuilder b = field();
        b.player(11, 1.2, 0);
        b.dragon("askvinge", 11, 5, 0);
        Harness asleep = new Harness(b.build());
        asleep.idle(200);
        assertEquals(0, asleep.count(GameEvent.Dragon.class), "a sleeping dragon neither wakes nor strikes from behind");
    }

    @Test
    void blowsDoNotDelayTheFire() {
        Harness h = awake(11, 8.2, Brain.State.AIM);
        Body d = dragonOf(h);
        h.idle(89);
        assertEquals(Brain.State.AIM, d.brain.state);
        h.idle(1);
        assertEquals(Brain.State.INHALE, d.brain.state, "the aim still ends after 90 ticks");
    }

    @Test
    void theTurnIsDecidedHalfway() {
        Harness h = awake(16, 5, Brain.State.TURN);
        Body d = dragonOf(h);
        d.brain.phase = 2;
        h.idle(30);
        assertEquals(1, d.brain.turnX, "the dragon has chosen to turn east");
        assertEquals(1, d.brain.faceY, "but still faces south");
        h.player().x = 4;
        h.idle(30);
        assertEquals(1, d.brain.faceX, "it turns the way it chose, though the player has moved");
        assertEquals(0, d.brain.faceY);
        assertEquals(Brain.State.CROUCH, d.brain.state);
    }

    @Test
    void savingDuringAWindupGivesTheSameFight() {
        Harness a = awake(11, 8.2, Brain.State.AIM);
        a.idle(20);
        org.entos.fairlight.core.save.WorldSnapshot snap = org.entos.fairlight.core.save.WorldSnapshot.take(a.world, 0);
        Harness b = awake(11, 8.2, Brain.State.AIM);
        snap.applyTo(b.world);
        assertEquals(1, dragonOf(b).brain.limb, "the raised paw is saved");
        a.idle(120);
        b.idle(120);
        assertEquals(org.entos.fairlight.core.save.WorldSnapshot.take(a.world, 0).fingerprint(),
            org.entos.fairlight.core.save.WorldSnapshot.take(b.world, 0).fingerprint());
    }
}
