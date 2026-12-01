package org.entos.fairlight.audio;

/**
 * The room's echo (a small Schroeder reverb): four damped comb filters and two all-pass filters per side.
 * The room can change while sound plays; the echo then glides to the new room over half a second.
 */
public final class Reverb {
    private static final int[] COMBS = { 1116, 1188, 1277, 1356 }, ALLPASS = { 556, 441 };
    private static final int SPREAD = 23;
    private final float[][] combL = new float[4][], combR = new float[4][], apL = new float[2][], apR = new float[2][];
    private final int[] ci = new int[8], ai = new int[4];
    private final double[] lpL = new double[4], lpR = new double[4];
    private double feedback, damp, wet, tFeedback, tDamp, tWet;

    public Reverb(Room room) {
        for (int k = 0; k < 4; k++) {
            combL[k] = new float[COMBS[k]];
            combR[k] = new float[COMBS[k] + SPREAD];
        }
        for (int k = 0; k < 2; k++) {
            apL[k] = new float[ALLPASS[k]];
            apR[k] = new float[ALLPASS[k] + SPREAD];
        }
        target(room);
        feedback = tFeedback;
        damp = tDamp;
        wet = tWet;
    }

    /** Sets the room to glide towards. */
    public synchronized void target(Room room) {
        // the comb delays are about 27 ms; feedback g gives a fade of 60 dB in seconds when g^(seconds/0.027) = 0.001
        tFeedback = Math.min(0.94, Math.pow(0.001, 0.027 / Math.max(0.1, room.seconds())));
        tDamp = room.damp();
        tWet = room.wet();
    }

    public synchronized double wet() { return wet; }

    /** Adds the echo of send into the left and right buffers. */
    public synchronized void process(double[] send, double[] outL, double[] outR) {
        double k = 1.0 / (0.5 * SoundBank.rate() / send.length);
        feedback += (tFeedback - feedback) * Math.min(1, k * 4);
        damp += (tDamp - damp) * Math.min(1, k * 4);
        wet += (tWet - wet) * Math.min(1, k * 4);
        for (int i = 0; i < send.length; i++) {
            double in = send[i] * 0.3, l = 0, r = 0;
            for (int c = 0; c < 4; c++) {
                l += comb(combL[c], c, in, lpL, c);
                r += comb(combR[c], 4 + c, in, lpR, c);
            }
            for (int a = 0; a < 2; a++) {
                l = allpass(apL[a], a, l);
                r = allpass(apR[a], 2 + a, r);
            }
            outL[i] += l * 0.5;
            outR[i] += r * 0.5;
        }
    }

    private double comb(float[] buf, int idx, double in, double[] lp, int c) {
        int at = ci[idx];
        double y = buf[at];
        lp[c] = y * (1 - damp) + lp[c] * damp;
        buf[at] = (float) (in + lp[c] * feedback);
        ci[idx] = (at + 1) % buf.length;
        return y;
    }

    private double allpass(float[] buf, int idx, double in) {
        int at = ai[idx];
        double b = buf[at], y = -in + b;
        buf[at] = (float) (in + b * 0.5);
        ai[idx] = (at + 1) % buf.length;
        return y;
    }
}
