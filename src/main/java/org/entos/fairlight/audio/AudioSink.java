package org.entos.fairlight.audio;

/** Dit ljuden skickas. Spelet känner bara det här gränssnittet. */
public interface AudioSink {
    /** Spelar ett ljud en gång. */
    void play(String cue, double volume);

    /** Byter bakgrundsljud. Null tystar bakgrunden. */
    void loop(String cue);

    void setMuted(boolean muted);

    default void close() { }
}
