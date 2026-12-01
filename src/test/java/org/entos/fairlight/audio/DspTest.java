package org.entos.fairlight.audio;

import org.entos.fairlight.audio.dsp.Dsp;
import org.entos.fairlight.audio.dsp.Dsp.Wave;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Ljudets byggstenar: filtren gör det de ska, efterklangen avtar som rummet säger, och begränsaren klipper aldrig. */
class DspTest {
    private static double rms(float[] x, int from) {
        double s = 0;
        for (int i = from; i < x.length; i++) s += x[i] * x[i];
        return Math.sqrt(s / Math.max(1, x.length - from));
    }

    private static double db(double v) { return 20 * Math.log10(Math.max(1e-12, v)); }

    private static float[] tone(double hz) { return Dsp.osc(Wave.SINE, 300, t -> hz); }

    /** How much a filter changes a tone, in dB, after it has settled. */
    private static double through(java.util.function.UnaryOperator<float[]> f, double hz) {
        float[] in = tone(hz);
        int settle = in.length / 3;
        return db(rms(f.apply(in), settle)) - db(rms(in, settle));
    }

    @Test
    void filtersPassWhatTheyShouldAndStopTheRest() {
        assertEquals(0, through(x -> Dsp.lp(x, 2000), 200), 0.5, "lågpass släpper igenom det låga");
        assertTrue(through(x -> Dsp.lp(x, 1000), 4000) < -20, "lågpass dämpar två oktaver över med minst 20 dB");
        assertTrue(through(x -> Dsp.hp(x, 1000), 250) < -20, "högpass dämpar två oktaver under med minst 20 dB");
        assertEquals(0, through(x -> Dsp.band(x, 1000, 2), 1000), 1.0, "bandet släpper igenom sin mitt");
        assertTrue(through(x -> Dsp.band(x, 1000, 2), 8000) < -30, "bandet stoppar det långt ovanför, även brus");
        assertTrue(through(x -> Dsp.band(x, 1000, 2), 125) < -20, "bandet stoppar det långt nedanför");
    }

    @Test
    void aStruckThingRingsAtItsModesAndNeverAboveWhatCanBePlayed() {
        float[] low = Dsp.modal(1, 500, new Dsp.Mode[] { new Dsp.Mode(800, 1, 400) }, 0.2, 2000);
        float[] high = Dsp.modal(1, 500, new Dsp.Mode[] { new Dsp.Mode(30000, 1, 400) }, 0.2, 2000);
        // after the blow's click, a mode that cannot be played leaves silence instead of a folded false tone
        int after = Dsp.n(50);
        assertTrue(rms(low, after) > 0.05, "tonen klingar");
        assertTrue(rms(high, after) < 1e-4, "en ton över halva samplingstakten ska inte höras: " + rms(high, after));
        // the ring dies by about 60 dB over the mode's decay time
        float[] ring = Dsp.modal(1, 900, new Dsp.Mode[] { new Dsp.Mode(800, 1, 400) }, 0.2, 2000);
        double early = rms(java.util.Arrays.copyOfRange(ring, Dsp.n(20), Dsp.n(60)), 0), late = rms(java.util.Arrays.copyOfRange(ring, Dsp.n(400), Dsp.n(440)), 0);
        assertEquals(-57, db(late) - db(early), 6, "avklingningen följer tiden");
    }

    @Test
    void theEchoFadesAsTheRoomSays() {
        double small = echoTime(new Room(0.9, 0.3, 0.3)), large = echoTime(new Room(2.0, 0.3, 0.3));
        assertTrue(small > 0.3 && small < 1.6, "ett litet rum ekar kort: " + small);
        assertTrue(large > small * 1.6, "ett stort rum ekar längre: " + large + " mot " + small);
    }

    /** Seconds until an impulse's echo has fallen 40 dB below its start, scaled to a full 60 dB. */
    private static double echoTime(Room room) {
        Reverb r = new Reverb(room);
        int chunk = 512, chunks = SoundBank.rate() * 4 / chunk;
        double[] env = new double[chunks];
        double[] l = new double[chunk], rr = new double[chunk], send = new double[chunk];
        boolean differ = false;
        for (int c = 0; c < chunks; c++) {
            java.util.Arrays.fill(l, 0);
            java.util.Arrays.fill(rr, 0);
            java.util.Arrays.fill(send, 0);
            if (c == 0) send[0] = 1;
            r.process(send, l, rr);
            double e = 0;
            for (int i = 0; i < chunk; i++) {
                assertTrue(Double.isFinite(l[i]) && Double.isFinite(rr[i]));
                e += l[i] * l[i] + rr[i] * rr[i];
                differ |= Math.abs(l[i] - rr[i]) > 1e-6;
            }
            env[c] = Math.sqrt(e / chunk);
        }
        assertTrue(differ, "vänster och höger eko ska skilja sig, så rummet känns brett");
        int top = 0;
        for (int c = 0; c < chunks; c++) if (env[c] > env[top]) top = c;
        int c = top;
        while (c < chunks - 1 && db(env[c]) > db(env[top]) - 40) c++;
        return (c - top) * chunk / (double) SoundBank.rate() * 1.5;
    }

    @Test
    void theLimiterLeavesQuietSoundAloneAndNeverClips() {
        for (double v = -0.7; v <= 0.7; v += 0.01) assertEquals(v, JavaSoundSink.limit(v), 1e-12);
        double last = JavaSoundSink.limit(0.7);
        assertTrue(JavaSoundSink.limit(1.0) < 0.95, "full nivå böjs av, inte klipps");
        for (double v = 0.71; v < 20; v += 0.01) {
            double y = JavaSoundSink.limit(v);
            assertTrue(y <= 1 && y >= last, "begränsaren ska stiga mjukt mot 1 och aldrig gå över: " + v + " -> " + y);
            assertEquals(-y, JavaSoundSink.limit(-v), 1e-12);
            last = y;
        }
    }
}
