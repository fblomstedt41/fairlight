package org.entos.fairlight.world.data;

import java.util.List;

/**
 * JSON definition for a complete level/castle
 */
public class LevelDefinition {
    public String name;
    public String description;
    public List<RoomDefinition> rooms;
    public List<TransitionDefinition> transitions;
    
    public static class RoomDefinition {
        public String id;
        public String name;
        public Bounds bounds;
        public int floorLevel; // Z-level (0 = ground, 1 = first floor, etc.)
        public List<WallDefinition> walls;
        public List<ObjectDefinition> objects;
        public String floorTexture;
        public String wallTexture;
    }
    
    public static class Bounds {
        public double minX;
        public double minY;
        public double maxX;
        public double maxY;
        public double minZ;
        public double maxZ;
    }
    
    public static class WallDefinition {
        public Point3D start;
        public Point3D end;
        public double height;
        public String texture;
        public boolean solid;
        public List<OpeningDefinition> openings; // Optional openings/gaps in the wall
    }
    
    public static class OpeningDefinition {
        public double start; // Position along wall (0.0 to 1.0)
        public double end;   // End position along wall
        public double minZ;  // Minimum Z (height) of opening
        public double maxZ;  // Maximum Z (height) of opening
    }
    
    public static class ObjectDefinition {
        public String id;
        public String type; // "barrel", "chair", "table", "chest", "torch", "tree", "pole", etc.
        public Point3D position;
        public boolean climbable;
        public boolean interactive;
        public Boolean fixed;        // Cannot be moved (null = false)
        public Boolean movable;       // Can be moved by player (null = false)
        public Boolean pushable;      // Can be pushed/knocked (null = false)
        public Boolean wallMounted;  // Attached to a wall (null = false)
        public Boolean solid;         // Blocks movement (null = true, unless climbable)
        public String wallId;         // Which wall (if wallMounted)
        public Double wallPosition;   // Position along wall 0.0-1.0 (if wallMounted)
        public Double weight;         // Weight for push mechanics
        
        // Sprite information
        public String sprite;
        public Integer spriteWidth;   // Optional: custom sprite width
        public Integer spriteHeight;  // Optional: custom sprite height
        
        // Dimensions (in world units)
        public Double width;          // Width in world units (default: 1.0)
        public Double length;         // Length in world units (default: 1.0)
        public Double height;         // Height in world units (default: 1.0)
        
        // Multi-part rendering (for tall/wide objects)
        public List<SpritePartDefinition> spriteParts; // Optional: for multi-part objects
        
        // Animation (optional)
        public AnimationDefinition animation; // Optional: for animated objects
    }
    
    public static class SpritePartDefinition {
        public String part;           // Part name: "base", "middle", "top", etc.
        public double z;              // Z-offset in world units
        public String sprite;         // Sprite path for this part
        public Double offsetX;        // Pixel offset X (default: 0)
        public Double offsetY;        // Pixel offset Y (default: 0)
    }
    
    public static class AnimationDefinition {
        public Integer frameCount;     // Number of animation frames
        public Integer frameDuration; // Milliseconds per frame
        public Boolean looping;       // Loop animation (default: true)
    }
    
    public static class TransitionDefinition {
        public String fromRoom;
        public String toRoom;
        public Bounds triggerArea; // When player enters this area, transition occurs
        public Point3D spawnPosition; // Where player spawns in new room
    }
    
    public static class Point3D {
        public double x;
        public double y;
        public double z;
    }
}

