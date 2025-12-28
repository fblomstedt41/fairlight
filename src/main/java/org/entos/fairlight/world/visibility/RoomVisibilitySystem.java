package org.entos.fairlight.world.visibility;

import org.entos.fairlight.core.Bounds3D;
import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.interfaces.IRoomProvider;
import org.entos.fairlight.world.RoomNeighborSystem;
import org.entos.fairlight.world.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Calculates which rooms are visible from the primary room.
 * 
 * Implements the 7-room view system:
 * - Primary room (center) - always visible
 * - 6 neighboring rooms (N, S, E, W, NW, NE, SW, SE) - visible if not blocked
 */
public class RoomVisibilitySystem {
    private IRoomProvider roomProvider;
    private RoomNeighborSystem neighborSystem;
    private OcclusionSystem occlusionSystem;
    
    public RoomVisibilitySystem(IRoomProvider roomProvider) {
        this.roomProvider = roomProvider;
        this.neighborSystem = new RoomNeighborSystem(roomProvider);
        this.occlusionSystem = new OcclusionSystem();
    }
    
    /**
     * Calculate all visible rooms from primary room
     * @param primaryRoom The primary room (center)
     * @param playerZ Player Z position for occlusion calculations
     * @param layers Number of room layers to include (0 = only primary, 1 = primary + neighbors, etc.)
     */
    public List<VisibleRoom> calculateVisibleRooms(Room primaryRoom, double playerZ, int layers) {
        List<VisibleRoom> visibleRooms = new ArrayList<>();
        
        if (primaryRoom == null) return visibleRooms;
        
        // Primary room is always fully visible
        visibleRooms.add(new VisibleRoom(
            primaryRoom,
            VisibilityLevel.FULL,
            Double.MAX_VALUE, // No occlusion limit
            primaryRoom.getBounds()
        ));
        
        if (layers == 0) return visibleRooms;
        
        // Recursively expand room layers
        expandRoomLayers(primaryRoom, playerZ, layers, visibleRooms, new java.util.HashSet<>());
        
        return visibleRooms;
    }
    
    /**
     * Legacy method for backward compatibility (defaults to 1 layer = 7 rooms)
     */
    public List<VisibleRoom> calculateVisibleRooms(Room primaryRoom, double playerZ) {
        return calculateVisibleRooms(primaryRoom, playerZ, 1);
    }
    
    /**
     * Recursively expand room layers
     */
    private void expandRoomLayers(Room room, double playerZ, int remainingLayers, 
                                   List<VisibleRoom> visibleRooms, java.util.Set<String> visited) {
        if (remainingLayers <= 0) return;
        
        // Mark room as visited
        visited.add(room.getId());
        
        // Find all neighboring rooms
        Map<Direction, Room> neighbors = neighborSystem.findAllNeighbors(room);
        
        // Check each neighbor for visibility
        for (Map.Entry<Direction, Room> entry : neighbors.entrySet()) {
            Direction direction = entry.getKey();
            org.entos.fairlight.world.data.Room neighbor = entry.getValue();
            
            if (neighbor == null || visited.contains(neighbor.getId())) continue;
            
            // Check if room is visible (not blocked by walls)
            boolean visible = occlusionSystem.isRoomVisible(room, neighbor, direction, playerZ);
            
            if (visible) {
                // Calculate occlusion height (max height visible)
                double occlusionHeight = occlusionSystem.getMaxVisibleHeight(
                    (room.getMinX() + room.getMaxX()) / 2.0,
                    (room.getMinY() + room.getMaxY()) / 2.0,
                    playerZ,
                    room,
                    room.getWalls()
                );
                
                // Calculate visible bounds (portion of neighbor room that's visible)
                Bounds3D visibleBounds = calculateVisibleBounds(room, neighbor, direction);
                
                VisibilityLevel level = determineVisibilityLevel(neighbor, direction, room);
                
                // Only add if not already in list
                boolean alreadyAdded = visibleRooms.stream()
                    .anyMatch(vr -> vr.room.getId().equals(neighbor.getId()));
                
                if (!alreadyAdded) {
                    visibleRooms.add(new VisibleRoom(
                        neighbor,
                        level,
                        occlusionHeight,
                        visibleBounds
                    ));
                }
                
                // Recursively expand from this neighbor
                expandRoomLayers(neighbor, playerZ, remainingLayers - 1, visibleRooms, visited);
            }
        }
    }
    
    /**
     * Calculate visible bounds of neighbor room
     * Only the portion that's within view frustum is visible
     */
    private Bounds3D calculateVisibleBounds(Room primaryRoom, org.entos.fairlight.world.data.Room neighbor, Direction direction) {
        // For now, return full neighbor bounds
        // Could be optimized to only return visible portion
        return neighbor.getBounds();
    }
    
    /**
     * Determine visibility level of a room
     */
    private VisibilityLevel determineVisibilityLevel(Room neighbor, Direction direction, org.entos.fairlight.world.data.Room primaryRoom) {
        // Cardinal directions (N, S, E, W) are more visible than diagonal
        if (direction.isCardinal()) {
            return VisibilityLevel.FULL;
        } else {
            return VisibilityLevel.PARTIAL;
        }
    }
    
    /**
     * Represents a visible room with its visibility properties
     */
    public static class VisibleRoom {
        public final org.entos.fairlight.world.data.Room room;
        public final VisibilityLevel visibility;
        public final double occlusionHeight;  // Max height that's visible
        public final Bounds3D visibleBounds;  // Visible portion of room
        
        public VisibleRoom(Room room, VisibilityLevel visibility, double occlusionHeight, Bounds3D visibleBounds) {
            this.room = room;
            this.visibility = visibility;
            this.occlusionHeight = occlusionHeight;
            this.visibleBounds = visibleBounds;
        }
    }
    
    /**
     * Visibility level of a room
     */
    public enum VisibilityLevel {
        FULL,      // Fully visible (primary room or direct neighbor)
        PARTIAL,   // Partially visible (diagonal neighbor)
        HIDDEN     // Not visible (blocked by walls)
    }
}

