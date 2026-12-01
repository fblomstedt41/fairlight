package org.entos.fairlight.audio;

/** En tyst mottagare, för tester och för maskiner utan ljud. */
public final class NullSink implements AudioSink {
    @Override public void play(String cue, double volume) { }
    @Override public void loop(String cue) { }
    @Override public void setMuted(boolean muted) { }
}
