package org.entos.fairlight.graphics;

import org.entos.fairlight.world.Direction;

/**
 * Helper to determine wall direction using RenderableRoom/RenderableWall abstractions
 * This breaks the dependency on World layer
 */
public class WallDirectionHelper {
    
    /**
     * Determine if a wall is on the south edge of a room
     */
    public static boolean isSouthWall(RenderableWall wall, RenderableRoom room) {
        var bounds = room.getBounds();
        double roomCenterY = (bounds.minY + bounds.maxY) / 2.0;
        var start = wall.getStart();
        var end = wall.getEnd();
        double wallCenterY = (start.y + end.y) / 2.0;
        return wallCenterY < roomCenterY && Math.abs(wallCenterY - bounds.minY) < 1.0;
    }
    
    /**
     * Determine if a wall is on the east edge of a room
     */
    public static boolean isEastWall(RenderableWall wall, RenderableRoom room) {
        var bounds = room.getBounds();
        double roomCenterX = (bounds.minX + bounds.maxX) / 2.0;
        var start = wall.getStart();
        var end = wall.getEnd();
        double wallCenterX = (start.x + end.x) / 2.0;
        return wallCenterX > roomCenterX && Math.abs(wallCenterX - bounds.maxX) < 1.0;
    }
    
    /**
     * Determine if a wall is on the west edge of a room
     */
    public static boolean isWestWall(RenderableWall wall, RenderableRoom room) {
        var bounds = room.getBounds();
        double roomCenterX = (bounds.minX + bounds.maxX) / 2.0;
        var start = wall.getStart();
        var end = wall.getEnd();
        double wallCenterX = (start.x + end.x) / 2.0;
        return wallCenterX < roomCenterX && Math.abs(wallCenterX - bounds.minX) < 1.0;
    }
    
    /**
     * Determine if a wall is on the north edge of a room
     */
    public static boolean isNorthWall(RenderableWall wall, RenderableRoom room) {
        var bounds = room.getBounds();
        double roomCenterY = (bounds.minY + bounds.maxY) / 2.0;
        var start = wall.getStart();
        var end = wall.getEnd();
        double wallCenterY = (start.y + end.y) / 2.0;
        return wallCenterY > roomCenterY && Math.abs(wallCenterY - bounds.maxY) < 1.0;
    }
    
    /**
     * Get direction of wall relative to room
     */
    public static Direction getWallDirection(RenderableWall wall, RenderableRoom room) {
        if (isSouthWall(wall, room)) return Direction.SOUTH;
        if (isEastWall(wall, room)) return Direction.EAST;
        if (isWestWall(wall, room)) return Direction.WEST;
        if (isNorthWall(wall, room)) return Direction.NORTH;
        return null; // Unknown direction
    }
}

