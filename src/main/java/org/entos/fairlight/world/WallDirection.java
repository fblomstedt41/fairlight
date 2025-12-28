package org.entos.fairlight.world;

import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.Direction;

/**
 * Determines wall direction relative to room center
 */
public class WallDirection {
    
    /**
     * Determine if a wall is on the south edge of a room
     */
    public static boolean isSouthWall(org.entos.fairlight.world.data.Room.Wall wall, org.entos.fairlight.world.data.Room room) {
        double roomCenterY = (room.getMinY() + room.getMaxY()) / 2.0;
        double wallCenterY = (wall.getStartY() + wall.getEndY()) / 2.0;
        return wallCenterY < roomCenterY && Math.abs(wallCenterY - room.getMinY()) < 1.0;
    }
    
    /**
     * Determine if a wall is on the east edge of a room
     */
    public static boolean isEastWall(org.entos.fairlight.world.data.Room.Wall wall, org.entos.fairlight.world.data.Room room) {
        double roomCenterX = (room.getMinX() + room.getMaxX()) / 2.0;
        double wallCenterX = (wall.getStartX() + wall.getEndX()) / 2.0;
        return wallCenterX > roomCenterX && Math.abs(wallCenterX - room.getMaxX()) < 1.0;
    }
    
    /**
     * Determine if a wall is on the west edge of a room
     */
    public static boolean isWestWall(org.entos.fairlight.world.data.Room.Wall wall, org.entos.fairlight.world.data.Room room) {
        double roomCenterX = (room.getMinX() + room.getMaxX()) / 2.0;
        double wallCenterX = (wall.getStartX() + wall.getEndX()) / 2.0;
        return wallCenterX < roomCenterX && Math.abs(wallCenterX - room.getMinX()) < 1.0;
    }
    
    /**
     * Determine if a wall is on the north edge of a room
     */
    public static boolean isNorthWall(org.entos.fairlight.world.data.Room.Wall wall, org.entos.fairlight.world.data.Room room) {
        double roomCenterY = (room.getMinY() + room.getMaxY()) / 2.0;
        double wallCenterY = (wall.getStartY() + wall.getEndY()) / 2.0;
        return wallCenterY > roomCenterY && Math.abs(wallCenterY - room.getMaxY()) < 1.0;
    }
    
    /**
     * Get direction of wall relative to room
     */
    public static Direction getWallDirection(org.entos.fairlight.world.data.Room.Wall wall, org.entos.fairlight.world.data.Room room) {
        if (isSouthWall(wall, room)) return Direction.SOUTH;
        if (isEastWall(wall, room)) return Direction.EAST;
        if (isWestWall(wall, room)) return Direction.WEST;
        if (isNorthWall(wall, room)) return Direction.NORTH;
        return null; // Unknown direction
    }
}

