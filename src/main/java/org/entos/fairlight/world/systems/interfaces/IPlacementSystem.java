package org.entos.fairlight.world.systems.interfaces;

import org.entos.fairlight.world.Collidable;
import org.entos.fairlight.world.data.Room;
import java.util.List;

/**
 * Interface for placement system.
 * 
 * Provides abstraction for object placement, movement, and pushing,
 * allowing for different implementations or test doubles.
 */
public interface IPlacementSystem {
    /**
     * Place an object at a specific position with collision checking.
     * 
     * @param obj Object to place (must implement Collidable)
     * @param x Target X coordinate
     * @param y Target Y coordinate
     * @param z Target Z coordinate
     * @param room Current room
     * @param otherObjects List of other objects to check collision against (excluding obj)
     * @return true if placement was successful, false if blocked by collision
     */
    boolean place(Collidable obj, double x, double y, double z, 
                  Room room, List<? extends Collidable> otherObjects);
    
    /**
     * Move an object by delta X, Y, Z with collision checking.
     * 
     * @param obj Object to move (must implement Collidable)
     * @param dx Delta X movement
     * @param dy Delta Y movement
     * @param dz Delta Z movement
     * @param room Current room
     * @param otherObjects List of other objects to check collision against (excluding obj)
     * @return true if movement was successful, false if blocked by collision
     */
    boolean move(Collidable obj, double dx, double dy, double dz,
                 Room room, List<? extends Collidable> otherObjects);
    
    /**
     * Push an object in a direction with collision checking.
     * 
     * @param obj Object to push (must implement Collidable)
     * @param directionX Normalized X direction (-1 to 1)
     * @param directionY Normalized Y direction (-1 to 1)
     * @param pushStrength Push strength (distance to push)
     * @param room Current room
     * @param otherObjects List of other objects to check collision against (excluding obj)
     * @return true if push was successful, false if blocked by collision
     */
    boolean push(Collidable obj, double directionX, double directionY, double pushStrength,
                 Room room, List<? extends Collidable> otherObjects);
    
    /**
     * Check if an object can be placed at a position without actually placing it.
     * 
     * @param obj Object to check
     * @param x Target X coordinate
     * @param y Target Y coordinate
     * @param z Target Z coordinate
     * @param room Current room
     * @param otherObjects List of other objects to check collision against
     * @return true if placement would be successful, false if blocked
     */
    boolean canPlace(Collidable obj, double x, double y, double z,
                     Room room, List<? extends Collidable> otherObjects);
}

