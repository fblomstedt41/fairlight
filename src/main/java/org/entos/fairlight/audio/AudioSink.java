package org.entos.fairlight.audio;

/** Where sounds go. The game knows only this. */
public interface AudioSink {
    /** Plays a sound once, in the middle. */
    void play(String cue, double volume);

    /** Plays a sound once, placed and pitched. */
    default void play(Sound s) { play(s.cue(), s.volume()); }

    /** Changes the background sound, fading from the old to the new. Null silences it. */
    void loop(String cue);

    /** Changes how the room sounds. */
    default void room(Room room) { }

    void setMuted(boolean muted);

    default void close() { }
}
