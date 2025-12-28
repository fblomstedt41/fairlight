package org.entos.fairlight.world.interfaces;

import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.Direction;
import java.util.List;

/**
 * Interface for providing room access.
 * 
 * This abstraction allows renderers and other systems to access rooms
 * without directly depending on World class.
 */
public interface IRoomProvider {
    /**
     * Get a room by ID
     * @param roomId Room ID
     * @return Room with the given ID, or null if not found
     */
    Room getRoom(String roomId);
    
    /**
     * Get all rooms
     * @return List of all rooms
     */
    List<Room> getAllRooms();
    
    /**
     * Find a neighbor room in a specific direction
     * @param room Current room
     * @param direction Direction to search
     * @return Neighbor room in the given direction, or null if not found
     */
    Room findNeighborRoom(Room room, Direction direction);
}

