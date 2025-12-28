package org.entos.fairlight.graphics.renderers;

import org.entos.fairlight.core.config.RenderingConstants;

import org.entos.fairlight.graphics.RenderableOpening;
import org.entos.fairlight.graphics.RenderableRoom;
import org.entos.fairlight.graphics.RenderableWall;
import org.entos.fairlight.graphics.viewport.Viewport;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Renders windows/openings with visibility to neighboring rooms.
 * 
 * For West/North walls, windows show a glimpse of the neighboring room
 * through the opening.
 * 
 * Uses RenderableWall/RenderableOpening abstractions
 */
public class WindowRenderer {
    
    /**
     * Render window with visibility to neighboring room
     */
    public void renderWindow(RenderableWall wall, RenderableRoom primaryRoom, RenderableOpening opening,
                            RenderableRoom neighborRoom, Viewport viewport, Graphics2D g) {
        if (wall == null || opening == null) return;
        
        // Calculate window position and size
        double wallLength = wall.getLength();
        double windowStartPos = opening.getStart() * wallLength;
        double windowEndPos = opening.getEnd() * wallLength;
        double windowCenterPos = (opening.getStart() + opening.getEnd()) / 2.0 * wallLength;
        
        // Calculate world position
        var start = wall.getStart();
        var end = wall.getEnd();
        double dx = end.x - start.x;
        double dy = end.y - start.y;
        double normalizedDx = dx / wallLength;
        double normalizedDy = dy / wallLength;
        
        double windowX = start.x + normalizedDx * windowCenterPos;
        double windowY = start.y + normalizedDy * windowCenterPos;
        double windowZ = (opening.getMinZ() + opening.getMaxZ()) / 2.0;
        
        // Render window frame
        renderWindowFrame(windowX, windowY, windowZ,
                         windowEndPos - windowStartPos,
                         opening.getMaxZ() - opening.getMinZ(),
                         viewport, g);
        
        // Render glimpse of neighboring room through window
        if (neighborRoom != null) {
            renderRoomGlimpse(windowX, windowY, windowZ,
                             windowEndPos - windowStartPos,
                             opening.getMaxZ() - opening.getMinZ(),
                             neighborRoom, viewport, g);
        }
    }
    
    /**
     * Render window frame
     */
    private void renderWindowFrame(double x, double y, double z,
                                   double width, double height,
                                   Viewport viewport, Graphics2D g) {
        Point screenPos = viewport.worldToScreen(x, y, z);
        
        int frameWidth = (int)(width * RenderingConstants.FLOOR_TILE_WIDTH * viewport.getZoom());
        int frameHeight = (int)(height * RenderingConstants.FLOOR_TILE_HEIGHT * viewport.getZoom());
        
        // Draw window frame (darker, more prominent than portal)
        g.setColor(new Color(80, 60, 40)); // Dark brown
        g.setStroke(new BasicStroke(4));
        
        // Frame outline
        g.drawRect(screenPos.x - frameWidth / 2, 
                  screenPos.y - frameHeight,
                  frameWidth, 
                  frameHeight);
    }
    
    /**
     * Render a glimpse of neighboring room through window
     */
    private void renderRoomGlimpse(double windowX, double windowY, double windowZ,
                                  double windowWidth, double windowHeight,
                                  RenderableRoom neighborRoom, Viewport viewport, Graphics2D g) {
        // Calculate visible area of neighbor room through window
        // This is a simplified version - could be enhanced with proper clipping
        
        // For now, render a small portion of neighbor room's floor
        // In a full implementation, this would render objects and walls visible through window
        
        Point windowScreenPos = viewport.worldToScreen(windowX, windowY, windowZ);
        
        int windowScreenWidth = (int)(windowWidth * RenderingConstants.FLOOR_TILE_WIDTH * viewport.getZoom());
        int windowScreenHeight = (int)(windowHeight * RenderingConstants.FLOOR_TILE_HEIGHT * viewport.getZoom());
        
        // Render a "glimpse" - simplified as a colored rectangle for now
        // TODO: Render actual floor tiles and objects from neighbor room
        g.setColor(new Color(120, 100, 80, 150)); // Semi-transparent glimpse
        g.fillRect(windowScreenPos.x - windowScreenWidth / 2 + 4,
                  windowScreenPos.y - windowScreenHeight + 4,
                  windowScreenWidth - 8,
                  windowScreenHeight - 8);
        
        // Could add: Render floor tiles from neighbor room
        // Could add: Render objects visible through window
        // Could add: Proper clipping to window bounds
    }
}

