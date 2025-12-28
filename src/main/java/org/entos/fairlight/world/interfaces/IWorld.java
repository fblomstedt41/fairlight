package org.entos.fairlight.world.interfaces;

import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.data.WorldObject;
import java.util.List;

/**
 * Interface for world management.
 * 
 * Provides abstraction for world operations, allowing for
 * different implementations or test doubles.
 */
public interface IWorld {
    /**
     * Get the current room
     * @return Current room, or null if no room is set
     */
    Room getCurrentRoom();
    
    /**
     * Get a room by ID
     * @param id Room ID
     * @return Room with the given ID, or null if not found
     */
    Room getRoom(String id);
    
    /**
     * Set the current room
     * @param roomId Room ID to set as current
     */
    void setCurrentRoom(String roomId);
    
    /**
     * Get all objects in the current room
     * @return List of objects in current room, or empty list if no room
     */
    List<WorldObject> getObjectsInCurrentRoom();
    
    /**
     * Get all rooms
     * @return List of all rooms in the world
     */
    List<Room> getAllRooms();
    
    /**
     * Check for room transition based on player position
     * @param x Player X coordinate
     * @param y Player Y coordinate
     * @param z Player Z coordinate
     * @return TransitionResult if transition should occur, null otherwise
     */
    TransitionResult checkTransition(double x, double y, double z);
    
    /**
     * Result of a room transition
     */
    class TransitionResult {
        public final String roomId;
        public final double spawnX;
        public final double spawnY;
        public final double spawnZ;
        
        public TransitionResult(String roomId, double spawnX, double spawnY, double spawnZ) {
            this.roomId = roomId;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
            this.spawnZ = spawnZ;
        }
    }
}

