package org.entos.fairlight.world.data;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.world.Collidable;
import org.entos.fairlight.world.GameObject;
import org.entos.fairlight.world.systems.CollisionSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents an object in the world (barrel, chair, table, torch, etc.)
 * Pure data - no rendering dependencies
 * 
 * Object types:
 * - Fixed: Cannot be moved (walls, furniture bolted down)
 * - Movable: Can be moved by player
 * - Pushable: Can be pushed/knocked around
 * - Wall-mounted: Attached to a wall (torches, paintings)
 * 
 * Implements Collidable for generic collision detection
 */
public class WorldObject implements Collidable, GameObject {
    private String id;
    private String type;
    private double x, y, z;
    private boolean climbable;
    private boolean interactive;
    private boolean fixed;        // Cannot be moved
    private boolean movable;       // Can be moved by player
    private boolean pushable;      // Can be pushed/knocked
    private boolean wallMounted;   // Attached to a wall
    private boolean solid = true;  // Blocks movement (default: true, unless climbable)
    private String wallId;         // Which wall this is attached to (if wallMounted)
    private double wallPosition;    // Position along wall (0.0-1.0) if wallMounted
    private double weight;         // Weight for push mechanics
    private String spritePath;      // Path to sprite resource (loaded in rendering layer)
    private Integer spriteWidth;    // Custom sprite width (null = default)
    private Integer spriteHeight;   // Custom sprite height (null = default)
    private double width = 1.0;     // Width in world units
    private double length = 1.0;    // Length in world units
    private double height = 1.0;    // Height in world units
    private List<SpritePart> spriteParts; // For multi-part rendering
    private boolean collected = false;
    
    /**
     * Sprite part for multi-part objects (e.g., tree with base/trunk/top)
     */
    public static class SpritePart {
        public final String partName;
        public final double z;          // Z-offset in world units
        public final String spritePath;
        public final double offsetX;    // Pixel offset X
        public final double offsetY;    // Pixel offset Y
        
        public SpritePart(String partName, double z, String spritePath, double offsetX, double offsetY) {
            this.partName = partName;
            this.z = z;
            this.spritePath = spritePath;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
        }
    }
    
    public WorldObject(String id, String type, double x, double y, double z, 
                      boolean climbable, boolean interactive, String spritePath) {
        this(id, type, x, y, z, climbable, interactive, false, false, false, 
             false, null, 0.0, 0.0, spritePath, null, null, 1.0, 1.0, 1.0, null);
    }
    
    public WorldObject(String id, String type, double x, double y, double z, 
                      boolean climbable, boolean interactive, boolean fixed,
                      boolean movable, boolean pushable, boolean wallMounted,
                      String wallId, double wallPosition, double weight, String spritePath,
                      Integer spriteWidth, Integer spriteHeight, double width, double length, double height,
                      List<SpritePart> spriteParts) {
        this(id, type, x, y, z, climbable, interactive, fixed, movable, pushable, 
             wallMounted, wallId, wallPosition, weight, spritePath, spriteWidth, spriteHeight,
             width, length, height, spriteParts, true); // Default solid = true
    }
    
    public WorldObject(String id, String type, double x, double y, double z, 
                      boolean climbable, boolean interactive, boolean fixed,
                      boolean movable, boolean pushable, boolean wallMounted,
                      String wallId, double wallPosition, double weight, String spritePath,
                      Integer spriteWidth, Integer spriteHeight, double width, double length, double height,
                      List<SpritePart> spriteParts, boolean solid) {
        this.id = id;
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.climbable = climbable;
        this.interactive = interactive;
        this.fixed = fixed;
        this.movable = movable;
        this.pushable = pushable;
        this.wallMounted = wallMounted;
        this.wallId = wallId;
        this.wallPosition = wallPosition;
        this.weight = weight;
        this.spritePath = spritePath;
        this.spriteWidth = spriteWidth;
        this.spriteHeight = spriteHeight;
        this.width = width;
        this.length = length;
        this.height = height;
        this.spriteParts = spriteParts != null ? spriteParts : new ArrayList<>();
        // Solid defaults to true, but if climbable, it's not solid (can walk through/on)
        this.solid = solid && !climbable;
    }
    
    // Collidable interface implementation
    @Override
    public boolean canClimb() {
        return climbable && !collected;
    }
    
    public boolean canInteract() {
        return interactive && !collected;
    }
    
    public void collect() {
        collected = true;
    }
    
    public boolean isCollected() {
        return collected;
    }
    
