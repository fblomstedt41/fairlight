package org.entos.fairlight.audio;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.testkit.Harness;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Every event has a sound or an explicit none, and every sound meets the bar. */
class AudioTest {
    private static final SoundBank BANK = new SoundBank();

    static final class RecordingSink implements AudioSink {
        final List<String> played = new ArrayList<>();
        final List<Sound> sounds = new ArrayList<>();
        final List<String> loops = new ArrayList<>();
        @Override public void play(String cue, double volume) { played.add(cue); }
        @Override public void play(Sound s) { sounds.add(s); played.add(s.cue()); }
        @Override public void loop(String cue) { loops.add(cue); }
        @Override public void setMuted(boolean muted) { }
    }

    private static GameEvent blank(Class<?> type) throws Exception {
        RecordComponent[] rc = type.getRecordComponents();
        Class<?>[] types = Arrays.stream(rc).map(RecordComponent::getType).toArray(Class<?>[]::new);
        Object[] args = new Object[rc.length];
        for (int i = 0; i < rc.length; i++) {
            args[i] = types[i] == int.class ? (Object) 0 : types[i] == double.class ? (Object) 0.0
                : types[i] == boolean.class ? (Object) false : "";
        }
        Constructor<?> c = type.getDeclaredConstructor(types);
        return (GameEvent) c.newInstance(args);
    }

    @Test
    void everyKindOfEventHasARule() throws Exception {
        for (Class<?> type : GameEvent.class.getPermittedSubclasses()) {
            String cue = AudioDirector.cueFor(blank(type), 0);
            assertNotNull(cue, type.getSimpleName());
            if (!cue.isEmpty() && !cue.equals("dragon_")) assertNotNull(BANK.get(cue), "no sound " + cue + " for " + type.getSimpleName());
        }
    }

    @Test
    void everyVariantPointsAtAnExistingSound() {
        List<GameEvent> events = new ArrayList<>();
        for (String what : List.of("wake", "inhale", "fire", "crouch", "charge", "thud", "stunned", "tail", "tail_coil", "claw_raise", "claw", "rage", "death",
            "takeoff", "flap", "strafe", "land")) {
            events.add(new GameEvent.Dragon(what));
        }
        for (String how : List.of("key", "bolt", "mechanism", "hand")) events.add(new GameEvent.DoorOpened(1, how));
        for (String kind : List.of("player", "dragon", "hound", "guard", "captain")) events.add(new GameEvent.Hit(1, 2, 1, kind));
        for (String s : List.of("grass", "dirt", "plank", "earth", "ash", "burnt", "cobble", "flagstone", "chapel", "step", "crate")) {
            events.add(new GameEvent.Footstep(0, s));
        }
        events.add(new GameEvent.Landed(0, 0.5, "plank"));
        events.add(new GameEvent.Landed(0, 2.0, "plank"));
        events.add(new GameEvent.Died(3, "hound"));
        events.add(new GameEvent.Died(3, "guard"));
        events.add(new GameEvent.Hurt(0, 2, "fall"));
        for (String m : List.of("wood", "stone", "metal")) events.add(new GameEvent.Struck(0, 4, m));
        for (GameEvent e : events) {
            String cue = AudioDirector.cueFor(e, 0);
            assertFalse(cue.isEmpty(), "silent: " + e);
            assertNotNull(BANK.get(cue), "no sound " + cue + " for " + e);
        }
        assertEquals("", AudioDirector.cueFor(new GameEvent.Dragon("rest"), 0));
        assertEquals("", AudioDirector.cueFor(new GameEvent.Footstep(7, "grass"), 0, null), "without the world the steps have no owner");
        assertEquals("", AudioDirector.cueFor(new GameEvent.Hurt(0, 2, "guard"), 0), "the hit already makes a sound");
        for (SpaceKind k : SpaceKind.values()) {
            for (boolean night : new boolean[] { false, true }) {
                assertNotNull(BANK.get(AudioDirector.ambienceFor(k, "grass", night)), k.name());
                assertNotNull(BANK.get(AudioDirector.ambienceFor(k, "burnt", night)), k.name());
            }
        }
        assertNotEquals(AudioDirector.ambienceFor(SpaceKind.FOREST, "grass", false), AudioDirector.ambienceFor(SpaceKind.FOREST, "grass", true), "the forest sounds different at night");
    }

