package org.entos.fairlight.world;

import org.entos.fairlight.core.Point3D;

/**
 * Interface for entities that can participate in collision detection
 * 
 * This provides a generic contract for all collidable entities:
 * - Player
 * - WorldObject
 * - Future: NPCs, projectiles, etc.
 * 
 * All collision detection uses this interface, making the system generic and extensible.
 */
public interface Collidable {
    /**
     * Get the entity's current position
     */
    Point3D getPosition();
    
    /**
     * Get the entity's collision bounds (width, length, height)
     */
    CollisionBounds getCollisionBounds();
    
    /**
     * Get unique identifier for this entity (for excluding self from collision checks)
     */
    String getCollisionId();
    
    /**
     * Check if this entity should block other entities (is solid)
     */
    boolean isSolid();
    
    /**
     * Check if this entity can be climbed on (allows movement through/on top)
     */
    boolean canClimb();
    
    /**
     * Check if this entity is active/valid for collision checking
     */
    boolean isActive();
    
    /**
     * Collision bounds for an entity
     */
    class CollisionBounds {
        public final double width;
        public final double length;
        public final double height;
        
        public CollisionBounds(double width, double length, double height) {
            this.width = width;
            this.length = length;
            this.height = height;
        }
        
        /**
         * Get half-width (for bounds checking)
         */
        public double getHalfWidth() { return width / 2.0; }
        
        /**
         * Get half-length (for bounds checking)
         */
        public double getHalfLength() { return length / 2.0; }
    }
}

