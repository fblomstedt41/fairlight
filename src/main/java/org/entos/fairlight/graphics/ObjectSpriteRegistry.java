package org.entos.fairlight.graphics;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry for 3D object sprite mappings
 * Maps object type names to sprite sheet positions
 */
public class ObjectSpriteRegistry {
    private static final Map<String, Integer> OBJECT_MAP = new HashMap<>();
    private static final String SPRITE_SHEET = "/sprites/tiles_objects.png";
    private static final int SPRITE_WIDTH = 64;
    private static final int SPRITE_HEIGHT = 64;
    private static final int SPRITES_PER_ROW = 8;
    
    static {
        // Row 0: Light sources
        OBJECT_MAP.put("TORCH", 0);
        OBJECT_MAP.put("CANDLE", 1);
        OBJECT_MAP.put("LANTERN", 2);
        OBJECT_MAP.put("BRAZIER", 3);
        OBJECT_MAP.put("FIRE_PIT", 4);
        OBJECT_MAP.put("GLOWING_ORB", 5);
        OBJECT_MAP.put("CRYSTAL_LIGHT", 6);
        OBJECT_MAP.put("MAGIC_LAMP", 7);
        
        // Row 1: Rocks and stones
        OBJECT_MAP.put("SMALL_ROCK", 8);
        OBJECT_MAP.put("MEDIUM_ROCK", 9);
        OBJECT_MAP.put("LARGE_BOULDER", 10);
        OBJECT_MAP.put("STONE_PILE", 11);
        OBJECT_MAP.put("GRAVEL_PILE", 12);
        OBJECT_MAP.put("CRYSTAL_SHARD", 13);
        OBJECT_MAP.put("GEM_STONE", 14);
        OBJECT_MAP.put("PRECIOUS_STONE", 15);
        
        // Row 2: Nature
        OBJECT_MAP.put("TREE_SMALL", 16);
        OBJECT_MAP.put("TREE_LARGE", 17);
        OBJECT_MAP.put("BUSH", 18);
        OBJECT_MAP.put("FERN", 19);
        OBJECT_MAP.put("FLOWERS", 20);
        OBJECT_MAP.put("MUSHROOM", 21);
        OBJECT_MAP.put("LOG", 22);
        OBJECT_MAP.put("STUMP", 23);
        
        // Row 3: Containers
        OBJECT_MAP.put("BARREL", 24);
        OBJECT_MAP.put("CRATE", 25);
        OBJECT_MAP.put("CHEST_WOOD", 26);
        OBJECT_MAP.put("CHEST_METAL", 27);
        OBJECT_MAP.put("SACK", 28);
        OBJECT_MAP.put("BAG", 29);
        OBJECT_MAP.put("BASKET", 30);
        OBJECT_MAP.put("POT", 31);
        
        // Row 4: Furniture
        OBJECT_MAP.put("TABLE_SMALL", 32);
        OBJECT_MAP.put("TABLE_LARGE", 33);
        OBJECT_MAP.put("CHAIR", 34);
        OBJECT_MAP.put("STOOL", 35);
        OBJECT_MAP.put("BED", 36);
        OBJECT_MAP.put("BENCH", 37);
        OBJECT_MAP.put("CABINET", 38);
        OBJECT_MAP.put("WARDROBE", 39);
        
        // Row 5: Kitchen items
        OBJECT_MAP.put("PITCHER", 40);
        OBJECT_MAP.put("JUG", 41);
        OBJECT_MAP.put("BOWL", 42);
        OBJECT_MAP.put("PLATE", 43);
        OBJECT_MAP.put("CUP", 44);
        OBJECT_MAP.put("MUG", 45);
        OBJECT_MAP.put("BREAD_LOAF", 46);
        OBJECT_MAP.put("APPLE", 47);
        
        // Row 6: Tools and weapons
        OBJECT_MAP.put("KEY", 48);
        OBJECT_MAP.put("LOCKPICK", 49);
        OBJECT_MAP.put("KNIFE", 50);
        OBJECT_MAP.put("SWORD", 51);
        OBJECT_MAP.put("SHIELD", 52);
        OBJECT_MAP.put("HELMET", 53);
        OBJECT_MAP.put("AXE", 54);
        OBJECT_MAP.put("HAMMER", 55);
        
        // Row 7: Decorative items
        OBJECT_MAP.put("FLAG", 56);
        OBJECT_MAP.put("BANNER", 57);
        OBJECT_MAP.put("TAPESTRY", 58);
        OBJECT_MAP.put("PAINTING", 59);
        OBJECT_MAP.put("SCROLL", 60);
        OBJECT_MAP.put("BOOK", 61);
        OBJECT_MAP.put("CANDELABRA", 62);
        OBJECT_MAP.put("VASE", 63);
        
        // Row 8: Special items
        OBJECT_MAP.put("DIAMOND", 64);
        OBJECT_MAP.put("CROSS", 65);
        OBJECT_MAP.put("AMULET", 66);
        OBJECT_MAP.put("RING", 67);
        OBJECT_MAP.put("COIN", 68);
        OBJECT_MAP.put("TREASURE_CHEST", 69);
        OBJECT_MAP.put("SKULL", 70);
        OBJECT_MAP.put("BONE", 71);
        
        // Row 9: Structures
        OBJECT_MAP.put("WELL", 72);
        OBJECT_MAP.put("FOUNTAIN", 73);
        OBJECT_MAP.put("STATUE", 74);
        OBJECT_MAP.put("PILLAR", 75);
        OBJECT_MAP.put("ARCH", 76);
        OBJECT_MAP.put("GATE", 77);
        OBJECT_MAP.put("DOOR_WOOD", 78);
        OBJECT_MAP.put("DOOR_METAL", 79);
        
        // Row 10: Wall-mounted
        OBJECT_MAP.put("SHELF_WALL", 80);
        OBJECT_MAP.put("TORCH_WALL", 81);
        OBJECT_MAP.put("SIGN", 82);
        OBJECT_MAP.put("SHIELD_WALL", 83);
        OBJECT_MAP.put("SWORD_WALL", 84);
        OBJECT_MAP.put("TROPHY", 85);
        OBJECT_MAP.put("MIRROR", 86);
        OBJECT_MAP.put("CLOCK", 87);
        
        // Row 11: Miscellaneous
        OBJECT_MAP.put("LADDER", 88);
        OBJECT_MAP.put("ROPE", 89);
        OBJECT_MAP.put("CHAIN", 90);
        OBJECT_MAP.put("ANVIL", 91);
        OBJECT_MAP.put("FORGE", 92);
        OBJECT_MAP.put("BELL", 93);
        OBJECT_MAP.put("GONG", 94);
        OBJECT_MAP.put("DRUM", 95);
        
        // Aliases for common names
        OBJECT_MAP.put("torch", OBJECT_MAP.get("TORCH"));
        OBJECT_MAP.put("barrel", OBJECT_MAP.get("BARREL"));
        OBJECT_MAP.put("chest", OBJECT_MAP.get("CHEST_WOOD"));
        OBJECT_MAP.put("table", OBJECT_MAP.get("TABLE_SMALL"));
        OBJECT_MAP.put("chair", OBJECT_MAP.get("CHAIR"));
        OBJECT_MAP.put("well", OBJECT_MAP.get("WELL"));
        OBJECT_MAP.put("key", OBJECT_MAP.get("KEY"));
        OBJECT_MAP.put("sword", OBJECT_MAP.get("SWORD"));
        OBJECT_MAP.put("shield", OBJECT_MAP.get("SHIELD"));
        OBJECT_MAP.put("diamond", OBJECT_MAP.get("DIAMOND"));
    }
    
