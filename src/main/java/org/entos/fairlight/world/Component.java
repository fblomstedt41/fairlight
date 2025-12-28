package org.entos.fairlight.world;

/**
 * Base interface for all components in the component-based system.
 * 
 * Components are modular pieces of functionality that can be attached
 * to game objects. This allows for flexible composition of object behavior.
 * 
 * Example components:
 * - PositionComponent: Handles position and movement
 * - RenderComponent: Handles rendering properties
 * - CollisionComponent: Handles collision properties
 * - BehaviorComponent: Handles AI or player behavior
 * - AnimationComponent: Handles animations
 */
public interface Component {
    /**
     * Update component state (called each frame)
     * @param deltaTime Time since last update in seconds
     */
    default void update(double deltaTime) {
        // Default: no update needed
    }
    
    /**
     * Get component type identifier
     * @return Component type string (e.g., "Position", "Render", "Collision")
     */
    String getComponentType();
    
    /**
     * Check if component is active
     * @return true if component is active
     */
    default boolean isActive() {
        return true;
    }
}

