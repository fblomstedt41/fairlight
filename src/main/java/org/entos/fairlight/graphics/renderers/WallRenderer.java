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
        
        // Render all walls in the room
        for (RenderableWall wall : room.getWalls()) {
            Direction wallDir = WallDirectionHelper.getWallDirection(wall, room);
            
            // Render based on wall direction
            if (wallDir == Direction.WEST) {
                // West walls: full rendering with openings
                renderWallSingleRow(wall, room, viewport, g);
            } else if (wallDir == Direction.NORTH) {
                // North walls: full rendering with openings
                renderWallSingleRowNorth(wall, room, viewport, g);
            } else {
                // South and East walls: use normal renderWall (which may have edge-only rendering)
                renderWall(wall, room, viewport, g);
            }
        }
    }
    
    /**
     * Render west wall (original behavior)
     */
    private void renderWallSingleRow(RenderableWall wall, RenderableRoom room, Viewport viewport, Graphics2D g) {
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
        
        // Render all segments along the wall
        for (int segment = 0; segment < geometry.segments; segment++) {
            double normalizedPos = geometry.segments > 1 
                ? segment / (double)(geometry.segments - 1)  // Cover full length from start to end
                : 0.5;  // Single segment: center it
            
            // Calculate world position for this segment
            double segX = startX + dx * normalizedPos;
            double segY = startY + dy * normalizedPos;
            
            // Render all rows from top to bottom (viewZ=3, 2, 1, 0) for correct z-ordering
            // renderWallSingleRow is only for WEST walls
            for (int viewZ = geometry.viewWallZMax - 1; viewZ >= 0; viewZ--) {
                // Skip rendering if this segment/height is in an opening
                if (isInOpening(wall, normalizedPos, viewZ)) {
                    continue;
                }
                renderWestWallSegment(g, segX, segY, viewZ, context, wall, segment, geometry.segments);
            }
        }
    }
    
    /**
     * Render north wall (temporary: only first segment, all rows)
     */
    private void renderWallSingleRowNorth(RenderableWall wall, RenderableRoom room, Viewport viewport, Graphics2D g) {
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
        
        // For north walls: render all segments along the wall, all rows
        // North wall should start rendering at same world coordinates as west wall starts
        // West wall starts at (-20, 0), so north wall should also start at (-20, 0)
        // North wall goes horizontally from (-20, 0) to (0, 0) for rendering
        var bounds = room.getBounds();
        
        // Render all segments along the wall
        for (int segment = 0; segment < geometry.segments; segment++) {
            double normalizedPos = geometry.segments > 1 
                ? segment / (double)(geometry.segments - 1)  // Cover full length from start to end
                : 0.5;  // Single segment: center it
            
            // Calculate world position for this segment
            // North wall goes horizontally: from bounds.minX to bounds.maxX, at bounds.minY
            double segX = bounds.minX + (bounds.maxX - bounds.minX) * normalizedPos;
            double segY = bounds.minY; // Same Y as west wall start (0)
            
            // Render all rows from top to bottom (viewZ=3, 2, 1, 0) for correct z-ordering
            for (int viewZ = geometry.viewWallZMax - 1; viewZ >= 0; viewZ--) {
                // Skip rendering if this segment/height is in an opening
                if (isInOpening(wall, normalizedPos, viewZ)) {
                    continue;
                }
                renderNorthWallSegment(g, segX, segY, viewZ, context, wall);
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
            
            // Render each height level - render from top to bottom for correct z-ordering
            // Higher Z values should be rendered first so lower ones appear on top
            for (int viewZ = geometry.viewWallZMax - 1; viewZ >= 0; viewZ--) {
                // Skip rendering if this segment/height is in an opening
                if (isInOpening(wall, normalizedPos, viewZ)) {
                    continue;
                }
                
                if (geometry.isWestWall) {
                    renderWestWallSegment(g, segX, segY, viewZ, context, wall, segment, geometry.segments);
                } else {
                    renderNorthWallSegment(g, segX, segY, viewZ, context, wall);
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
        
        // Determine if this is a west or north wall based on actual wall direction
        // West wall: vertical wall at minX (x is constant, y varies)
        // North wall: horizontal wall at maxY (y is constant, x varies)
        boolean isWestWall = Math.abs(startX - endX) < 0.1 && 
                           (Math.abs(startX - bounds.minX) < 0.1 || Math.abs(startX - bounds.maxX) < 0.1);
        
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
        
        // Convert viewZ (0, 1, 2, 3) to world Z (0.0, 1.0, 2.0, 3.0)
        double worldZ = (double)viewZ;
        
        for (RenderableOpening opening : openings) {
            if (opening.contains(normalizedPos, worldZ)) {
                return true;
            }
        }
        return false;
    }
    
    private void renderWestWallSegment(Graphics2D g, double worldX, double worldY, int viewZ, RenderContext context, RenderableWall wall, int segment, int totalSegments) {
        TileSet wallTiles = org.entos.fairlight.graphics.TextureManager.getWallTexture(wall.getTexture());
        // Use tile (0,0) for west walls (tiles_wall01.png)
        BufferedImage wallTile = wallTiles.getTile(0, 0);
        
        var wallStart = wall.getStart();
        int width = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_WIDTH * context.zoom);
        int height = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_HEIGHT * context.zoom);
        
        // For west walls: use base position (z=0) for correct isometric X/Y projection
        // Then stack tiles manually with WALL_TILE_HEIGHT spacing (29px)
        // This ensures tiles don't overlap and have correct spacing
        Point baseScreenPos = context.viewport.worldToScreen(worldX, worldY, wallStart.z);
        
        // Center tile horizontally
        // For first segment (segment=0), adjust X position slightly to eliminate gap
        int screenX = baseScreenPos.x - width / 2;
        if (segment == 0 && totalSegments > 1) {
            // Adjust first segment slightly to the left to eliminate gap
            screenX -= 1;
        }
        // Stack tiles with overlap to eliminate gaps
        // WALL_TILE_HEIGHT (29px) is larger than FLOOR_TILE_HEIGHT (20px)
        // Use overlap to ensure tiles connect without gaps
        int floorTileHeight = (int)(org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_HEIGHT * context.zoom);
        int overlap = height - floorTileHeight; // 9px at zoom=1.0
        // Position wall so bottom of first row (viewZ=0) aligns with top of floor tile
        // Floor tiles are centered at baseScreenPos.y, so top is at baseScreenPos.y - floorTileHeight/2
        // Wall bottom should be at floor top, so wall top is at floorTop - height
        int floorTop = baseScreenPos.y - floorTileHeight / 2;
        int screenY = floorTop - height - (viewZ * (height - overlap));
        
        g.drawImage(wallTile, screenX, screenY, width, height, null);
    }
    
    private void renderNorthWallSegment(Graphics2D g, double worldX, double worldY, int viewZ, RenderContext context, RenderableWall wall) {
        // North walls use tiles_wall02.png (wall_rock)
        TileSet wallTiles = TileSet.wall_rock;
        // Use tile (0,0) for all viewZ values
        BufferedImage wallTile = wallTiles.getTile(0, 0);
        
        var wallStart = wall.getStart();
        int width = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_WIDTH * context.zoom);
        int height = (int)(org.entos.fairlight.core.config.RenderingConstants.WALL_TILE_HEIGHT * context.zoom);
        
        // For north walls: use base position (z=0) for correct isometric X/Y projection
        // Then stack tiles manually with WALL_TILE_HEIGHT spacing (29px)
        // Same approach as west walls
        Point baseScreenPos = context.viewport.worldToScreen(worldX, worldY, wallStart.z);
        
        // Center tile horizontally
        int screenX = baseScreenPos.x - width / 2;
        
        // Stack tiles with overlap to eliminate gaps
        // WALL_TILE_HEIGHT (29px) is larger than FLOOR_TILE_HEIGHT (20px)
        // Use overlap to ensure tiles connect without gaps
        int floorTileHeight = (int)(org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_HEIGHT * context.zoom);
        int overlap = height - floorTileHeight; // 9px at zoom=1.0
        // Position wall so bottom of first row (viewZ=0) aligns with top of floor tile
        // Floor tiles are centered at baseScreenPos.y, so top is at baseScreenPos.y - floorTileHeight/2
        // Wall bottom should be at floor top, so wall top is at floorTop - height
        int floorTop = baseScreenPos.y - floorTileHeight / 2;
        int screenY = floorTop - height - (viewZ * (height - overlap));
        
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
        final Viewport viewport;
        final double zoom;
        
        RenderContext(Viewport viewport) {
            this.viewport = viewport;
            this.zoom = viewport.getZoom();
        }
    }
}
