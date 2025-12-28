package org.entos.fairlight.world.visibility;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.World;
import org.entos.fairlight.world.RoomNeighborSystem;
import org.entos.fairlight.world.Direction;

/**
 * Handles virtual boundaries and room transitions.
 * 
 * When player reaches a boundary of the primary room, they transition
 * to the neighboring room in that direction.
 */
public class BoundarySystem {
    private World world;
    private RoomNeighborSystem neighborSystem;
    
    // Boundary threshold (how close to edge before transition)
    private static final double BOUNDARY_THRESHOLD = 0.1;
    
    public BoundarySystem(World world) {
        this.world = world;
        this.neighborSystem = new RoomNeighborSystem(world);
    }
    
    /**
     * Check if player has crossed a boundary and should transition
     */
    public BoundaryCheckResult checkBoundaries(Room room, double playerX, double playerY, double playerZ) {
        if (room == null) return null;
        
        // Check each boundary
        Direction direction = null;
        org.entos.fairlight.world.data.Room targetRoom = null;
        
        // West boundary
        if (playerX < room.getMinX() + BOUNDARY_THRESHOLD) {
            direction = Direction.WEST;
            targetRoom = neighborSystem.findNeighborRoom(room, Direction.WEST);
        }
        // East boundary
        else if (playerX > room.getMaxX() - BOUNDARY_THRESHOLD) {
            direction = Direction.EAST;
            targetRoom = neighborSystem.findNeighborRoom(room, Direction.EAST);
        }
        // South boundary
        else if (playerY < room.getMinY() + BOUNDARY_THRESHOLD) {
            direction = Direction.SOUTH;
            targetRoom = neighborSystem.findNeighborRoom(room, Direction.SOUTH);
        }
        // North boundary
        else if (playerY > room.getMaxY() - BOUNDARY_THRESHOLD) {
            direction = Direction.NORTH;
            targetRoom = neighborSystem.findNeighborRoom(room, Direction.NORTH);
        }
        
        if (direction != null && targetRoom != null) {
            Point3D spawnPos = calculateSpawnPosition(targetRoom, direction, playerZ);
            return new BoundaryCheckResult(true, direction, targetRoom.getId(), spawnPos);
        }
        
        return null;
    }
    
    /**
     * Calculate spawn position in new room based on incoming direction
     * Classic game logic: entering from west → spawn on east side
     */
    public Point3D calculateSpawnPosition(Room newRoom, Direction incomingDirection, double playerZ) {
        double spawnX, spawnY;
        
        switch (incomingDirection) {
            case WEST:
                // Entering from west → spawn on east side
                spawnX = newRoom.getMaxX() - BOUNDARY_THRESHOLD - 0.5;
                spawnY = (newRoom.getMinY() + newRoom.getMaxY()) / 2.0;
                break;
            case EAST:
                // Entering from east → spawn on west side
                spawnX = newRoom.getMinX() + BOUNDARY_THRESHOLD + 0.5;
                spawnY = (newRoom.getMinY() + newRoom.getMaxY()) / 2.0;
                break;
            case SOUTH:
                // Entering from south → spawn on north side
                spawnX = (newRoom.getMinX() + newRoom.getMaxX()) / 2.0;
                spawnY = newRoom.getMaxY() - BOUNDARY_THRESHOLD - 0.5;
                break;
            case NORTH:
                // Entering from north → spawn on south side
                spawnX = (newRoom.getMinX() + newRoom.getMaxX()) / 2.0;
                spawnY = newRoom.getMinY() + BOUNDARY_THRESHOLD + 0.5;
                break;
            default:
                // Default to center
                spawnX = (newRoom.getMinX() + newRoom.getMaxX()) / 2.0;
                spawnY = (newRoom.getMinY() + newRoom.getMaxY()) / 2.0;
        }
        
        // Keep player at same Z level (or floor level if below)
        double spawnZ = Math.max(playerZ, newRoom.getMinZ());
        
        return new Point3D(spawnX, spawnY, spawnZ);
    }
    
    /**
     * Result of boundary check
     */
    public static class BoundaryCheckResult {
        public final boolean crossed;
        public final Direction direction;
        public final String targetRoomId;
        public final Point3D spawnPosition;
        
        public BoundaryCheckResult(boolean crossed, Direction direction, String targetRoomId, Point3D spawnPosition) {
            this.crossed = crossed;
            this.direction = direction;
            this.targetRoomId = targetRoomId;
            this.spawnPosition = spawnPosition;
        }
    }
}

