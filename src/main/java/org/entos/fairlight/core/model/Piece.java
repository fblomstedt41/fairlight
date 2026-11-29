package org.entos.fairlight.core.model;

import org.entos.fairlight.core.geom.Bounds3D;

/** En fast bit av världen: del av en vägg eller ett golv. Används av kollision, ritning och sikt. */
public record Piece(Bounds3D box, Part part, Wall wall, Space space, Opening opening) {
    public enum Part { WALL, SILL, LINTEL, BARS, FLOOR }
}
