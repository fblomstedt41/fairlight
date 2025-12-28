package org.entos.fairlight.graphics.renderers;

import org.entos.fairlight.graphics.RenderableRoom;
import org.entos.fairlight.graphics.Renderer;
import org.entos.fairlight.graphics.TileSet;
import org.entos.fairlight.graphics.viewport.Viewport;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;

/**
 * Renders floor tiles using tile-based approach
 * Uses RenderableRoom abstraction to break dependencies
 */
public class FloorRenderer implements Renderer {
    private static final int FLOOR_TILE_WIDTH = org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_WIDTH;
    private static final int FLOOR_TILE_HEIGHT = org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_HEIGHT;
    
    public void render(RenderableRoom room, Viewport viewport, Graphics2D g) {
        if (room == null) return;
        
        // Get floor texture for this room
        TileSet floorTiles = org.entos.fairlight.graphics.TextureManager.getFloorTexture(room.getFloorTexture());
        
        // Get visible bounds
        Viewport.ViewBounds visible = viewport.getVisibleBounds();
        
        // Get room bounds
        var bounds = room.getBounds();
        
        // Calculate tile grid bounds
        int minTileX = (int)Math.floor(Math.max(bounds.minX, visible.minX));
        int maxTileX = (int)Math.ceil(Math.min(bounds.maxX, visible.maxX));
        int minTileY = (int)Math.floor(Math.max(bounds.minY, visible.minY));
        int maxTileY = (int)Math.ceil(Math.min(bounds.maxY, visible.maxY));
        
        // Render floor tiles with pattern
        for (int tileY = minTileY; tileY <= maxTileY; tileY++) {
            for (int tileX = minTileX; tileX <= maxTileX; tileX++) {
                // Pattern: alternate between tile 0 and tile 1
                int tileIndex = (tileX + tileY) % 2;
                BufferedImage tile = floorTiles.getTile(tileIndex, 0);
                
                // Convert to screen coordinates
                Point screenPos = viewport.worldToScreen(tileX, tileY, 0);
                
                int tileWidth = (int)(FLOOR_TILE_WIDTH * viewport.getZoom());
                int tileHeight = (int)(FLOOR_TILE_HEIGHT * viewport.getZoom());
                
                // Only render if on screen (with margin)
                if (screenPos.x + tileWidth > -tileWidth && screenPos.x - tileWidth < viewport.getScreenWidth() + tileWidth &&
                    screenPos.y + tileHeight > -tileHeight && screenPos.y - tileHeight < viewport.getScreenHeight() + tileHeight) {
                    g.drawImage(tile, screenPos.x - tileWidth / 2, screenPos.y - tileHeight / 2, 
                               tileWidth, tileHeight, null);
                }
            }
        }
    }
}

