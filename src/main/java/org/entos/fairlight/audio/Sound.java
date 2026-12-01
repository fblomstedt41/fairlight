package org.entos.fairlight.audio;

/**
 * One sound to play: which, which variant (-1 lets the player pick the next in turn), how loud, where it sits
 * between the speakers (-1 left, 1 right), the playback rate (1 is as made; a little more is higher), and how
 * much of it goes into the room's echo.
 */
public record Sound(String cue, int variant, double volume, double pan, double rate, double wet) {
    public static Sound of(String cue, double volume) { return new Sound(cue, -1, volume, 0, 1, -1); }
}
