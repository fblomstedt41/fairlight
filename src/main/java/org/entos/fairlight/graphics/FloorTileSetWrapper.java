package org.entos.fairlight.graphics;

import java.awt.image.BufferedImage;

/**
 * Wrapper to make SpriteSheet work as TileSet for floor rendering
 */
class FloorTileSetWrapper extends TileSet {
    private SpriteSheet spriteSheet;
    private int tileIndex;
    
    public FloorTileSetWrapper(SpriteSheet spriteSheet, int tileIndex) {
        super("/sprites/tiles_floor.png", 
              FloorTextureRegistry.getTileWidth(), 
              FloorTextureRegistry.getTileHeight(), 
              0);
        this.spriteSheet = spriteSheet;
        this.tileIndex = tileIndex;
        // Override image to use sprite from sprite sheet
        this.image = spriteSheet.getSprite(tileIndex);
    }
    
    @Override
    public BufferedImage getTile(int posX, int posY) {
        // For floor, we use the tile index directly
        // posX and posY are used for pattern variation
        if (posX == 0 && posY == 0) {
            return spriteSheet.getSprite(tileIndex);
        }
        // For pattern variation, alternate between tileIndex and tileIndex+1
        int patternIndex = tileIndex + (posX + posY) % 2;
        return spriteSheet.getSprite(patternIndex);
    }
}

