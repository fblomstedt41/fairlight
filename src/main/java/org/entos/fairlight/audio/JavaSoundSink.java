package org.entos.fairlight.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.List;

/** Spelar ljud genom datorns ljudkort. En egen tråd blandar de ljud som pågår. */
public final class JavaSoundSink implements AudioSink {
    private static final int CHUNK = 512;

    private static final class Voice {
        final short[] data;
        final double volume;
        int at;

        Voice(short[] data, double volume) {
            this.data = data;
            this.volume = volume;
        }
    }

    private final SoundBank bank;
    private final SourceDataLine line;
    private final List<Voice> voices = new ArrayList<>();
    private short[] loop;
    private int loopAt;
    private volatile boolean muted;
    private volatile boolean running = true;

    public JavaSoundSink(SoundBank bank) throws LineUnavailableException {
        this.bank = bank;
        AudioFormat format = new AudioFormat(Synth.RATE, 16, 1, true, false);
        line = AudioSystem.getSourceDataLine(format);
        line.open(format, CHUNK * 8);
        line.start();
        Thread t = new Thread(this::run, "ljud");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void play(String cue, double volume) {
        short[] data = bank.get(cue);
        if (data == null) return;
        synchronized (voices) {
            if (voices.size() < 24) voices.add(new Voice(data, volume));
        }
    }

    @Override
    public void loop(String cue) {
        synchronized (voices) {
            loop = cue == null ? null : bank.get(cue);
            loopAt = 0;
        }
    }

    @Override
    public void setMuted(boolean muted) { this.muted = muted; }

    @Override
    public void close() {
        running = false;
        line.stop();
        line.close();
    }

    private void run() {
        byte[] buf = new byte[CHUNK * 2];
        double[] mix = new double[CHUNK];
        while (running) {
            java.util.Arrays.fill(mix, 0);
            synchronized (voices) {
                if (loop != null && loop.length > 0) {
                    for (int i = 0; i < CHUNK; i++) {
                        mix[i] += loop[loopAt] / 32767.0;
                        loopAt = (loopAt + 1) % loop.length;
                    }
                }
                for (int v = voices.size() - 1; v >= 0; v--) {
                    Voice voice = voices.get(v);
                    for (int i = 0; i < CHUNK && voice.at < voice.data.length; i++, voice.at++) {
                        mix[i] += voice.data[voice.at] / 32767.0 * voice.volume;
                    }
                    if (voice.at >= voice.data.length) voices.remove(v);
                }
            }
            for (int i = 0; i < CHUNK; i++) {
                double s = muted ? 0 : Math.max(-1, Math.min(1, mix[i] * 0.8));
                int v = (int) Math.round(s * 32767);
                buf[2 * i] = (byte) v;
                buf[2 * i + 1] = (byte) (v >> 8);
            }
            line.write(buf, 0, buf.length);
        }
    }
}