    /**
     * Get sprite index for an object type
     * @param objectType Type of object (e.g., "TORCH", "BARREL", "chest")
     * @return Sprite index, or 0 (TORCH) if not found
     */
    public static int getObjectIndex(String objectType) {
        if (objectType == null) {
            return OBJECT_MAP.get("TORCH");
        }
        String upperType = objectType.toUpperCase();
        return OBJECT_MAP.getOrDefault(upperType, OBJECT_MAP.get("TORCH"));
    }
    
    /**
     * Get sprite sheet path for objects
     */
    public static String getSpriteSheet() {
        return SPRITE_SHEET;
    }
    
    /**
     * Get sprite dimensions
     */
    public static int getSpriteWidth() {
        return SPRITE_WIDTH;
    }
    
    public static int getSpriteHeight() {
        return SPRITE_HEIGHT;
    }
    
    public static int getSpritesPerRow() {
        return SPRITES_PER_ROW;
    }
    
    /**
     * Check if an object type exists
     */
    public static boolean hasObject(String objectType) {
        if (objectType == null) return false;
        return OBJECT_MAP.containsKey(objectType.toUpperCase());
    }
    
    /**
     * Get all available object types
     */
    public static java.util.Set<String> getAvailableObjects() {
        return OBJECT_MAP.keySet();
    }
}

