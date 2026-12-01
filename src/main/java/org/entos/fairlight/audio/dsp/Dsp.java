package org.entos.fairlight.audio.dsp;

import java.util.function.DoubleUnaryOperator;

/**
 * Building blocks for sound, on float buffers at 44 100 samples a second: coloured noise, oscillators, filters,
 * envelopes, struck materials (modal synthesis), grains, formants and saturation. Every function is pure and
 * seeded, so a sound comes out the same every time.
 */
public final class Dsp {
    public static final int RATE = 44100;

    private Dsp() { }

    public static int n(double ms) { return (int) Math.round(ms * RATE / 1000.0); }

    public static float[] silence(double ms) { return new float[n(ms)]; }

    // ---- noise ------------------------------------------------------------------------

    /** A seeded random source, the same sequence every time. */
    public static final class Rng {
        private long s;

        public Rng(long seed) { s = seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L; if (s == 0) s = 1; }

        public double next() {
            s ^= s << 13;
            s ^= s >>> 7;
            s ^= s << 17;
            return ((s >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
        }

        public double between(double a, double b) { return a + (b - a) * next(); }
    }

    public enum Colour { WHITE, PINK, BROWN }

    public static float[] noise(long seed, double ms, Colour c) {
        Rng r = new Rng(seed);
        float[] out = new float[n(ms)];
        double b0 = 0, b1 = 0, b2 = 0, brown = 0;
        for (int i = 0; i < out.length; i++) {
            double w = r.next() * 2 - 1;
            switch (c) {
                case WHITE -> out[i] = (float) w;
                case PINK -> {
                    // Paul Kellet's economy filter
                    b0 = 0.99765 * b0 + w * 0.0990460;
                    b1 = 0.96300 * b1 + w * 0.2965164;
                    b2 = 0.57000 * b2 + w * 1.0526913;
                    out[i] = (float) ((b0 + b1 + b2 + w * 0.1848) * 0.25);
                }
                case BROWN -> {
                    brown = (brown + 0.02 * w) / 1.02;
                    out[i] = (float) (brown * 3.5);
                }
            }
        }
        return out;
    }

    // ---- oscillators ------------------------------------------------------------------

    public enum Wave { SINE, SAW, TRI, PULSE }

    /** An oscillator whose frequency in hertz follows a function of time in seconds. */
    public static float[] osc(Wave w, double ms, DoubleUnaryOperator hz) {
        float[] out = new float[n(ms)];
        double ph = 0;
        for (int i = 0; i < out.length; i++) {
            double f = hz.applyAsDouble(i / (double) RATE), dt = f / RATE;
            ph += dt;
            ph -= Math.floor(ph);
            double v;
            switch (w) {
                case SINE -> v = Math.sin(2 * Math.PI * ph);
                case TRI -> v = 4 * Math.abs(ph - 0.5) - 1;
                case SAW -> v = 2 * ph - 1 - blep(ph, dt);
                default -> v = (ph < 0.5 ? 1 : -1) + blep(ph, dt) - blep((ph + 0.5) % 1, dt);
            }
            out[i] = (float) v;
        }
        return out;
    }

    /** Smooths the jump of a saw or pulse so it does not alias (polyBLEP). */
    private static double blep(double t, double dt) {
        if (dt <= 0) return 0;
        if (t < dt) { t /= dt; return t + t - t * t - 1; }
        if (t > 1 - dt) { t = (t - 1) / dt; return t * t + t + t + 1; }
        return 0;
    }

    public static DoubleUnaryOperator glide(double f0, double f1, double ms) {
        double len = ms / 1000;
        return t -> f0 * Math.pow(f1 / f0, Math.min(1, t / len));
    }

    // ---- filters ----------------------------------------------------------------------

    public enum Pass { LOW, HIGH, BAND, PEAK, NOTCH }

    /** A biquad filter (the audio cookbook's) at a fixed frequency. */
    public static float[] filter(float[] x, Pass p, double hz, double q) { return filter(x, p, t -> hz, q, 0); }

    public static float[] filter(float[] x, Pass p, double hz, double q, double gainDb) { return filter(x, p, t -> hz, q, gainDb); }

    /** A biquad whose frequency follows a function of time in seconds; the coefficients are updated every 32 samples. */
    public static float[] filter(float[] x, Pass p, DoubleUnaryOperator hz, double q, double gainDb) {
        float[] out = new float[x.length];
        double b0 = 0, b1 = 0, b2 = 0, a1 = 0, a2 = 0, x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        for (int i = 0; i < x.length; i++) {
            if ((i & 31) == 0) {
                double f = Math.max(10, Math.min(RATE * 0.45, hz.applyAsDouble(i / (double) RATE)));
                double w = 2 * Math.PI * f / RATE, cs = Math.cos(w), sn = Math.sin(w), alpha = sn / (2 * q), A = Math.pow(10, gainDb / 40);
                double c0, c1, c2, d0, d1, d2;
                switch (p) {
                    case LOW -> { c0 = (1 - cs) / 2; c1 = 1 - cs; c2 = (1 - cs) / 2; d0 = 1 + alpha; d1 = -2 * cs; d2 = 1 - alpha; }
                    case HIGH -> { c0 = (1 + cs) / 2; c1 = -(1 + cs); c2 = (1 + cs) / 2; d0 = 1 + alpha; d1 = -2 * cs; d2 = 1 - alpha; }
                    case BAND -> { c0 = alpha; c1 = 0; c2 = -alpha; d0 = 1 + alpha; d1 = -2 * cs; d2 = 1 - alpha; }
                    case NOTCH -> { c0 = 1; c1 = -2 * cs; c2 = 1; d0 = 1 + alpha; d1 = -2 * cs; d2 = 1 - alpha; }
                    default -> {
                        c0 = 1 + alpha * A; c1 = -2 * cs; c2 = 1 - alpha * A; d0 = 1 + alpha / A; d1 = -2 * cs; d2 = 1 - alpha / A;
                    }
                }
                b0 = c0 / d0; b1 = c1 / d0; b2 = c2 / d0; a1 = d1 / d0; a2 = d2 / d0;
            }
            double v = x[i], y = b0 * v + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = v; y2 = y1; y1 = y;
            out[i] = (float) y;
        }
        return out;
    }

    public static float[] lp(float[] x, double hz) { return filter(x, Pass.LOW, hz, 0.707); }

    public static float[] hp(float[] x, double hz) { return filter(x, Pass.HIGH, hz, 0.707); }

    public static float[] bp(float[] x, double hz, double q) { return filter(x, Pass.BAND, hz, q); }

    /** A band of a sound with the part far above it taken away as well: a band-pass alone lets white noise hiss through. */
    public static float[] band(float[] x, double hz, double q) { return lp(filter(x, Pass.BAND, hz, q), hz * 2.2); }

    // ---- envelopes --------------------------------------------------------------------

    /** Multiplies by a curve that rises over attack and then falls exponentially, by 60 dB over decay (milliseconds). */
    public static float[] ad(float[] x, double attackMs, double decayMs) {
        float[] out = new float[x.length];
        double a = Math.max(1, n(attackMs)), k = Math.log(1000) / Math.max(1, n(decayMs));
        for (int i = 0; i < x.length; i++) {
            double rise = i < a ? 0.5 - 0.5 * Math.cos(Math.PI * i / a) : 1;
            double fall = i < a ? 1 : Math.exp(-k * (i - a));
            out[i] = (float) (x[i] * rise * fall);
        }
        return out;
    }

    /** Multiplies by a curve given as a function of time in seconds. */
    public static float[] shape(float[] x, DoubleUnaryOperator gain) {
        float[] out = new float[x.length];
        for (int i = 0; i < x.length; i++) out[i] = (float) (x[i] * gain.applyAsDouble(i / (double) RATE));
        return out;
    }

    /** Fades the first and last milliseconds in and out, so a sound never starts or stops with a click. */
    public static float[] fade(float[] x, double inMs, double outMs) {
        float[] out = x.clone();
        int a = Math.min(x.length / 2, n(inMs)), b = Math.min(x.length / 2, n(outMs));
        for (int i = 0; i < a; i++) out[i] *= (float) (0.5 - 0.5 * Math.cos(Math.PI * i / a));
        for (int i = 0; i < b; i++) out[x.length - 1 - i] *= (float) (0.5 - 0.5 * Math.cos(Math.PI * i / b));
        return out;
    }

    public static float[] gain(float[] x, double g) {
        float[] out = new float[x.length];
        for (int i = 0; i < x.length; i++) out[i] = (float) (x[i] * g);
        return out;
    }

    /** Soft saturation: warmth and weight for roars and blows. */
    public static float[] warm(float[] x, double drive) {
        float[] out = new float[x.length];
        double norm = Math.tanh(drive);
        for (int i = 0; i < x.length; i++) out[i] = (float) (Math.tanh(x[i] * drive) / norm);
        return out;
    }

    // ---- combining --------------------------------------------------------------------

    /** Adds b into a, starting at the given time and scaled; grows a if needed. */
    public static float[] mix(float[] a, float[] b, double atMs, double g) {
        int at = n(atMs), len = Math.max(a.length, at + b.length);
        float[] out = a.length >= len ? a : java.util.Arrays.copyOf(a, len);
        for (int i = 0; i < b.length; i++) out[at + i] += (float) (b[i] * g);
        return out;
    }

    public static float[] concat(float[]... parts) {
        int len = 0;
        for (float[] p : parts) len += p.length;
        float[] out = new float[len];
        int at = 0;
        for (float[] p : parts) { System.arraycopy(p, 0, out, at, p.length); at += p.length; }
        return out;
    }

    // ---- struck things ----------------------------------------------------------------

    /** One resonance of a struck thing: frequency, loudness and the time it takes to die away by 60 dB. */
    public record Mode(double hz, double amp, double decayMs) { }

    /**
     * A struck object (modal synthesis): an excitation rings a set of damped resonances. The excitation is a
     * short burst of noise; its length and brightness say how hard and how sharp the blow is.
     */
    public static float[] modal(long seed, double ms, Mode[] modes, double hitMs, double hitBright) {
        int len = n(ms);
        float[] out = new float[len];
        Rng r = new Rng(seed);
        for (Mode m : modes) {
            // each mode is slightly detuned, as no two blows are the same; a struck resonance starts from rest, at phase 0
            double f = m.hz() * (1 + (r.next() - 0.5) * 0.012), ph = 0;
            // a mode above what the sound can carry would fold back as a false tone; very high ones fade in the air
            if (f >= RATE * 0.45) continue;
            double amp = m.amp() * (f > 8000 ? 8000 / f : 1);
            double k = Math.log(1000) / Math.max(1, n(m.decayMs())), w = 2 * Math.PI * f / RATE;
            for (int i = 0; i < len; i++) out[i] += (float) (amp * Math.sin(ph + w * i) * Math.exp(-k * i));
        }
        // the blow itself: a click whose colour is the contact
        float[] hit = ad(lp(filter(noise(seed + 77, hitMs * 3, Colour.WHITE), Pass.BAND, hitBright, 0.8), hitBright * 1.8), 0.2, hitMs);
        out = mix(out, hit, 0, 0.6);
        // the modes fade by themselves; only the very end is faded so a cut never clicks
        return fade(out, 0.3, Math.min(ms * 0.3, 80));
    }

    /** Resonances from base frequencies, ratios, loudness falling with order, and decay times scaled per mode. */
    public static Mode[] modes(double base, double[] ratios, double decayMs, double decaySlope) {
        Mode[] m = new Mode[ratios.length];
        for (int i = 0; i < ratios.length; i++) {
            m[i] = new Mode(base * ratios[i], 1 / (1 + i * 0.55), decayMs / (1 + i * decaySlope));
        }
        return m;
    }

    // ---- grains -----------------------------------------------------------------------

    /** A grain made for the given index (its random source and its time). */
    public interface Grain { float[] make(Rng r, int index); }

    /** Many short sounds strewn over a span: crackle, gravel, rattling chain, rustling paper. */
    public static float[] grains(long seed, double ms, int count, double spreadMs, Grain g) {
        Rng r = new Rng(seed);
        float[] out = new float[n(ms)];
        for (int i = 0; i < count; i++) {
            double at = Math.pow(r.next(), 1.0) * spreadMs;
            out = mix(out, g.make(r, i), at, 1);
        }
        return java.util.Arrays.copyOf(out, Math.max(out.length, n(ms)));
    }

    // ---- voices -----------------------------------------------------------------------

    /** A voice: a source shaped by formants (resonances of a throat), each {hz, q, gain}. */
    public static float[] formants(float[] source, double[][] f) {
        float[] out = new float[source.length];
        for (double[] k : f) {
            float[] b = filter(source, Pass.BAND, k[0], k[1]);
            for (int i = 0; i < out.length; i++) out[i] += (float) (b[i] * k[2]);
        }
        return out;
    }

    /** Formants that move over time: each {hz at start, hz at end, q, gain}. */
    public static float[] formantsGliding(float[] source, double ms, double[][] f) {
        float[] out = new float[source.length];
        for (double[] k : f) {
            float[] b = filter(source, Pass.BAND, glide(k[0], k[1], ms), k[2], 0);
            for (int i = 0; i < out.length; i++) out[i] += (float) (b[i] * k[3]);
        }
        return out;
    }

    /** Scales a sound so its loudest 50 ms sit at the given level (dB below full scale). */
    public static float[] level(float[] x, double db) {
        int span = Math.max(1, n(50));
        double best = 0, acc = 0;
        for (int i = 0; i < x.length; i++) {
            acc += x[i] * x[i];
            if (i >= span) acc -= x[i - span] * x[i - span];
            best = Math.max(best, acc);
        }
        double rms = Math.sqrt(best / Math.min(span, Math.max(1, x.length)));
        if (rms < 1e-9) return x;
        double g = Math.pow(10, db / 20) / rms;
        // never let the peak go past full scale
        double peak = 0;
        for (float v : x) peak = Math.max(peak, Math.abs(v));
        if (peak * g > 0.95) g = 0.95 / peak;
        return gain(x, g);
    }

    /** To 16-bit samples, clamped. */
    public static short[] pcm(float[] x) {
        short[] out = new short[x.length];
        for (int i = 0; i < x.length; i++) out[i] = (short) Math.round(Math.max(-0.98, Math.min(0.98, x[i])) * 32767);
        return out;
    }

    /** Crossfades the end of a sound into its start so it loops without a seam. */
    public static float[] loop(float[] x, double fadeMs) {
        int f = Math.min(n(fadeMs), x.length / 2);
        float[] out = new float[x.length - f];
        for (int i = 0; i < out.length; i++) {
            if (i < f) {
                double t = i / (double) f, a = Math.sqrt(t), b = Math.sqrt(1 - t);
                out[i] = (float) (x[i] * a + x[out.length + i] * b);
            } else out[i] = x[i];
        }
        return out;
    }
}
