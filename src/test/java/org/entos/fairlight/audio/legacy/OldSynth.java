package org.entos.fairlight.audio.legacy;

/** Sound synthesis: short sounds are built from computed tones and noise, the same every time. */
public final class OldSynth {
    public static final int RATE = 22050;

    public enum Wave { SINE, SQUARE, SAW, TRI, NOISE }

    /**
     * A piece of sound. The pitch glides from f0 to f1 hertz. The volume rises during attack
     * and falls during release, in milliseconds. lowpass between 0 and 1 damps the treble, 0 is no damping.
     */
    public record Seg(Wave wave, double f0, double f1, double ms, double vol, double attack, double release, double lowpass) {
        public static Seg tone(Wave w, double f0, double f1, double ms, double vol) { return new Seg(w, f0, f1, ms, vol, 4, ms * 0.6, 0); }
        public static Seg noise(double ms, double vol, double lowpass) { return new Seg(Wave.NOISE, 0, 0, ms, vol, 3, ms * 0.7, lowpass); }
        public static Seg rest(double ms) { return new Seg(Wave.SINE, 0, 0, ms, 0, 0, 0, 0); }
    }

    private OldSynth() { }

    public static short[] render(long seed, Seg... segs) {
        int total = 0;
        for (Seg s : segs) total += samples(s.ms());
        short[] out = new short[total];
        int at = 0;
        long rng = seed * 0x9E3779B97F4A7C15L + 0x1234567;
        for (Seg s : segs) {
            int n = samples(s.ms());
            double phase = 0, lp = 0;
            int a = Math.max(1, samples(s.attack())), r = Math.max(1, samples(s.release()));
            for (int i = 0; i < n; i++) {
                double t = n <= 1 ? 0 : i / (double) (n - 1);
                double freq = s.f0() + (s.f1() - s.f0()) * t;
                phase += freq / RATE;
                double v;
                switch (s.wave()) {
                    case SINE -> v = Math.sin(2 * Math.PI * phase);
                    case SQUARE -> v = phase % 1.0 < 0.5 ? 0.7 : -0.7;
                    case SAW -> v = 2 * (phase % 1.0) - 1;
                    case TRI -> v = 4 * Math.abs(phase % 1.0 - 0.5) - 1;
                    default -> {
                        rng ^= rng << 13;
                        rng ^= rng >>> 7;
                        rng ^= rng << 17;
                        v = (rng & 0xffff) / 32768.0 - 1.0;
                    }
                }
                if (s.lowpass() > 0) {
                    lp += (v - lp) * (1 - s.lowpass());
                    v = lp * (1 + s.lowpass() * 2);
                }
                double env = Math.min(1, i / (double) a) * Math.min(1, (n - 1 - i) / (double) r);
                out[at + i] = clamp(v * env * s.vol());
            }
            at += n;
        }
        return out;
    }

    public static int samples(double ms) { return (int) Math.round(ms * RATE / 1000.0); }

    private static short clamp(double v) { return (short) Math.round(Math.max(-0.98, Math.min(0.98, v)) * 32767); }

    /** Layers several sounds on top of each other. */
    public static short[] mix(short[]... parts) {
        int n = 0;
        for (short[] p : parts) n = Math.max(n, p.length);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            double v = 0;
            for (short[] p : parts) if (i < p.length) v += p[i] / 32767.0;
            out[i] = clamp(v);
        }
        return out;
    }

    public static short[] concat(short[]... parts) {
        int n = 0;
        for (short[] p : parts) n += p.length;
        short[] out = new short[n];
        int at = 0;
        for (short[] p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }
        return out;
    }

    /** A melody: pairs of pitch in hertz and length in milliseconds. Zero hertz is a rest. */
    public static short[] melody(Wave wave, double vol, double... pairs) {
        Seg[] segs = new Seg[pairs.length / 2];
        for (int i = 0; i < segs.length; i++) {
            double f = pairs[2 * i], ms = pairs[2 * i + 1];
            segs[i] = f == 0 ? Seg.rest(ms) : new Seg(wave, f, f, ms, vol, 6, ms * 0.35, 0);
        }
        return render(7, segs);
    }

    /** Makes a sound that can loop without a seam: the end is faded into the start. */
    public static short[] loopable(short[] in, double fadeMs) {
        int f = Math.min(samples(fadeMs), in.length / 2);
        short[] out = new short[in.length - f];
        for (int i = 0; i < out.length; i++) {
            if (i < f) {
                double t = i / (double) f;
                out[i] = (short) Math.round(in[i] * t + in[out.length + i] * (1 - t));
            } else {
                out[i] = in[i];
            }
        }
        return out;
    }
}
