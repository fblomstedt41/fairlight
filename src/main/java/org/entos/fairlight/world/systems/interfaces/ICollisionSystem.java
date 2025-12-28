package org.entos.fairlight.world.systems.interfaces;

import org.entos.fairlight.world.Collidable;
import org.entos.fairlight.world.data.Room;
import java.util.List;

/**
 * Interface for collision detection system.
 * 
 * Provides abstraction for collision checking, allowing for
 * different implementations or test doubles.
 */
public interface ICollisionSystem {
    /**
     * Collision result indicating if movement is allowed and what type of collision occurred
     */
    class CollisionResult {
        public final boolean canMove;
        public final CollisionType type;
        public final String details;
        
        public CollisionResult(boolean canMove, CollisionType type) {
            this.canMove = canMove;
            this.type = type;
            this.details = null;
        }
        
        public CollisionResult(boolean canMove, CollisionType type, String details) {
            this.canMove = canMove;
            this.type = type;
            this.details = details;
        }
    }
    
    /**
     * Type of collision
     */
    enum CollisionType {
        NONE,           // No collision
        ROOM_BOUNDS,    // Outside room bounds
        WALL,           // Collision with solid wall
        OBJECT          // Collision with solid object
    }
    
    /**
     * Generic collision check for any Collidable entity
     * 
     * @param room Current room
     * @param entity The entity being moved (must implement Collidable)
     * @param newX Desired new X position
     * @param newY Desired new Y position
     * @param newZ Desired new Z position
     * @param otherEntities List of other collidable entities in the room (excluding the moving entity)
     * @return CollisionResult indicating if movement is allowed
     */
    CollisionResult checkCollision(
        Room room,
        Collidable entity,
        double newX, double newY, double newZ,
        List<Collidable> otherEntities
    );
}

