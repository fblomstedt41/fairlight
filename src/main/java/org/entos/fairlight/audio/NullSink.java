package org.entos.fairlight.audio;

/** A silent sink, for tests and for machines without sound. */
public final class NullSink implements AudioSink {
    @Override public void play(String cue, double volume) { }
    @Override public void loop(String cue) { }
    @Override public void setMuted(boolean muted) { }
}
