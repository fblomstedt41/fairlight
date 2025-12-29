package org.entos.fairlight.graphics.viewport;

import org.entos.fairlight.core.config.RenderingConstants;

import java.awt.Point;

/**
 * Viewport handles camera and coordinate transformations.
 * 
 * Separates world coordinates from rendering coordinates.
 * Provides isometric projection and frustum culling support.
 * 
 * Responsibilities:
 * - Camera position management
 * - World-to-screen coordinate transformation
 * - Zoom level management
 * - Visible bounds calculation for culling
 */
public class Viewport {
    // Camera position in world coordinates
    private double cameraX;
    private double cameraY;
    private double cameraZ;
    private double zoom = org.entos.fairlight.core.config.RenderingConstants.DEFAULT_ZOOM;
    
    // Screen dimensions
    private int screenWidth;
    private int screenHeight;
    
    // Legacy rendering origin (calculated from camera)
    private int origX;
    private int origY;
    
    // Import constants
    private static final int FLOOR_TILE_WIDTH = org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_WIDTH;
    private static final int FLOOR_TILE_HEIGHT = org.entos.fairlight.core.config.RenderingConstants.FLOOR_TILE_HEIGHT;
    
    public Viewport(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        // Don't call updateOrigin() here - camera not set yet
        // Will be called when camera is first set
        this.origX = screenWidth / 2;
        this.origY = screenHeight / 2;
    }
    
    /**
     * Set camera position (world coordinates)
     */
    public void setCamera(double x, double y, double z) {
        this.cameraX = x;
        this.cameraY = y;
        this.cameraZ = z;
        updateOrigin();
    }
    
    /**
     * Set zoom level
     */
    public void setZoom(double zoom) {
        this.zoom = Math.max(org.entos.fairlight.core.config.RenderingConstants.MIN_ZOOM, 
                            Math.min(org.entos.fairlight.core.config.RenderingConstants.MAX_ZOOM, zoom));
        updateOrigin();
    }
    
    /**
     * Update rendering origin based on camera position.
     * Centers the camera position at screen center.
     * When camera is at (cameraX, cameraY), that world position should render at screen center.
     */
    private void updateOrigin() {
        // When rendering camera position itself (relX=0, relY=0):
        // screenX = (0 - 0) * FLOOR_TILE_WIDTH / 2.0 * zoom = 0
        // screenY = (0 + 0) * FLOOR_TILE_HEIGHT / 2.0 * zoom = 0
        // Then we add origin to get final position
        // We want: 0 + origX = screenWidth / 2
        // So: origX = screenWidth / 2
        // Same for Y: origY = screenHeight / 2
        
        // This centers the camera position (which is the player position) at screen center
        this.origX = screenWidth / 2;
        this.origY = screenHeight / 2;
    }
    
    /**
     * Convert world coordinates to screen coordinates (isometric projection)
     * Camera is already handled in origX/origY
     */
    public Point worldToScreen(double x, double y, double z) {
        // Relative to camera
        double relX = x - cameraX;
        double relY = y - cameraY;
        double relZ = z - cameraZ;
        
        // Legacy isometric projection
        double screenX = (relX - relY) * FLOOR_TILE_WIDTH / 2.0 * zoom;
        double screenY = (relX + relY) * FLOOR_TILE_HEIGHT / 2.0 * zoom - relZ * FLOOR_TILE_HEIGHT * zoom;
        
        // Add origin (which already accounts for camera)
        screenX += origX;
        screenY += origY;
        
        return new Point((int)screenX, (int)screenY);
    }
    
    /**
     * Get visible bounds in world coordinates
     */
    public ViewBounds getVisibleBounds() {
        // Calculate approximate visible area
        double margin = org.entos.fairlight.core.config.RenderingConstants.VISIBLE_BOUNDS_MARGIN;
        double visibleWidth = screenWidth / (FLOOR_TILE_WIDTH * zoom) + margin;
        double visibleHeight = screenHeight / (FLOOR_TILE_HEIGHT * zoom) + margin;
        
        return new ViewBounds(
            cameraX - visibleWidth / 2,
            cameraY - visibleHeight / 2,
            cameraX + visibleWidth / 2,
            cameraY + visibleHeight / 2
        );
    }
    
    /**
     * Calculate visible room layers based on zoom level
     * @return Number of room layers visible (0 = only primary, 1 = primary + neighbors, etc.)
     */
    public int getVisibleRoomLayers() {
        if (zoom >= 1.5) return 0;      // Only primary room
        if (zoom >= 1.0) return 1;      // Primary + 6 neighbors (7 rooms)
        if (zoom >= 0.5) return 2;      // Primary + 12 neighbors (13 rooms)
        if (zoom >= 0.25) return 3;     // Primary + 24 neighbors (25 rooms)
        if (zoom >= 0.125) return 4;     // Primary + 48 neighbors (49 rooms)
        return 5;                       // Even more rooms
    }
    
    // Getters
    public int getOrigX() { return origX; }
    public int getOrigY() { return origY; }
    public double getZoom() { return zoom; }
    public int getScreenWidth() { return screenWidth; }
    public int getScreenHeight() { return screenHeight; }
    public double getCameraX() { return cameraX; }
    public double getCameraY() { return cameraY; }
    public double getCameraZ() { return cameraZ; }
    
    /**
     * Visible bounds in world coordinates
     */
    public static class ViewBounds {
        public final double minX, minY, maxX, maxY;
        
        public ViewBounds(double minX, double minY, double maxX, double maxY) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }
    }
}

