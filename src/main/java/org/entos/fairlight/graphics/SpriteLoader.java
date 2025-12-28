package org.entos.fairlight.graphics;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * Loads sprites for world objects
 * Separated from World layer - this belongs in rendering layer
 */
public class SpriteLoader {
    
    /**
     * Load sprite for a world object based on sprite path
     */
    public static BufferedImage loadObjectSprite(String spritePath) {
        return loadObjectSprite(spritePath, 32, 32);
    }
    
    /**
     * Load sprite with custom dimensions
     * Now uses ObjectSpriteRegistry for type-based loading
     */
    public static BufferedImage loadObjectSprite(String spritePath, Integer spriteWidth, Integer spriteHeight) {
        return loadObjectSprite(null, spritePath, spriteWidth, spriteHeight);
    }
    
    /**
     * Load sprite by object type or sprite path
     * @param objectType Object type (e.g., "BARREL", "TORCH") - takes priority
     * @param spritePath Fallback sprite path
     * @param spriteWidth Custom width
     * @param spriteHeight Custom height
     */
    public static BufferedImage loadObjectSprite(String objectType, String spritePath, Integer spriteWidth, Integer spriteHeight) {
        // Try new system first: use ObjectSpriteRegistry if type is provided
        if (objectType != null && !objectType.isEmpty()) {
            try {
                int index = ObjectSpriteRegistry.getObjectIndex(objectType);
                SpriteSheet objectSheet = new SpriteSheet(
                    ObjectSpriteRegistry.getSpriteSheet(),
                    ObjectSpriteRegistry.getSpriteWidth(),
                    ObjectSpriteRegistry.getSpriteHeight()
                );
                return objectSheet.getSprite(index);
            } catch (Exception e) {
                // Fallback to sprite path
            }
        }
        
        // Fallback to sprite path
        if (spritePath == null || spritePath.isEmpty()) {
            int width = spriteWidth != null ? spriteWidth : 32;
            int height = spriteHeight != null ? spriteHeight : 32;
            return createPlaceholder(width, height);
        }
        
        try {
            // Try to match sprite path to TileSet (legacy)
            if (spritePath.contains("shelf")) {
                return TileSet.shelf.getTile(0, 0);
            } else if (spritePath.contains("table")) {
                return TileSet.table.getTile(0, 0);
            } else if (spritePath.contains("wall")) {
                return TileSet.wall_brick.getTile(0, 0);
            } else if (spritePath.contains("tiles_objects.png")) {
                // New objects sprite sheet
                int width = spriteWidth != null ? spriteWidth : ObjectSpriteRegistry.getSpriteWidth();
                int height = spriteHeight != null ? spriteHeight : ObjectSpriteRegistry.getSpriteHeight();
                try {
                    SpriteSheet spriteSheet = new SpriteSheet(spritePath, width, height);
                    // Try to get sprite index from objectType if available
                    if (objectType != null && !objectType.isEmpty()) {
                        int index = ObjectSpriteRegistry.getObjectIndex(objectType);
                        return spriteSheet.getSprite(index);
                    }
                    return spriteSheet.getSprite(0);
                } catch (Exception e) {
                    // Continue to regular image loading
                }
            } else {
                // Load as image file with custom dimensions
                int width = spriteWidth != null ? spriteWidth : 32;
                int height = spriteHeight != null ? spriteHeight : 32;
                
                // Try to load as sprite sheet first
                try {
                    SpriteSheet spriteSheet = new SpriteSheet(spritePath, width, height);
                    return spriteSheet.getSprite(0);
                } catch (Exception e) {
                    // If sprite sheet fails, try to load as regular image
                    InputStream is = SpriteLoader.class.getResourceAsStream(spritePath);
                    if (is != null) {
                        BufferedImage img = ImageIO.read(is);
                        // Scale if dimensions don't match
                        if (img.getWidth() != width || img.getHeight() != height) {
                            BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                            java.awt.Graphics2D g = scaled.createGraphics();
                            g.drawImage(img, 0, 0, width, height, null);
                            g.dispose();
                            return scaled;
                        }
                        return img;
                    }
                    throw new RuntimeException("Sprite not found: " + spritePath);
                }
            }
        } catch (Exception e) {
            // Create placeholder sprite if image not found
            int width = spriteWidth != null ? spriteWidth : 32;
            int height = spriteHeight != null ? spriteHeight : 32;
            return createPlaceholder(width, height);
        }
        
        // Should not reach here, but return placeholder
        int width = spriteWidth != null ? spriteWidth : 32;
        int height = spriteHeight != null ? spriteHeight : 32;
        return createPlaceholder(width, height);
    }
    
    private static BufferedImage createPlaceholder(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(100, 100, 150));
        g.fillRect(0, 0, width, height);
        g.setColor(java.awt.Color.WHITE);
        g.drawRect(0, 0, width - 1, height - 1);
        g.dispose();
        return img;
    }
}

