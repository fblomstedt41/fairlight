package org.entos.fairlight.graphics;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads and manages sprite sheets
 */
public class SpriteSheet {
    private BufferedImage sheet;
    private int spriteWidth;
    private int spriteHeight;
    private int spritesPerRow;
    private Map<String, BufferedImage> cache = new HashMap<>();
    
    public SpriteSheet(String resourcePath, int spriteWidth, int spriteHeight) {
        this.spriteWidth = spriteWidth;
        this.spriteHeight = spriteHeight;
        loadSheet(resourcePath);
        if (sheet != null) {
            this.spritesPerRow = sheet.getWidth() / spriteWidth;
        }
    }
    
    public SpriteSheet(BufferedImage sheet, int spriteWidth, int spriteHeight) {
        this.sheet = sheet;
        this.spriteWidth = spriteWidth;
        this.spriteHeight = spriteHeight;
        if (sheet != null) {
            this.spritesPerRow = sheet.getWidth() / spriteWidth;
        }
    }
    
    private void loadSheet(String resourcePath) {
        try {
            InputStream is = SpriteSheet.class.getResourceAsStream(resourcePath);
            if (is == null) {
                throw new RuntimeException("Sprite sheet not found: " + resourcePath);
            }
            sheet = ImageIO.read(is);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load sprite sheet: " + resourcePath, e);
        }
    }
    
    public BufferedImage getSprite(int frameIndex) {
        if (sheet == null) return null;
        
        int row = frameIndex / spritesPerRow;
        int col = frameIndex % spritesPerRow;
        
        int x = col * spriteWidth;
        int y = row * spriteHeight;
        
        // Bounds checking to prevent RasterFormatException
        if (x + spriteWidth > sheet.getWidth() || y + spriteHeight > sheet.getHeight()) {
            // Clamp to valid bounds
            int clampedX = Math.min(x, sheet.getWidth() - spriteWidth);
            int clampedY = Math.min(y, sheet.getHeight() - spriteHeight);
            if (clampedX < 0) clampedX = 0;
            if (clampedY < 0) clampedY = 0;
            if (clampedX + spriteWidth > sheet.getWidth() || clampedY + spriteHeight > sheet.getHeight()) {
                // If even clamped position is invalid, return first sprite
                return getSprite(0);
            }
            return sheet.getSubimage(clampedX, clampedY, 
                                   Math.min(spriteWidth, sheet.getWidth() - clampedX),
                                   Math.min(spriteHeight, sheet.getHeight() - clampedY));
        }
        
        return sheet.getSubimage(x, y, spriteWidth, spriteHeight);
    }
    
    public BufferedImage getSprite(int startFrame, int frameIndex) {
        return getSprite(startFrame + frameIndex);
    }
    
    public int getSpriteWidth() {
        return spriteWidth;
    }
    
    public int getSpriteHeight() {
        return spriteHeight;
    }
}

