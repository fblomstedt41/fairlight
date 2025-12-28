package org.entos.fairlight.graphics;

import org.entos.fairlight.core.Point3D;

/**
 * Abstraction for object data in rendering layer
 */
public interface RenderableObject {
    String getId();
    String getType();
    Point3D getPosition();
    double getX();
    double getY();
    double getZ();
    boolean isClimbable();
    boolean isInteractive();
    boolean isCollected();
    String getSpritePath();
    Integer getSpriteWidth();
    Integer getSpriteHeight();
    double getWidth();
    double getLength();
    double getHeight();
    boolean isWallMounted();
    String getWallId();
    double getWallPosition();
}

