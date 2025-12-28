package org.entos.fairlight.world;

import org.entos.fairlight.core.Point3D;

/**
 * Unified interface for all game objects.
 * 
 * This interface combines all aspects of game objects:
 * - Collision (via Collidable)
 * - Rendering (via RenderableObject in graphics layer)
 * - Identification and type
 * 
 * All game entities (Player, WorldObject, future NPCs, etc.) should
 * implement this interface to provide a unified API.
 * 
 * Note: This extends Collidable to ensure all game objects can collide.
 * Rendering is handled separately via RenderableObject interface in graphics layer.
 */
public interface GameObject extends Collidable {
    /**
     * Get unique identifier for this game object
     * @return Unique ID string
     */
    String getId();
    
    /**
     * Get type of this game object (e.g., "PLAYER", "BARREL", "NPC", etc.)
     * @return Type string
     */
    String getType();
    
    /**
     * Get position in 3D world space
     * @return Current position
     */
    Point3D getPosition();
    
    /**
     * Set position in 3D world space
     * @param position New position
     */
    void setPosition(Point3D position);
    
    /**
     * Set position in 3D world space (convenience method)
     * @param x X coordinate
     * @param y Y coordinate
     * @param z Z coordinate
     */
    default void setPosition(double x, double y, double z) {
        setPosition(new Point3D(x, y, z));
    }
    
    /**
     * Check if this object is active/alive
     * @return true if object is active
     */
    boolean isActive();
    
    /**
     * Update object state (called each frame)
     * @param deltaTime Time since last update in seconds
     */
    default void update(double deltaTime) {
        // Default: no update needed
        // Override in implementing classes
    }
}

