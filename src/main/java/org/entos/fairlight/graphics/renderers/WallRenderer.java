package org.entos.fairlight.graphics.renderers;

import org.entos.fairlight.graphics.RenderableOpening;
import org.entos.fairlight.graphics.RenderableRoom;
import org.entos.fairlight.graphics.RenderableWall;
import org.entos.fairlight.graphics.Renderer;
import org.entos.fairlight.graphics.TileSet;
import org.entos.fairlight.graphics.WallDirectionHelper;
import org.entos.fairlight.graphics.viewport.Viewport;
import org.entos.fairlight.world.Direction;
import org.entos.fairlight.world.interfaces.IRoomProvider;
import org.entos.fairlight.world.data.Room;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Renders walls using legacy Fairlight formulas
 * Handles openings correctly
 * 
 * Special handling:
 * - South/East walls: Edge-only rendering (to avoid obscuring player/objects)
 * - West/North walls: Full rendering with window visibility
 * 
 * Uses RenderableRoom/RenderableWall abstractions to break dependencies
 */
public class WallRenderer implements Renderer {
    private TileSet rockTiles;
    private BufferedImage[] rockWall;
    private PortalRenderer portalRenderer;
    private WindowRenderer windowRenderer;
    private IRoomProvider roomProvider; // For window visibility to neighboring rooms
    
    public WallRenderer() {
        this.rockTiles = TileSet.wall_rock;
        this.rockWall = new BufferedImage[]{
            rockTiles.getTile(0, 0),
            rockTiles.getTile(1, 0),
            rockTiles.getTile(2, 0)
        };
        this.portalRenderer = new PortalRenderer();
        this.windowRenderer = new WindowRenderer();
    }
    
    public void setRoomProvider(IRoomProvider roomProvider) {
        this.roomProvider = roomProvider;
    }
    
    public void render(RenderableRoom room, Viewport viewport, Graphics2D g) {
        if (room == null) return;
        
        // Render each wall from room definition
        for (RenderableWall wall : room.getWalls()) {
            Direction wallDir = WallDirectionHelper.getWallDirection(wall, room);
            
            // South and East walls: edge-only rendering
            if (wallDir == Direction.SOUTH || wallDir == Direction.EAST) {
                renderWallEdgeOnly(wall, room, viewport, g);
            }
            // West and North walls: full rendering with window support
            else if (wallDir == Direction.WEST || wallDir == Direction.NORTH) {
                renderWallWithWindows(wall, room, viewport, g);
            }
            // Other walls: full rendering
            else {
                renderWall(wall, room, viewport, g);
            }
        }
    }
    
    /**
     * Render wall with edge-only (for South/East walls)
     */
    private void renderWallEdgeOnly(RenderableWall wall, RenderableRoom room, Viewport viewport, Graphics2D g) {
        // Only render edge outline at room boundary
        var start = wall.getStart();
        var end = wall.getEnd();
        Point startScreen = viewport.worldToScreen(start.x, start.y, start.z);
        Point endScreen = viewport.worldToScreen(end.x, end.y, end.z);
        
        // Draw edge line
        g.setColor(new Color(100, 100, 100)); // Dark gray
        g.setStroke(new BasicStroke(2));
        g.drawLine(startScreen.x, startScreen.y, endScreen.x, endScreen.y);
        
        // Render portals for openings
        var openings = wall.getOpenings();
        if (openings != null) {
            for (RenderableOpening opening : openings) {
                portalRenderer.renderPortal(wall, room, opening, viewport, g);
            }
        }
    }
    
    /**
     * Render wall with window visibility (for West/North walls)
     */
    private void renderWallWithWindows(RenderableWall wall, RenderableRoom room, Viewport viewport, Graphics2D g) {
        // First render the wall normally
        renderWall(wall, room, viewport, g);
        
        // Then render windows/openings with visibility to neighboring room
        var openings = wall.getOpenings();
        if (openings != null && roomProvider != null) {
            Direction wallDir = WallDirectionHelper.getWallDirection(wall, room);
            // Find neighbor room using IRoomProvider
            Room neighborRoom = null;
            if (wallDir == Direction.WEST || wallDir == Direction.NORTH) {
            // Get the room adapter's underlying room to find neighbor
            // We need to access the underlying Room from RenderableRoom
            // For now, we'll need to pass the actual Room separately or extend the interface
            // This is a limitation of the current abstraction - we need Room ID or reference
            // TODO: Extend RenderableRoom interface to provide room ID for neighbor lookup
            // For now, skip neighbor room lookup via abstraction
            }
            
            // Render windows if neighbor room exists
            if (neighborRoom != null) {
                for (var opening : openings) {
                    org.entos.fairlight.graphics.RenderableRoom neighborRenderableRoom = 
                        new org.entos.fairlight.graphics.adapters.RoomAdapter(neighborRoom);
                    windowRenderer.renderWindow(wall, room, opening, neighborRenderableRoom, viewport, g);
                }
            }
        }
    }
    
