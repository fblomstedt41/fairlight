package org.entos.fairlight.audio;

/**
 * Measures a sound: how loud, how bright, how fast it starts and how long it rings, how much of it is bass.
 * Used to check each sound against what the thing it stands for sounds like.
 */
public record SoundAnalysis(double ms, double peakDb, double rmsDb, double loudDb, double centroidHz, double attackMs, double decayMs,
                            double lowShare, double crest, int firstSample, int lastSample) {

    /** Measures 16-bit mono samples at the given rate. */
    public static SoundAnalysis of(short[] s, int rate) {
        int n = s.length;
        double peak = 0, sum = 0;
        for (short v : s) {
            peak = Math.max(peak, Math.abs(v) / 32767.0);
            sum += (v / 32767.0) * (v / 32767.0);
        }
        double rms = Math.sqrt(sum / Math.max(1, n));
        // envelope in 5 ms windows
        int win = Math.max(1, rate / 200);
        int frames = Math.max(1, n / win);
        double[] env = new double[frames];
        for (int f = 0; f < frames; f++) {
            double e = 0;
            for (int i = f * win; i < Math.min(n, (f + 1) * win); i++) e += (s[i] / 32767.0) * (s[i] / 32767.0);
            env[f] = Math.sqrt(e / win);
        }
        int top = 0;
        for (int f = 1; f < frames; f++) if (env[f] > env[top]) top = f;
        int fall = top;
        while (fall < frames - 1 && env[fall] > env[top] * 0.1) fall++;
        // loudest 100 ms
        int span = Math.max(1, rate / 20);
        double best = 0, acc = 0;
        for (int i = 0; i < n; i++) {
            acc += (s[i] / 32767.0) * (s[i] / 32767.0);
            if (i >= span) acc -= (s[i - span] / 32767.0) * (s[i - span] / 32767.0);
            best = Math.max(best, acc);
        }
        double loud = Math.sqrt(best / Math.min(span, Math.max(1, n)));
        // spectrum, averaged over Hann windows of 2048 samples
        int size = 2048;
        double[] mag = new double[size / 2];
        int windows = 0;
        for (int start = 0; start + size <= Math.max(n, size); start += size / 2) {
            double[] re = new double[size], im = new double[size];
            for (int i = 0; i < size; i++) {
                int k = start + i;
                double v = k < n ? s[k] / 32767.0 : 0;
                re[i] = v * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / (size - 1)));
            }
            fft(re, im);
            for (int i = 0; i < size / 2; i++) mag[i] += Math.sqrt(re[i] * re[i] + im[i] * im[i]);
            windows++;
            if (start + size >= n) break;
        }
        double wsum = 0, fsum = 0, low = 0, all = 0;
        for (int i = 1; i < size / 2; i++) {
            double f = i * (double) rate / size, m = mag[i], p = m * m;
            wsum += m;
            fsum += m * f;
            all += p;
            if (f < 250) low += p;
        }
        return new SoundAnalysis(1000.0 * n / rate, db(peak), db(rms), db(loud), wsum == 0 ? 0 : fsum / wsum, top * 5.0, (fall - top) * 5.0,
            all == 0 ? 0 : low / all, rms == 0 ? 0 : peak / rms, n == 0 ? 0 : s[0], n == 0 ? 0 : s[n - 1]);
    }

    public static double db(double v) { return v <= 1e-9 ? -180 : 20 * Math.log10(v); }

    /** In-place radix-2 FFT. */
    static void fft(double[] re, double[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                double t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len, wr = Math.cos(ang), wi = Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                double cr = 1, ci = 0;
                for (int k = 0; k < len / 2; k++) {
                    int a = i + k, b = i + k + len / 2;
                    double tr = re[b] * cr - im[b] * ci, ti = re[b] * ci + im[b] * cr;
                    re[b] = re[a] - tr; im[b] = im[a] - ti;
                    re[a] += tr; im[a] += ti;
                    double nr = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr;
                    cr = nr;
                }
            }
        }
    }

    @Override
    public String toString() {
        return String.format("%6.0f ms  loud %5.1f dB  peak %5.1f dB  bright %5.0f Hz  attack %4.0f ms  ring %5.0f ms  bass %3.0f %%", ms, loudDb,
            peakDb, centroidHz, attackMs, decayMs, lowShare * 100);
    }
}
