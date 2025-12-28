package org.entos.fairlight.world;

/**
 * Represents cardinal and diagonal directions
 */
public enum Direction {
    NORTH(0, 1),
    SOUTH(0, -1),
    EAST(1, 0),
    WEST(-1, 0),
    NORTHWEST(-1, 1),
    NORTHEAST(1, 1),
    SOUTHWEST(-1, -1),
    SOUTHEAST(1, -1);
    
    public final int deltaX;
    public final int deltaY;
    
    Direction(int deltaX, int deltaY) {
        this.deltaX = deltaX;
        this.deltaY = deltaY;
    }
    
    /**
     * Get opposite direction
     */
    public Direction opposite() {
        switch (this) {
            case NORTH: return SOUTH;
            case SOUTH: return NORTH;
            case EAST: return WEST;
            case WEST: return EAST;
            case NORTHWEST: return SOUTHEAST;
            case NORTHEAST: return SOUTHWEST;
            case SOUTHWEST: return NORTHEAST;
            case SOUTHEAST: return NORTHWEST;
            default: return this;
        }
    }
    
    /**
     * Check if direction is cardinal (N, S, E, W)
     */
    public boolean isCardinal() {
        return this == NORTH || this == SOUTH || this == EAST || this == WEST;
    }
    
    /**
     * Check if direction is diagonal
     */
    public boolean isDiagonal() {
        return !isCardinal();
    }
}