    public void setPosition(double x, double y, double z) {
        if (!fixed) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
    
    // GameObject interface implementation
    @Override
    public void setPosition(Point3D position) {
        if (!fixed && position != null) {
            this.x = position.x;
            this.y = position.y;
            this.z = position.z;
        }
    }
    
    /**
     * Push object by delta X and Y
     * Now with generic collision checking using Collidable interface
     * 
     * @param dx Delta X movement
     * @param dy Delta Y movement
     * @param collisionSystem Collision system for checking collisions (can be null for legacy behavior)
     * @param room Current room (can be null)
     * @param otherObjects List of other objects in room (excluding this object, can be null)
     * @return true if push was successful, false if blocked by collision
     */
    public boolean push(double dx, double dy, CollisionSystem collisionSystem, org.entos.fairlight.world.data.Room room, List<WorldObject> otherObjects) {
        if (!pushable || fixed || wallMounted) {
            return false;
        }
        
        double newX = x + dx;
        double newY = y + dy;
        double newZ = z; // Z doesn't change when pushing horizontally
        
        // Check collisions if collision system is available (using generic Collidable interface)
        if (collisionSystem != null && room != null && otherObjects != null) {
            // Convert other objects to Collidables (excluding self)
            List<Collidable> otherCollidables = new java.util.ArrayList<>();
            for (WorldObject obj : otherObjects) {
                if (!obj.getId().equals(this.id) && obj.isActive()) {
                    otherCollidables.add(obj);
                }
            }
            
            org.entos.fairlight.world.systems.interfaces.ICollisionSystem.CollisionResult result = collisionSystem.checkCollision(
                room,
                this, // WorldObject implements Collidable
                newX, newY, newZ,
                otherCollidables
            );
            
            if (result.canMove) {
                // Movement allowed, update position
                this.x = newX;
                this.y = newY;
                return true;
            } else {
                // Collision detected, don't move
                return false;
            }
        } else {
            // Legacy behavior: no collision checking
            this.x = newX;
            this.y = newY;
            return true;
        }
    }
    
    /**
     * Legacy push method (no collision checking)
     * @deprecated Use push(dx, dy, collisionSystem, room, otherObjects) instead
     */
    @Deprecated
    public void push(double dx, double dy) {
        if (pushable && !fixed && !wallMounted) {
            this.x += dx;
            this.y += dy;
        }
    }
    
    /**
     * Place object at a specific position (e.g., when dropping from inventory)
     * Checks collisions before placing using generic Collidable interface
     * 
     * @param newX New X position
     * @param newY New Y position
     * @param newZ New Z position
     * @param collisionSystem Collision system for checking collisions (can be null)
     * @param room Current room (can be null)
     * @param otherObjects List of other objects in room (excluding this object, can be null)
     * @return true if placement was successful, false if blocked by collision
     */
    public boolean place(double newX, double newY, double newZ, 
                        CollisionSystem collisionSystem, org.entos.fairlight.world.data.Room room, List<WorldObject> otherObjects) {
        if (fixed || wallMounted) {
            return false;
        }
        
        // Check collisions if collision system is available (using generic Collidable interface)
        if (collisionSystem != null && room != null && otherObjects != null) {
            // Convert other objects to Collidables (excluding self)
            List<Collidable> otherCollidables = new java.util.ArrayList<>();
            for (WorldObject obj : otherObjects) {
                if (!obj.getId().equals(this.id) && obj.isActive()) {
                    otherCollidables.add(obj);
                }
            }
            
            org.entos.fairlight.world.systems.interfaces.ICollisionSystem.CollisionResult result = collisionSystem.checkCollision(
                room,
                this, // WorldObject implements Collidable
                newX, newY, newZ,
                otherCollidables
            );
            
            if (result.canMove) {
                // Placement allowed, update position
                this.x = newX;
                this.y = newY;
                this.z = newZ;
                return true;
            } else {
                // Collision detected, can't place here
                return false;
            }
        } else {
            // Legacy behavior: no collision checking
            this.x = newX;
            this.y = newY;
            this.z = newZ;
            return true;
        }
    }
    
    // GameObject interface implementation
    @Override
    public String getId() { return id; }
    
    @Override
    public String getType() { return type; }
    
    // Getters (legacy support)
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public String getSpritePath() { return spritePath; }
    public boolean isFixed() { return fixed; }
    public boolean isMovable() { return movable; }
    public boolean isPushable() { return pushable; }
    public boolean isWallMounted() { return wallMounted; }
    public String getWallId() { return wallId; }
    public double getWallPosition() { return wallPosition; }
    public double getWeight() { return weight; }
    public Integer getSpriteWidth() { return spriteWidth; }
    public Integer getSpriteHeight() { return spriteHeight; }
    public double getWidth() { return width; }
    public double getLength() { return length; }
    public double getHeight() { return height; }
    public List<SpritePart> getSpriteParts() { return spriteParts; }
    public boolean hasSpriteParts() { return spriteParts != null && !spriteParts.isEmpty(); }
    // Collidable interface implementation
    @Override
    public boolean isSolid() { return solid; }
    public void setSolid(boolean solid) { this.solid = solid && !climbable; }
    
    /**
     * Calculate volume (width * length * height)
     */
    public double getVolume() {
        return width * length * height;
    }
    
    /**
     * Check if player can lift this object (based on weight and player strength)
     */
    public boolean canLift(double playerStrength) {
        return !fixed && !wallMounted && weight <= playerStrength;
    }
    
    /**
     * Check if player can push this object (based on weight and player strength)
     * Pushing requires less strength than lifting (can use body weight)
     */
    public boolean canPush(double playerStrength) {
        return pushable && !fixed && !wallMounted && weight <= playerStrength * 2.0; // Can push 2x what you can lift
    }
    
    /**
     * Check if object can be carried in inventory (based on weight and volume)
     */
    public boolean canCarry(double availableWeight, double availableVolume) {
        return !fixed && !wallMounted && weight <= availableWeight && getVolume() <= availableVolume;
    }
    
    // Collidable interface implementation
    @Override
    public Point3D getPosition() {
        return new Point3D(x, y, z);
    }
    
    @Override
    public Collidable.CollisionBounds getCollisionBounds() {
        return new Collidable.CollisionBounds(width, length, height);
    }
    
    @Override
    public String getCollisionId() {
        return id;
    }
    
    // isSolid() and canClimb() already exist above with @Override, they implement Collidable interface
    
    @Override
    public boolean isActive() {
        return !collected;
    }
}

