package org.entos.fairlight.audio;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.model.SpaceKind;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Varje händelse har ett ljud eller ett uttalat inget, och varje ljud håller måttet. */
class AudioTest {
    private static final SoundBank BANK = new SoundBank();

    static final class RecordingSink implements AudioSink {
        final List<String> played = new ArrayList<>();
        final List<String> loops = new ArrayList<>();
        @Override public void play(String cue, double volume) { played.add(cue); }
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
            if (!cue.isEmpty() && !cue.equals("dragon_")) assertNotNull(BANK.get(cue), "ljudet " + cue + " saknas för " + type.getSimpleName());
        }
    }

    @Test
    void everyVariantPointsAtAnExistingSound() {
        List<GameEvent> events = new ArrayList<>();
        for (String what : List.of("wake", "inhale", "fire", "crouch", "charge", "thud", "stunned", "tail", "tail_coil", "claw_raise", "claw", "rage", "death")) {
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
        for (GameEvent e : events) {
            String cue = AudioDirector.cueFor(e, 0);
            assertFalse(cue.isEmpty(), "tyst: " + e);
            assertNotNull(BANK.get(cue), "ljudet " + cue + " saknas för " + e);
        }
        assertEquals("", AudioDirector.cueFor(new GameEvent.Dragon("rest"), 0));
        assertEquals("", AudioDirector.cueFor(new GameEvent.Footstep(7, "grass"), 0), "bara spelarens steg hörs");
        assertEquals("", AudioDirector.cueFor(new GameEvent.Hurt(0, 2, "guard"), 0), "träffen ger redan ljud");
        for (SpaceKind k : SpaceKind.values()) {
            assertNotNull(BANK.get(AudioDirector.ambienceFor(k, "grass")), k.name());
            assertNotNull(BANK.get(AudioDirector.ambienceFor(k, "burnt")), k.name());
        }
    }

    @Test
    void everySoundIsAudibleCleanAndTheSameEveryTime() {
        SoundBank again = new SoundBank();
        assertTrue(BANK.all().size() >= 50, "för få ljud: " + BANK.all().size());
        for (Map.Entry<String, short[]> e : BANK.all().entrySet()) {
            String name = e.getKey();
            short[] d = e.getValue();
            assertArrayEquals(d, again.get(name), name + " ska bli likadant varje gång");
            double ms = d.length * 1000.0 / Synth.RATE;
            assertTrue(ms >= 20 && ms <= 9000, name + " har orimlig längd: " + ms);
            double sum = 0, sq = 0;
            int peak = 0;
            for (short v : d) {
                sum += v;
                sq += (double) v * v;
                peak = Math.max(peak, Math.abs(v));
            }
            double rms = Math.sqrt(sq / d.length) / 32767, mean = Math.abs(sum / d.length) / 32767;
            assertTrue(rms > 0.004, name + " är för tyst: " + rms);
            assertTrue(peak <= 0.98 * 32767 + 1, name + " klipper: " + peak);
            assertTrue(mean < 0.03, name + " ligger snett: " + mean);
            if (!name.startsWith("amb_")) {
                assertTrue(Math.abs(d[0]) < 2500 && Math.abs(d[d.length - 1]) < 2500, name + " börjar eller slutar med ett knäpp");
            }
        }
    }

    @Test
    void theSameSoundIsNotRepeatedTooFast() {
        RecordingSink sink = new RecordingSink();
        AudioDirector dir = new AudioDirector(sink);
        for (long t = 0; t < 60; t++) dir.handle(List.of(new GameEvent.Footstep(0, "grass")), 0, t);
        assertEquals(8, sink.played.size(), "högst ett steg var åttonde bildruta");
        dir.handle(List.of(new GameEvent.Jumped(0), new GameEvent.Jumped(0)), 0, 100);
        assertEquals(9, sink.played.size());
        dir.ambience("amb_room");
        dir.ambience("amb_room");
        dir.ambience(null);
        assertEquals(Arrays.asList("amb_room", null), sink.loops, "bakgrunden byts bara när den ändras");
    }
}
