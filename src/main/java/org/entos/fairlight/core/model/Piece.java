package org.entos.fairlight.core.model;

import org.entos.fairlight.core.geom.Bounds3D;

/** A fixed piece of the world: part of a wall or a floor. Used by collision, drawing and line of sight. */
public record Piece(Bounds3D box, Part part, Wall wall, Space space, Opening opening) {
    public enum Part { WALL, SILL, LINTEL, BARS, FLOOR }
}
