package org.entos.fairlight.world;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.Direction;
import org.entos.fairlight.world.interfaces.IRoomProvider;

import java.util.HashMap;
import java.util.Map;

/**
 * Finds neighboring rooms based on room positions and transitions.
 * 
 * This system determines which rooms are adjacent to a given room
 * in the 8 possible directions (N, S, E, W, NW, NE, SW, SE).
 */
public class RoomNeighborSystem {
    private IRoomProvider roomProvider;
    
    public RoomNeighborSystem(IRoomProvider roomProvider) {
        this.roomProvider = roomProvider;
    }
    
    /**
     * Find neighbor room in a specific direction
     */
    public Room findNeighborRoom(Room room, Direction direction) {
        if (room == null) return null;
        
        // First, try to find via transitions
        Room viaTransition = findViaTransition(room, direction);
        if (viaTransition != null) {
            return viaTransition;
        }
        
        // Fallback: Find by proximity (rooms that are close in that direction)
        return findViaProximity(room, direction);
    }
    
    /**
     * Find all neighboring rooms (8 directions)
     */
    public Map<Direction, Room> findAllNeighbors(Room room) {
        Map<Direction, Room> neighbors = new HashMap<>();
        
        for (Direction dir : Direction.values()) {
            Room neighbor = findNeighborRoom(room, dir);
            if (neighbor != null) {
                neighbors.put(dir, neighbor);
            }
        }
        
        return neighbors;
    }
    
    /**
     * Find neighbor via transition definitions
     */
    private Room findViaTransition(Room room, Direction direction) {
        // Check if there's a transition from this room in the given direction
        // This would require transitions to have direction information
        // For now, we'll use proximity-based approach
        return null;
    }
    
    /**
     * Find neighbor by proximity (rooms that are adjacent in the given direction)
     */
    private Room findViaProximity(Room room, Direction direction) {
        // Calculate center of current room
        double centerX = (room.getMinX() + room.getMaxX()) / 2.0;
        double centerY = (room.getMinY() + room.getMaxY()) / 2.0;
        
        // Calculate expected position of neighbor room center
        double neighborCenterX = centerX + direction.deltaX * (room.getMaxX() - room.getMinX());
        double neighborCenterY = centerY + direction.deltaY * (room.getMaxY() - room.getMinY());
        
        // Find room closest to expected position
        Room closest = null;
        double minDistance = Double.MAX_VALUE;
        
        // Iterate through all rooms (could be optimized with spatial index)
        for (Room candidate : roomProvider.getAllRooms()) {
            if (candidate.getId().equals(room.getId())) continue; // Skip self
            
            double candidateCenterX = (candidate.getMinX() + candidate.getMaxX()) / 2.0;
            double candidateCenterY = (candidate.getMinY() + candidate.getMaxY()) / 2.0;
            
            double distance = Math.sqrt(
                Math.pow(candidateCenterX - neighborCenterX, 2) +
                Math.pow(candidateCenterY - neighborCenterY, 2)
            );
            
            if (distance < minDistance && distance < (room.getMaxX() - room.getMinX()) * 1.5) {
                minDistance = distance;
                closest = candidate;
            }
        }
        
        return closest;
    }
    
    /**
     * Check if two rooms are adjacent (share a boundary)
     */
    public boolean areAdjacent(Room room1, Room room2) {
        if (room1 == null || room2 == null) return false;
        
        // Check if rooms share a boundary (within small threshold)
        double threshold = 0.1;
        
        // Check if rooms overlap or are very close
        boolean xOverlap = !(room1.getMaxX() < room2.getMinX() - threshold || 
                            room2.getMaxX() < room1.getMinX() - threshold);
        boolean yOverlap = !(room1.getMaxY() < room2.getMinY() - threshold || 
                            room2.getMaxY() < room1.getMinY() - threshold);
        
        // Adjacent if they overlap in one dimension and are close in the other
        boolean xAdjacent = xOverlap && 
            (Math.abs(room1.getMinY() - room2.getMaxY()) < threshold ||
             Math.abs(room1.getMaxY() - room2.getMinY()) < threshold);
        boolean yAdjacent = yOverlap && 
            (Math.abs(room1.getMinX() - room2.getMaxX()) < threshold ||
             Math.abs(room1.getMaxX() - room2.getMinX()) < threshold);
        
        return xAdjacent || yAdjacent;
    }
}