    @Test
    void everySoundIsAudibleCleanAndTheSameEveryTime() {
        SoundBank again = new SoundBank();
        assertTrue(BANK.all().size() >= 50, "too few sounds: " + BANK.all().size());
        for (Map.Entry<String, short[]> e : BANK.all().entrySet()) {
            String name = e.getKey();
            short[] d = e.getValue();
            assertArrayEquals(d, again.get(name), name + " should come out the same every time");
            double ms = d.length * 1000.0 / SoundBank.rate();
            assertTrue(ms >= 20 && ms <= 9000, name + " has an unreasonable length: " + ms);
            double sum = 0, sq = 0;
            int peak = 0;
            for (short v : d) {
                sum += v;
                sq += (double) v * v;
                peak = Math.max(peak, Math.abs(v));
            }
            double rms = Math.sqrt(sq / d.length) / 32767, mean = Math.abs(sum / d.length) / 32767;
            assertTrue(rms > 0.004, name + " is too quiet: " + rms);
            assertTrue(peak <= 0.98 * 32767 + 1, name + " clips: " + peak);
            assertTrue(mean < 0.03, name + " has a DC offset: " + mean);
            if (!name.startsWith("amb_")) {
                assertTrue(Math.abs(d[0]) < 2500 && Math.abs(d[d.length - 1]) < 2500, name + " starts or ends with a click");
            }
        }
    }

    @Test
    void theSameSoundIsNotRepeatedTooFast() {
        RecordingSink sink = new RecordingSink();
        AudioDirector dir = new AudioDirector(sink);
        for (long t = 0; t < 60; t++) dir.handle(List.of(new GameEvent.Footstep(0, "grass")), 0, t);
        assertEquals(8, sink.played.size(), "at most one step every eighth frame");
        dir.handle(List.of(new GameEvent.Jumped(0), new GameEvent.Jumped(0)), 0, 100);
        assertEquals(9, sink.played.size());
        dir.ambience("amb_room");
        dir.ambience("amb_room");
        dir.ambience(null);
        assertEquals(Arrays.asList("amb_room", null), sink.loops, "the ambience is switched only when it changes");
    }

    private static Harness swingAt(String kind) {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.COURTYARD, 0, 0, 12, 12, 0, 4, 2.25);
        Body p = b.player(5, 6, 0);
        if (kind != null) b.thing(kind, 6.2, 6, 0);
        else p.x = 0.6;
        Harness h = new Harness(b.build());
        h.world.inventory.hasSword = true;
        h.player().facing = kind == null ? Dir8.W : Dir8.E;
        h.tap(Button.ATTACK).idle(30);
        return h;
    }

    @Test
    void theSwordSoundsAfterWhatItStrikes() {
        for (String[] c : new String[][] { { "crate", "wood", "strike_wood" }, { "anvil", "metal", "strike_metal" }, { "stoneblock", "stone", "strike_stone" },
            { null, "stone", "strike_stone" } }) {
            Harness h = swingAt(c[0]);
            List<GameEvent.Struck> s = h.all(GameEvent.Struck.class);
            assertEquals(1, s.size(), "a blow against " + (c[0] == null ? "the wall" : c[0]) + " is heard once");
            assertEquals(c[1], s.get(0).material(), String.valueOf(c[0]));
            assertEquals(c[2], AudioDirector.cueFor(s.get(0), h.world.playerId, h.world));
        }
        assertEquals(0, swingAt("crate").count(GameEvent.Hit.class), "the wood takes no damage");
    }

    @Test
    void soundsArePlacedWhereTheyHappenAndFainterFarAway() {
        WorldBuilder b = new WorldBuilder();
        b.room("A", SpaceKind.COURTYARD, 0, 0, 30, 30, 0, 4, 2.25);
        b.player(10, 10, 0);
        Body near = b.enemy("guard", 11, 10, 0), far = b.enemy("guard", 22, 10, 0), left = b.enemy("guard", 10, 14, 0);
        var w = b.build();
        RecordingSink sink = new RecordingSink();
        AudioDirector dir = new AudioDirector(sink);
        dir.handle(List.of(new GameEvent.Footstep(near.id, "flagstone")), w);
        w.tick += 20;
        dir.handle(List.of(new GameEvent.Footstep(far.id, "flagstone")), w);
        w.tick += 20;
        dir.handle(List.of(new GameEvent.Footstep(left.id, "flagstone")), w);
        w.tick += 20;
        dir.handle(List.of(new GameEvent.Footstep(w.playerId, "plank")), w);
        assertEquals(List.of("step_armour", "step_armour", "step_armour", "step_wood"), sink.played, "guards sound in armour, Tyra by the floor");
        Sound a = sink.sounds.get(0), bFar = sink.sounds.get(1), c = sink.sounds.get(2), own = sink.sounds.get(3);
        assertTrue(bFar.volume() < a.volume() * 0.5, "far away sounds fainter");
        assertTrue(a.pan() > 0.05 && c.pan() < -0.05, "right of the screen sounds right, left sounds left");
        assertEquals(0, own.pan(), 1e-9, "Tyra's own steps sound in the centre");
        assertTrue(Math.abs(own.rate() - 1) <= 0.04 && own.rate() != 1, "the steps vary a little in pitch");
    }
}
