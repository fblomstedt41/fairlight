package org.entos.fairlight.world.systems;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.world.systems.interfaces.ICollisionSystem;
import org.entos.fairlight.world.systems.interfaces.IPlacementSystem;
import org.entos.fairlight.world.Collidable;
import org.entos.fairlight.world.data.Room;
import java.util.List;

/**
 * Generic placement system for all game objects.
 * 
 * Handles placement, movement, and position updates for any object
 * that implements Collidable (Player, WorldObject, future NPCs, etc.).
 * 
 * This provides a unified interface for placing objects in the world,
 * regardless of object type.
 * 
 * Implements IPlacementSystem interface for abstraction and testability
 */
public class PlacementSystem implements IPlacementSystem {
    private ICollisionSystem collisionSystem;
    
    public PlacementSystem(ICollisionSystem collisionSystem) {
        this.collisionSystem = collisionSystem;
    }
    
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
    @Override
    public boolean place(Collidable obj, double x, double y, double z, 
                        Room room, List<? extends Collidable> otherObjects) {
        if (obj == null || room == null) {
            return false;
        }
        
        // Convert to List<Collidable> for collision system
        List<Collidable> otherCollidables = new java.util.ArrayList<>();
        if (otherObjects != null) {
            for (Collidable other : otherObjects) {
                if (other != null && !other.getCollisionId().equals(obj.getCollisionId())) {
                    otherCollidables.add(other);
                }
            }
        }
        
        // Check collision at target position
        ICollisionSystem.CollisionResult result = collisionSystem.checkCollision(
            room, obj, x, y, z, otherCollidables
        );
        
        if (result.canMove) {
            // Update object position
            setObjectPosition(obj, x, y, z);
            return true;
        }
        
        return false;
    }
    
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
    @Override
    public boolean move(Collidable obj, double dx, double dy, double dz,
                       Room room, List<? extends Collidable> otherObjects) {
        if (obj == null || room == null) {
            return false;
        }
        
        Point3D currentPos = obj.getPosition();
        double newX = currentPos.x + dx;
        double newY = currentPos.y + dy;
        double newZ = currentPos.z + dz;
        
        return place(obj, newX, newY, newZ, room, otherObjects);
    }
    
    /**
     * Push an object in a direction with collision checking.
     * Similar to move, but with push-specific logic (e.g., weight considerations).
     * 
     * @param obj Object to push (must implement Collidable)
     * @param directionX Normalized X direction (-1 to 1)
     * @param directionY Normalized Y direction (-1 to 1)
     * @param pushStrength Push strength (distance to push)
     * @param room Current room
     * @param otherObjects List of other objects to check collision against (excluding obj)
     * @return true if push was successful, false if blocked by collision
     */
    @Override
    public boolean push(Collidable obj, double directionX, double directionY, double pushStrength,
                       Room room, List<? extends Collidable> otherObjects) {
        if (obj == null || room == null) {
            return false;
        }
        
        double dx = directionX * pushStrength;
        double dy = directionY * pushStrength;
        
        return move(obj, dx, dy, 0, room, otherObjects);
    }
    
    /**
     * Set object position directly (internal helper).
     * Handles different object types (Player, WorldObject, etc.)
     */
    private void setObjectPosition(Collidable obj, double x, double y, double z) {
        // Handle Player
        if (obj instanceof org.entos.fairlight.entities.Player) {
            ((org.entos.fairlight.entities.Player) obj).setPosition(x, y, z);
            return;
        }
        
        // Handle WorldObject
        if (obj instanceof org.entos.fairlight.world.data.WorldObject) {
            ((org.entos.fairlight.world.data.WorldObject) obj).setPosition(x, y, z);
            return;
        }
        
        // Generic fallback: try to use Point3D setPosition if available
        // (for future NPCs or other entities that implement Collidable)
        Point3D pos = obj.getPosition();
        if (pos != null) {
            // Note: Point3D is immutable, so we can't modify it directly
            // This is a limitation - future entities should have setPosition methods
        }
    }
    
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
    @Override
    public boolean canPlace(Collidable obj, double x, double y, double z,
                           Room room, List<? extends Collidable> otherObjects) {
        if (obj == null || room == null) {
            return false;
        }
        
        // Convert to List<Collidable> for collision system
        List<Collidable> otherCollidables = new java.util.ArrayList<>();
        if (otherObjects != null) {
            for (Collidable other : otherObjects) {
                if (other != null && !other.getCollisionId().equals(obj.getCollisionId())) {
                    otherCollidables.add(other);
                }
            }
        }
        
        ICollisionSystem.CollisionResult result = collisionSystem.checkCollision(
            room, obj, x, y, z, otherCollidables
        );
        
        return result.canMove;
    }
}

