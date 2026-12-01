package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;

/** En sak att rita: en låda med en bildnyckel. */
public record DrawItem(Kind kind, Bounds3D box, String sprite, int bodyId, Dir8 facing, String state, long phase,
                       int flags) {
    public enum Kind { FLOOR, WALL, PLINTH, FRAME, BARS, BODY, DOOR, HATCH, EFFECT }

    /** The item never moves, so its picture can be drawn once and kept. */
    public static final int STILL = 1;
    /** The item is the player. */
    public static final int PLAYER = 2;
    /** A figure just hurt is tinted red, fading: the strength 0..15 sits in these bits of the flags. */
    public static final int TINT_SHIFT = 8, TINT_MASK = 15 << TINT_SHIFT;
    /** A figure carrying a lit lantern. */
    public static final int LANTERN = 8;
    /** The player carries the sword. */
    public static final int SWORD = 16;
    /** A loose thing that can be picked up: it glints now and then. */
    public static final int LOOSE = 32;
    /** Flags that change a figure's picture, and so belong in the key of a kept picture. */
    public static final int LOOK = LANTERN | SWORD;

    public DrawItem(Kind kind, Bounds3D box, String sprite, int bodyId, Dir8 facing, String state, long phase) {
        this(kind, box, sprite, bodyId, facing, state, phase, 0);
    }

    public static DrawItem fixed(Kind kind, Bounds3D box, String sprite) {
        return new DrawItem(kind, box, sprite, -1, Dir8.S, "", 0, STILL);
    }

    public boolean still() { return (flags & STILL) != 0; }
}
