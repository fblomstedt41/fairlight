package org.entos.fairlight.core.config;

/**
 * Game configuration constants
 */
public final class GameConstants {
    private GameConstants() {} // Prevent instantiation
    
    // Display settings
    public static final int DEFAULT_WINDOW_WIDTH = 1024;
    public static final int DEFAULT_WINDOW_HEIGHT = 768;
    public static final String GAME_TITLE = "Fairlight Clone V2";
    
    // Game loop
    public static final int TARGET_FPS = 60;
    
    // Menu settings
    public static final long MENU_MOVE_DELAY_MS = 200;
    
    // Player physics
    public static final double GRAVITY = 9.8;
    public static final double PLAYER_DECELERATION = 0.8;
    public static final double CLIMB_OFFSET = 0.5; // Z offset when climbing objects
    
    // Interaction
    public static final double INTERACTION_RANGE = 1.5;
    
    // Inventory
    public static final int DEFAULT_INVENTORY_SIZE = 10;
}

