package org.entos.fairlight.entities;

import org.entos.fairlight.core.Point3D;

/**
 * Interface for game entities.
 * 
 * Provides common contract for all game entities.
 * Entities must be able to provide position, update state, and report alive status.
 */
public interface Entity {
    /**
     * Get entity position in 3D space
     */
    Point3D getPosition();
    
    /**
     * Set entity position in 3D space
     */
    void setPosition(Point3D position);
    
    /**
     * Check if entity is alive/active
     */
    boolean isAlive();
}

