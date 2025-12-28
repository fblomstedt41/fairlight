package org.entos.fairlight.graphics.adapters;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.graphics.RenderableObject;
import org.entos.fairlight.world.data.WorldObject;

/**
 * Adapter to convert WorldObject (World Layer) to RenderableObject (Rendering Layer)
 */
public class WorldObjectAdapter implements RenderableObject {
    private final WorldObject object;
    
    public WorldObjectAdapter(WorldObject object) {
        this.object = object;
    }
    
    @Override
    public String getId() {
        return object.getId();
    }
    
    @Override
    public String getType() {
        return object.getType();
    }
    
    @Override
    public Point3D getPosition() {
        return new Point3D(object.getX(), object.getY(), object.getZ());
    }
    
    @Override
    public double getX() {
        return object.getX();
    }
    
    @Override
    public double getY() {
        return object.getY();
    }
    
    @Override
    public double getZ() {
        return object.getZ();
    }
    
    @Override
    public boolean isClimbable() {
        return object.canClimb();
    }
    
    @Override
    public boolean isInteractive() {
        return object.canInteract();
    }
    
    @Override
    public boolean isCollected() {
        return object.isCollected();
    }
    
    @Override
    public String getSpritePath() {
        return object.getSpritePath();
    }
    
    @Override
    public Integer getSpriteWidth() {
        return object.getSpriteWidth();
    }
    
    @Override
    public Integer getSpriteHeight() {
        return object.getSpriteHeight();
    }
    
    @Override
    public double getWidth() {
        return object.getWidth();
    }
    
    @Override
    public double getLength() {
        return object.getLength();
    }
    
    @Override
    public double getHeight() {
        return object.getHeight();
    }
    
    @Override
    public boolean isWallMounted() {
        return object.isWallMounted();
    }
    
    @Override
    public String getWallId() {
        return object.getWallId();
    }
    
    @Override
    public double getWallPosition() {
        return object.getWallPosition();
    }
}

