package org.entos.fairlight.graphics;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry for floor texture mappings
 * Maps texture names to sprite sheet positions
 */
public class FloorTextureRegistry {
    private static final Map<String, Integer> TEXTURE_MAP = new HashMap<>();
    private static final String SPRITE_SHEET = "/sprites/tiles_floor.png";
    private static final int TILE_WIDTH = 40;
    private static final int TILE_HEIGHT = 20;
    private static final int TILES_PER_ROW = 8;
    
    static {
        // Initialize texture mappings
        // Format: texture name -> sprite index in sheet
        
        // Grass types (Row 0)
        TEXTURE_MAP.put("GREEN_GRASS", 0);
        TEXTURE_MAP.put("DARK_GRASS", 1);
        TEXTURE_MAP.put("BROWN_GRASS", 2);
        TEXTURE_MAP.put("LIGHT_GRASS", 3);
        
        // Stone types (Row 0, continued)
        TEXTURE_MAP.put("STONE", 4);
        TEXTURE_MAP.put("COBBLESTONE", 5);
        TEXTURE_MAP.put("GRAVEL", 6);
        TEXTURE_MAP.put("DIRT", 7);
        
        // Wood types (Row 1)
        TEXTURE_MAP.put("PLANK_WOOD", 8);
        TEXTURE_MAP.put("DARK_WOOD", 9);
        TEXTURE_MAP.put("MOSS", 10);
        TEXTURE_MAP.put("SAND", 11);
        
        // Special surfaces (Row 1, continued)
        TEXTURE_MAP.put("WATER", 12);
        TEXTURE_MAP.put("LAVA", 13);
        TEXTURE_MAP.put("ICE", 14);
        TEXTURE_MAP.put("SNOW", 15);
        
        // Brick types (Row 2)
        TEXTURE_MAP.put("BRICK_RED", 16);
        TEXTURE_MAP.put("BRICK_GRAY", 17);
        TEXTURE_MAP.put("MARBLE", 18);
        TEXTURE_MAP.put("TILES", 19);
        
        // Carpet types (Row 2, continued)
        TEXTURE_MAP.put("CARPET_RED", 20);
        TEXTURE_MAP.put("CARPET_BLUE", 21);
        TEXTURE_MAP.put("CARPET_GREEN", 22);
        TEXTURE_MAP.put("CARPET_GOLD", 23);
        
        // Metal types (Row 3)
        TEXTURE_MAP.put("METAL", 24);
        TEXTURE_MAP.put("RUSTY_METAL", 25);
        TEXTURE_MAP.put("GRID", 26);
        TEXTURE_MAP.put("VOID", 27);
        
        // Other types (Row 3, continued)
        TEXTURE_MAP.put("MUD", 28);
        TEXTURE_MAP.put("CLAY", 29);
        TEXTURE_MAP.put("ROCK", 30);
        TEXTURE_MAP.put("CRYSTAL", 31);
        
        // Aliases for common names
        TEXTURE_MAP.put("grass", TEXTURE_MAP.get("GREEN_GRASS"));
        TEXTURE_MAP.put("stone", TEXTURE_MAP.get("STONE"));
        TEXTURE_MAP.put("wood", TEXTURE_MAP.get("PLANK_WOOD"));
        TEXTURE_MAP.put("default", TEXTURE_MAP.get("STONE"));
    }
    
    /**
     * Get sprite index for a texture name
     * @param textureName Name of the texture (e.g., "GREEN_GRASS", "stone")
     * @return Sprite index, or 0 (GREEN_GRASS) if not found
     */
    public static int getTextureIndex(String textureName) {
        if (textureName == null) {
            return TEXTURE_MAP.get("default");
        }
        String upperName = textureName.toUpperCase();
        return TEXTURE_MAP.getOrDefault(upperName, TEXTURE_MAP.get("default"));
    }
    
    /**
     * Get sprite sheet path for floor textures
     */
    public static String getSpriteSheet() {
        return SPRITE_SHEET;
    }
    
    /**
     * Get tile dimensions
     */
    public static int getTileWidth() {
        return TILE_WIDTH;
    }
    
    public static int getTileHeight() {
        return TILE_HEIGHT;
    }
    
    public static int getTilesPerRow() {
        return TILES_PER_ROW;
    }
    
    /**
     * Check if a texture exists
     */
    public static boolean hasTexture(String textureName) {
        if (textureName == null) return false;
        return TEXTURE_MAP.containsKey(textureName.toUpperCase());
    }
    
    /**
     * Get all available texture names
     */
    public static java.util.Set<String> getAvailableTextures() {
        return TEXTURE_MAP.keySet();
    }
}

