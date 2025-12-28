package org.entos.fairlight.core.config;

/**
 * Constants for rendering system
 */
public final class RenderingConstants {
    private RenderingConstants() {} // Prevent instantiation
    
    // Tile dimensions (isometric)
    public static final int FLOOR_TILE_WIDTH = 40;
    public static final int FLOOR_TILE_HEIGHT = 20;
    public static final int WALL_TILE_WIDTH = 20;
    public static final int WALL_TILE_HEIGHT = 29;
    public static final int WALL_TITLE_HEIGHT_OFFSET = 9; // Height offset for isometric rendering of walls
    
    // Render offset
    public static final int RENDER_OFFSET_X = 100;
    
    // Viewport settings
    public static final double MIN_ZOOM = 0.5;
    public static final double MAX_ZOOM = 2.0;
    public static final double DEFAULT_ZOOM = 1.0;
    public static final double VISIBLE_BOUNDS_MARGIN = 5.0; // Extra tiles for safety
    
    // Buffer strategy
    public static final int BUFFER_STRATEGY_BUFFERS = 3;
    public static final int BUFFER_STRATEGY_MAX_ATTEMPTS = 20;
    public static final int BUFFER_STRATEGY_RETRY_DELAY_MS = 50;
    
    // Background color
    public static final int BACKGROUND_R = 20;
    public static final int BACKGROUND_G = 20;
    public static final int BACKGROUND_B = 30;
}

