package org.entos.fairlight.graphics.renderers;

import org.entos.fairlight.graphics.RenderableOpening;
import org.entos.fairlight.graphics.RenderableRoom;
import org.entos.fairlight.graphics.RenderableWall;
import org.entos.fairlight.graphics.WallDirectionHelper;
import org.entos.fairlight.graphics.viewport.Viewport;
import org.entos.fairlight.world.Direction;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Renders portals/openings as 3D objects.
 * 
 * Portals are visual indicators that show openings in walls,
 * especially for south/east walls where full wall rendering is not used.
 * 
 * Uses RenderableWall/RenderableOpening abstractions
 */
public class PortalRenderer {
    
    /**
     * Render portal frame for an opening in a wall
     */
    public void renderPortal(RenderableWall wall, RenderableRoom room, RenderableOpening opening, 
                            Viewport viewport, Graphics2D g) {
        if (wall == null || opening == null) return;
        
        Direction wallDir = WallDirectionHelper.getWallDirection(wall, room);
        if (wallDir == null) return;
        
        // Only render portals for south/east walls (where we use edge-only rendering)
        if (wallDir != Direction.SOUTH && wallDir != Direction.EAST) {
            return;
        }
        
        // Calculate portal position along wall
        double wallLength = wall.getLength();
        double portalStartPos = opening.getStart() * wallLength;
        double portalEndPos = opening.getEnd() * wallLength;
        double portalCenterPos = (opening.getStart() + opening.getEnd()) / 2.0 * wallLength;
        
        // Calculate world position
        var start = wall.getStart();
        var end = wall.getEnd();
        double dx = end.x - start.x;
        double dy = end.y - start.y;
        double normalizedDx = dx / wallLength;
        double normalizedDy = dy / wallLength;
        
        double portalX = start.x + normalizedDx * portalCenterPos;
        double portalY = start.y + normalizedDy * portalCenterPos;
        double portalZ = (opening.getMinZ() + opening.getMaxZ()) / 2.0;
        
        // Render portal frame (3D object)
        renderPortalFrame(portalX, portalY, portalZ, 
                         portalEndPos - portalStartPos, 
                         opening.getMaxZ() - opening.getMinZ(),
                         viewport, g);
    }
    
    /**
     * Render portal frame as 3D object
     */
    private void renderPortalFrame(double x, double y, double z, 
                                  double width, double height,
                                  Viewport viewport, Graphics2D g) {
        // Convert to screen coordinates
        Point screenPos = viewport.worldToScreen(x, y, z);
        
        // Portal frame dimensions (in world units, converted to screen)
        int frameWidth = (int)(width * org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_WIDTH * viewport.getZoom());
        int frameHeight = (int)(height * org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_HEIGHT * viewport.getZoom());
        
        // Draw portal frame outline
        g.setColor(new Color(150, 100, 50)); // Brown/dark wood color
        g.setStroke(new BasicStroke(3));
        
        // Top frame
        g.drawLine(screenPos.x - frameWidth / 2, screenPos.y - frameHeight,
                  screenPos.x + frameWidth / 2, screenPos.y - frameHeight);
        
        // Left frame
        g.drawLine(screenPos.x - frameWidth / 2, screenPos.y - frameHeight,
                  screenPos.x - frameWidth / 2, screenPos.y);
        
        // Right frame
        g.drawLine(screenPos.x + frameWidth / 2, screenPos.y - frameHeight,
                  screenPos.x + frameWidth / 2, screenPos.y);
        
        // Bottom frame (optional, might be at floor level)
        if (z > 0.1) {
            g.drawLine(screenPos.x - frameWidth / 2, screenPos.y,
                      screenPos.x + frameWidth / 2, screenPos.y);
        }
        
        // Draw portal "glow" or indicator that it's passable
        g.setColor(new Color(100, 150, 200, 100)); // Semi-transparent blue
        g.fillRect(screenPos.x - frameWidth / 2 + 2, 
                  screenPos.y - frameHeight + 2,
                  frameWidth - 4, 
                  frameHeight - 4);
    }
}