    private void renderWall(RenderableWall wall, RenderableRoom room, Viewport viewport, Graphics2D g) {
        WallGeometry geometry = calculateWallGeometry(wall, room);
        RenderContext context = new RenderContext(viewport);
        
        var start = wall.getStart();
        var end = wall.getEnd();
        double startX = start.x;
        double startY = start.y;
        double endX = end.x;
        double endY = end.y;
        double dx = endX - startX;
        double dy = endY - startY;
        
        // Render wall segments
        for (int segment = 0; segment < geometry.segments; segment++) {
            double normalizedPos = segment / (double)geometry.segments;
            
            // Calculate world position for this segment
            double segX = startX + dx * normalizedPos;
            double segY = startY + dy * normalizedPos;
            
            // Determine viewY for legacy formulas
            double viewY = calculateViewY(geometry, segX, segY, segment, room);
            
            // Render each height level
            for (int viewZ = 0; viewZ < geometry.viewWallZMax; viewZ++) {
                if (isInOpening(wall, normalizedPos, viewZ)) {
                    continue;
                }
                
                if (geometry.isWestWall) {
                    renderWestWallSegment(g, viewY, viewZ, context, wall);
                } else {
                    renderNorthWallSegment(g, viewY, viewZ, segment, context);
                }
            }
        }
    }
    
    private WallGeometry calculateWallGeometry(RenderableWall wall, RenderableRoom room) {
        var start = wall.getStart();
        var end = wall.getEnd();
        var bounds = room.getBounds();
        double startX = start.x;
        double startY = start.y;
        double endX = end.x;
        double endY = end.y;
        double wallHeight = wall.getHeight();
        
        // Determine if this is a west or north wall
        boolean isWestWall = Math.abs(startX - bounds.minX) < 0.1 && 
                           Math.abs(endX - bounds.minX) < 0.1;
        
        // Calculate wall length and segments
        double wallLength = Math.sqrt(Math.pow(endX - startX, 2) + Math.pow(endY - startY, 2));
        int segments = Math.max(1, (int)Math.ceil(wallLength));
        
        // Calculate view ranges
        double viewYMin = 0;
        double viewYMax = segments;
        int viewWallZMax = (int)Math.ceil(wallHeight) + 1;
        
        return new WallGeometry(isWestWall, segments, viewYMin, viewYMax, viewWallZMax);
    }
    
    private double calculateViewY(WallGeometry geometry, double segX, double segY, int segment, RenderableRoom room) {
        var bounds = room.getBounds();
        if (geometry.isWestWall) {
            // For west wall, viewY is based on Y position
            return segY - bounds.minY;
        } else {
            // For north wall, viewY is based on X position
            return segX - bounds.minX;
        }
    }
    
    private boolean isInOpening(RenderableWall wall, double normalizedPos, int viewZ) {
        var openings = wall.getOpenings();
        if (openings == null) return false;
        
        for (RenderableOpening opening : openings) {
            if (opening.contains(normalizedPos, viewZ)) {
                return true;
            }
        }
        return false;
    }
    
    private void renderWestWallSegment(Graphics2D g, double viewY, int viewZ, RenderContext context, RenderableWall wall) {
        TileSet wallTiles = org.entos.fairlight.graphics.TextureManager.getWallTexture(wall.getTexture());
        BufferedImage wallTile = wallTiles.getTile(viewZ % 3, 0);
        
        int screenX = context.origX - (int)(viewY * org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_WIDTH * context.zoom);
        int screenY = context.origY - (int)(viewZ * org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_HEIGHT * context.zoom);
        
        int width = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_WIDTH * context.zoom);
        int height = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_HEIGHT * context.zoom);
        
        g.drawImage(wallTile, screenX, screenY, width, height, null);
    }
    
    private void renderNorthWallSegment(Graphics2D g, double viewY, int viewZ, int segment, RenderContext context) {
        TileSet wallTiles = TileSet.wall_rock;
        BufferedImage wallTile = wallTiles.getTile(viewZ % 3, 0);
        
        int screenX = context.origX + (int)(viewY * org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_WIDTH * context.zoom);
        int screenY = context.origY - (int)(viewZ * org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_HEIGHT * context.zoom);
        
        int width = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_WIDTH * context.zoom);
        int height = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_HEIGHT * context.zoom);
        
        g.drawImage(wallTile, screenX, screenY, width, height, null);
    }
    
    private static class WallGeometry {
        final boolean isWestWall;
        final int segments;
        final double viewYMin, viewYMax;
        final int viewWallZMax;
        
        WallGeometry(boolean isWestWall, int segments, double viewYMin, double viewYMax, int viewWallZMax) {
            this.isWestWall = isWestWall;
            this.segments = segments;
            this.viewYMin = viewYMin;
            this.viewYMax = viewYMax;
            this.viewWallZMax = viewWallZMax;
        }
    }
    
    private static class RenderContext {
        final int origX, origY;
        final double zoom;
        
        RenderContext(Viewport viewport) {
            this.origX = viewport.getOrigX();
            this.origY = viewport.getOrigY();
            this.zoom = viewport.getZoom();
        }
    }
}
