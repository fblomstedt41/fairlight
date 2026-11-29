package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;

/** En sak att rita: en låda med en bildnyckel. */
public record DrawItem(Kind kind, Bounds3D box, String sprite, int bodyId, Dir8 facing, String state, long phase) {
    public enum Kind { FLOOR, WALL, PLINTH, FRAME, BARS, BODY, DOOR, HATCH, EFFECT }

    public static DrawItem fixed(Kind kind, Bounds3D box, String sprite) {
        return new DrawItem(kind, box, sprite, -1, Dir8.S, "", 0);
    }
}
