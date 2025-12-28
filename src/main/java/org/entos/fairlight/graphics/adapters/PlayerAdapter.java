package org.entos.fairlight.graphics.adapters;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.graphics.RenderableObject;
import org.entos.fairlight.entities.Player;

/**
 * Adapter to convert Player (Entity Layer) to RenderableObject (Rendering Layer)
 * 
 * This allows Player to be rendered using the same generic ObjectRenderer
 * as WorldObject, making the rendering system truly generic.
 */
public class PlayerAdapter implements RenderableObject {
    private final Player player;
    
    // Player dimensions (from Player class constants)
    private static final double PLAYER_WIDTH = 0.5;
    private static final double PLAYER_LENGTH = 0.5;
    private static final double PLAYER_HEIGHT = 1.0;
    
    public PlayerAdapter(Player player) {
        this.player = player;
    }
    
    @Override
    public String getId() {
        return "player";
    }
    
    @Override
    public String getType() {
        return "PLAYER";
    }
    
    @Override
    public Point3D getPosition() {
        return new Point3D(player.getX(), player.getY(), player.getZ());
    }
    
    @Override
    public double getX() {
        return player.getX();
    }
    
    @Override
    public double getY() {
        return player.getY();
    }
    
    @Override
    public double getZ() {
        return player.getZ();
    }
    
    @Override
    public boolean isClimbable() {
        return false; // Player is not climbable
    }
    
    @Override
    public boolean isInteractive() {
        return false; // Player is not interactive (others interact with player)
    }
    
    @Override
    public boolean isCollected() {
        return false; // Player is never collected
    }
    
    @Override
    public String getSpritePath() {
        // Player uses sprite sheet, not a single sprite path
        // Return null to indicate we'll use getCurrentSprite() instead
        return null;
    }
    
    @Override
    public Integer getSpriteWidth() {
        // Player sprite dimensions come from sprite sheet
        return null;
    }
    
    @Override
    public Integer getSpriteHeight() {
        // Player sprite dimensions come from sprite sheet
        return null;
    }
    
    @Override
    public double getWidth() {
        return PLAYER_WIDTH;
    }
    
    @Override
    public double getLength() {
        return PLAYER_LENGTH;
    }
    
    @Override
    public double getHeight() {
        return PLAYER_HEIGHT;
    }
    
    @Override
    public boolean isWallMounted() {
        return false; // Player is never wall-mounted
    }
    
    @Override
    public String getWallId() {
        return null; // Player is never wall-mounted
    }
    
    @Override
    public double getWallPosition() {
        return 0.0; // Player is never wall-mounted
    }
    
    /**
     * Get the current sprite for the player (used by ObjectRenderer)
     * This is not part of RenderableObject interface, but we need it for rendering
     */
    public java.awt.image.BufferedImage getCurrentSprite() {
        return player.getCurrentSprite();
    }
}

