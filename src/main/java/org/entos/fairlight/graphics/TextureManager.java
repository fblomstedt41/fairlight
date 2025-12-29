package org.entos.fairlight.graphics;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages texture mappings from JSON names to TileSets
 * Now uses FloorTextureRegistry for new floor textures
 */
public class TextureManager {
    private static final Map<String, TileSet> floorTextures = new HashMap<>();
    private static final Map<String, TileSet> wallTextures = new HashMap<>();
    
    // New sprite sheet for floor textures
    private static SpriteSheet floorSpriteSheet = null;
    
    static {
        // Try to load new floor sprite sheet
        try {
            floorSpriteSheet = new SpriteSheet(
                FloorTextureRegistry.getSpriteSheet(),
                FloorTextureRegistry.getTileWidth(),
                FloorTextureRegistry.getTileHeight()
            );
        } catch (Exception e) {
            // Fallback to legacy if new sheet not available
            floorSpriteSheet = null;
        }
        
        // Initialize floor textures (legacy fallback)
        floorTextures.put("wood", TileSet.floor_wood);
        floorTextures.put("grass", TileSet.floor_grass);
        floorTextures.put("stone", TileSet.floor_grass); // Fixed: use grass instead of wood
        floorTextures.put("default", TileSet.floor_grass);
        
        // Initialize wall textures
        wallTextures.put("brick", TileSet.wall_brick);
        wallTextures.put("rock", TileSet.wall_rock);
        wallTextures.put("stone", TileSet.wall_brick); // Use wall_brick (tiles_wall01.png) for stone (west walls)
        wallTextures.put("default", TileSet.wall_brick);
    }
    
    /**
     * Get floor TileSet by texture name
     * Uses FloorTextureRegistry if new sprite sheet is available
     */
    public static TileSet getFloorTexture(String textureName) {
        // Try new system first
        if (floorSpriteSheet != null) {
            try {
                int index = FloorTextureRegistry.getTextureIndex(textureName);
                // Create a temporary TileSet wrapper for the sprite sheet
                return new FloorTileSetWrapper(floorSpriteSheet, index);
            } catch (Exception e) {
                // Fallback to legacy
            }
        }
        
        // Legacy fallback
        if (textureName == null || textureName.isEmpty()) {
            return floorTextures.get("default");
        }
        return floorTextures.getOrDefault(textureName.toLowerCase(), floorTextures.get("default"));
    }
    
    /**
     * Get wall TileSet by texture name
     */
    public static TileSet getWallTexture(String textureName) {
        if (textureName == null || textureName.isEmpty()) {
            return wallTextures.get("default");
        }
        return wallTextures.getOrDefault(textureName.toLowerCase(), wallTextures.get("default"));
    }
    
    /**
     * Register a new floor texture
     */
    public static void registerFloorTexture(String name, TileSet tileSet) {
        floorTextures.put(name.toLowerCase(), tileSet);
    }
    
    /**
     * Register a new wall texture
     */
    public static void registerWallTexture(String name, TileSet tileSet) {
        wallTextures.put(name.toLowerCase(), tileSet);
    }
}

