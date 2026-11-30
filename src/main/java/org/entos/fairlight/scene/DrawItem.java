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

    public DrawItem(Kind kind, Bounds3D box, String sprite, int bodyId, Dir8 facing, String state, long phase) {
        this(kind, box, sprite, bodyId, facing, state, phase, 0);
    }

    public static DrawItem fixed(Kind kind, Bounds3D box, String sprite) {
        return new DrawItem(kind, box, sprite, -1, Dir8.S, "", 0, STILL);
    }

    public boolean still() { return (flags & STILL) != 0; }
}
