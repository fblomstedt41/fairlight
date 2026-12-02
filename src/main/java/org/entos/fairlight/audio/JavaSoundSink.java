package org.entos.fairlight.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.List;

/**
 * Plays sound through the sound card, in stereo. A thread of its own mixes the sounds that are playing: each is
 * placed between the speakers, resampled for its pitch, and sent into the room's echo; the background fades
 * from one space to the next; a soft limiter keeps the sum from clipping.
 */
public final class JavaSoundSink implements AudioSink {
    private static final int CHUNK = 512, VOICES = 32;
    private static final double FADE = 0.6;

    private static final class Voice {
        final short[] data;
        final double gl, gr, rate, wet, volume;
        double at;

        Voice(short[] data, double volume, double pan, double rate, double wet) {
            this.data = data;
            this.volume = volume;
            double a = (Math.max(-1, Math.min(1, pan)) + 1) * Math.PI / 4;
            this.gl = Math.cos(a) * volume * Math.sqrt(2);
            this.gr = Math.sin(a) * volume * Math.sqrt(2);
            this.rate = rate;
            this.wet = wet;
        }
    }

    private final SoundBank bank;
    private final SourceDataLine line;
    private final List<Voice> voices = new ArrayList<>();
    private final java.util.Map<String, Integer> turn = new java.util.HashMap<>();
    private short[] loop, oldLoop;
    private int loopAt, oldLoopAt;
    private double loopMix = 1;
    private final Reverb reverb = new Reverb(Room.OUTSIDE);
    private volatile boolean muted;
    private volatile boolean running = true;

    public JavaSoundSink(SoundBank bank) throws LineUnavailableException {
        this.bank = bank;
        AudioFormat format = new AudioFormat(SoundBank.rate(), 16, 2, true, false);
        line = AudioSystem.getSourceDataLine(format);
        line.open(format, CHUNK * 4 * 8);
        line.start();
        Thread t = new Thread(this::run, "sound");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void play(String cue, double volume) { play(Sound.of(cue, volume)); }

    @Override
    public void play(Sound s) {
        short[][] all = bank.variants(s.cue());
        if (all == null) return;
        int v = s.variant();
        synchronized (voices) {
            if (v < 0) {
                v = turn.merge(s.cue(), 1, Integer::sum) % all.length;
            }
            Voice voice = new Voice(all[Math.min(v, all.length - 1)], s.volume(), s.pan(), s.rate(), s.wet());
            if (voices.size() >= VOICES) {
                // the quietest, then the oldest, gives way
                int give = 0;
                for (int i = 1; i < voices.size(); i++) {
                    Voice a = voices.get(i), b = voices.get(give);
                    if (a.volume < b.volume || (a.volume == b.volume && a.at > b.at)) give = i;
                }
                if (voices.get(give).volume > voice.volume) return;
                voices.remove(give);
            }
            voices.add(voice);
        }
    }

    @Override
    public void loop(String cue) {
        synchronized (voices) {
            short[] next = cue == null ? null : bank.get(cue);
            if (next == loop) return;
            oldLoop = loop;
            oldLoopAt = loopAt;
            loop = next;
            loopAt = 0;
            loopMix = 0;
        }
    }

    @Override
    public void room(Room room) { reverb.target(room); }

    @Override
    public void setMuted(boolean muted) { this.muted = muted; }

    @Override
    public void close() {
        running = false;
        line.stop();
        line.close();
    }

    private void run() {
        byte[] buf = new byte[CHUNK * 4];
        double[] l = new double[CHUNK], r = new double[CHUNK], send = new double[CHUNK];
        double fadeStep = 1.0 / (FADE * SoundBank.rate());
        while (running) {
            java.util.Arrays.fill(l, 0);
            java.util.Arrays.fill(r, 0);
            java.util.Arrays.fill(send, 0);
            synchronized (voices) {
                for (int i = 0; i < CHUNK; i++) {
                    loopMix = Math.min(1, loopMix + fadeStep);
                    double v = 0;
                    if (loop != null && loop.length > 0) {
                        v += loop[loopAt] / 32767.0 * Math.sqrt(loopMix);
                        loopAt = (loopAt + 1) % loop.length;
                    }
                    if (oldLoop != null && oldLoop.length > 0 && loopMix < 1) {
                        v += oldLoop[oldLoopAt] / 32767.0 * Math.sqrt(1 - loopMix);
                        oldLoopAt = (oldLoopAt + 1) % oldLoop.length;
                    }
                    l[i] += v;
                    r[i] += v;
                }
                double roomWet = reverb.wet();
                for (int k = voices.size() - 1; k >= 0; k--) {
                    Voice voice = voices.get(k);
                    double wet = voice.wet >= 0 ? voice.wet : roomWet;
                    for (int i = 0; i < CHUNK; i++) {
                        int at = (int) voice.at;
                        if (at + 1 >= voice.data.length) break;
                        double f = voice.at - at, s = (voice.data[at] * (1 - f) + voice.data[at + 1] * f) / 32767.0;
                        l[i] += s * voice.gl;
                        r[i] += s * voice.gr;
                        send[i] += s * voice.volume * wet;
                        voice.at += voice.rate;
                    }
                    if ((int) voice.at + 1 >= voice.data.length) voices.remove(k);
                }
            }
            reverb.process(send, l, r);
            for (int i = 0; i < CHUNK; i++) {
                int vl = (int) Math.round(limit(muted ? 0 : l[i] * 0.85) * 32767), vr = (int) Math.round(limit(muted ? 0 : r[i] * 0.85) * 32767);
                buf[4 * i] = (byte) vl;
                buf[4 * i + 1] = (byte) (vl >> 8);
                buf[4 * i + 2] = (byte) vr;
                buf[4 * i + 3] = (byte) (vr >> 8);
            }
            line.write(buf, 0, buf.length);
        }
    }

    /** A soft limiter: below 0.7 untouched, above it bent smoothly towards 1. */
    static double limit(double v) {
        double a = Math.abs(v);
        if (a <= 0.7) return v;
        return Math.signum(v) * (0.7 + 0.3 * Math.tanh((a - 0.7) / 0.3));
    }
}
