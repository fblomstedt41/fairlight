package org.entos.fairlight.entities;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.graphics.Animation;
import org.entos.fairlight.graphics.SpriteSheet;
import org.entos.fairlight.world.Collidable;
import org.entos.fairlight.world.systems.CollisionSystem;
import org.entos.fairlight.world.GameObject;
import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.data.WorldObject;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Player entity with animations and state
 * 
 * Implements both Entity (for game logic) and Collidable (for collision detection)
 */
public class Player implements Entity, Collidable, GameObject {
    private double x, y, z;
    private double velocityX, velocityY, velocityZ;
    private double walkSpeed;
    private double runSpeed;
    private double jumpHeight;
    
    // Player capabilities
    private double strength;        // Max weight player can lift/push
    private double maxCarryWeight; // Max total weight in inventory
    private double maxCarryVolume; // Max total volume in inventory
    
    private SpriteSheet spriteSheet;
    private Map<String, Animation> animations;
    private String currentAnimation;
    private String currentDirection = "south"; // north, south, east, west
    private boolean facingRight = true;
    
    private int health;
    private int maxHealth;
    
    private boolean onGround = true;
    private boolean crouching = false;
    private boolean running = false;
    
    // Collision system and current room (set by game)
    private CollisionSystem collisionSystem;
    private Room currentRoom;
    private List<WorldObject> roomObjects;
    
    // Player dimensions for collision
    private static final double PLAYER_WIDTH = 0.5;
    private static final double PLAYER_LENGTH = 0.5;
    private static final double PLAYER_HEIGHT = 1.0;
    
    public Player(PlayerDefinition def) {
        this.walkSpeed = def.walkSpeed;
        this.runSpeed = def.runSpeed;
        this.jumpHeight = def.jumpHeight;
        this.maxHealth = def.maxHealth;
        this.health = def.startHealth;
        
        // Player capabilities (with defaults)
        this.strength = def.strength != null ? def.strength : 50.0;
        this.maxCarryWeight = def.maxCarryWeight != null ? def.maxCarryWeight : 100.0;
        this.maxCarryVolume = def.maxCarryVolume != null ? def.maxCarryVolume : 50.0;
        
        // Load sprite sheet
        try {
            spriteSheet = new SpriteSheet(def.spriteSheet, def.spriteWidth, def.spriteHeight);
        } catch (Exception e) {
            // Create placeholder if sprite sheet not found
            spriteSheet = createPlaceholderSpriteSheet(def.spriteWidth, def.spriteHeight);
        }
        
        // Create animations
        animations = new HashMap<>();
        for (var entry : def.animations.entrySet()) {
            var animDef = entry.getValue();
            Animation anim = new Animation(spriteSheet, animDef.startFrame, 
                                          animDef.frameCount, animDef.frameDuration, 
                                          animDef.looping);
            animations.put(entry.getKey(), anim);
        }
        
        // Start with idle animation (fallback to first available if direction-specific not found)
        if (animations.containsKey("idle_south")) {
            setAnimation("idle_south");
        } else if (animations.containsKey("idle")) {
            setAnimation("idle");
        } else if (!animations.isEmpty()) {
            setAnimation(animations.keySet().iterator().next());
        }
    }
    
    public void update(double deltaTime) {
        updatePhysics(deltaTime);
        updateAnimation();
        applyDeceleration();
    }
    
    /**
     * Set collision system and current room for collision checking
     */
    public void setCollisionContext(CollisionSystem collisionSystem, Room currentRoom, List<WorldObject> roomObjects) {
        this.collisionSystem = collisionSystem;
        this.currentRoom = currentRoom;
        this.roomObjects = roomObjects;
    }
    
    private void updatePhysics(double deltaTime) {
        // Calculate desired new position
        double newX = x + velocityX * deltaTime;
        double newY = y + velocityY * deltaTime;
        double newZ = z + velocityZ * deltaTime;
        
        // Check collisions BEFORE updating position (using generic Collidable interface)
        if (collisionSystem != null && currentRoom != null && roomObjects != null) {
            // Convert WorldObjects to Collidables
            List<Collidable> otherCollidables = new java.util.ArrayList<>();
            for (WorldObject obj : roomObjects) {
                if (obj.isSolid() && !obj.canClimb() && !obj.isCollected()) {
                    otherCollidables.add(obj);
                }
            }
            
            org.entos.fairlight.world.systems.interfaces.ICollisionSystem.CollisionResult result = collisionSystem.checkCollision(
                currentRoom,
                this, // Player implements Collidable
                newX, newY, newZ,
                otherCollidables
            );
            
            if (result.canMove) {
                // Movement allowed, update position
                x = newX;
                y = newY;
                z = newZ;
            } else {
                // Collision detected, stop movement in that direction
                if (result.type == org.entos.fairlight.world.systems.interfaces.ICollisionSystem.CollisionType.WALL || 
                    result.type == org.entos.fairlight.world.systems.interfaces.ICollisionSystem.CollisionType.OBJECT) {
                    // Stop horizontal movement on collision
                    velocityX = 0;
                    velocityY = 0;
                }
                // Still allow Z movement (gravity) unless it's a floor collision
                // Z collision is handled separately below
            }
        } else {
            // No collision system, update position directly (legacy behavior)
            x = newX;
            y = newY;
            z = newZ;
        }
        
        // Apply gravity
        if (!onGround) {
            velocityZ -= org.entos.fairlight.core.config.GameConstants.GRAVITY * deltaTime;
            // Update fall animation if falling
            if (velocityZ < 0 && !crouching) {
                setAnimation("fall_" + currentDirection);
            }
            if (z <= 0) {
                z = 0;
                velocityZ = 0;
                onGround = true;
                // Return to idle or walk animation when landing
                if (velocityX == 0 && velocityY == 0) {
                    setAnimation("idle_" + currentDirection);
                }
            }
        }
    }
    
    private void updateAnimation() {
        if (currentAnimation != null && animations.containsKey(currentAnimation)) {
            animations.get(currentAnimation).update();
        }
    }
    
    private void applyDeceleration() {
        velocityX *= org.entos.fairlight.core.config.GameConstants.PLAYER_DECELERATION;
        velocityY *= org.entos.fairlight.core.config.GameConstants.PLAYER_DECELERATION;
    }
    
    public void move(double dx, double dy, boolean run) {
        running = run;
        double speed = run ? runSpeed : walkSpeed;
        velocityX = dx * speed;
        velocityY = dy * speed;
        
        if (dx != 0 || dy != 0) {
            // Determine direction based on movement
            if (Math.abs(dy) > Math.abs(dx)) {
                // Vertical movement dominates
                currentDirection = dy < 0 ? "north" : "south";
            } else {
                // Horizontal movement dominates
                currentDirection = dx > 0 ? "east" : "west";
                facingRight = dx >= 0;
            }
            
            String animName = (run ? "run" : "walk") + "_" + currentDirection;
            setAnimation(animName);
        } else {
            // Use current direction for idle
            setAnimation("idle_" + currentDirection);
        }
    }
    
    public void jump() {
        if (onGround && !crouching) {
            velocityZ = jumpHeight;
            onGround = false;
            setAnimation("jump_" + currentDirection);
        }
    }
    
    public void crouch(boolean crouch) {
        crouching = crouch;
        if (crouching) {
            setAnimation("crouch_" + currentDirection);
        } else if (velocityX == 0 && velocityY == 0) {
            setAnimation("idle_" + currentDirection);
        }
    }
    
    private void setAnimation(String name) {
        if (currentAnimation != null && currentAnimation.equals(name)) {
            return;
        }
        
        if (animations.containsKey(name)) {
            if (currentAnimation != null) {
                animations.get(currentAnimation).stop();
            }
            currentAnimation = name;
            animations.get(name).play();
        } else {
            // Fallback: try to find similar animation
            // e.g., if "walk_north" not found, try "walk" or "idle"
            String fallback = findFallbackAnimation(name);
            if (fallback != null && !fallback.equals(currentAnimation)) {
                if (currentAnimation != null) {
                    animations.get(currentAnimation).stop();
                }
                currentAnimation = fallback;
                animations.get(fallback).play();
            }
        }
    }
    
    private String findFallbackAnimation(String name) {
        // Try to find animation without direction suffix
        if (name.contains("_")) {
            String baseName = name.substring(0, name.lastIndexOf("_"));
            if (animations.containsKey(baseName)) {
                return baseName;
            }
        }
        // Try "idle" as ultimate fallback
        if (animations.containsKey("idle")) {
            return "idle";
        }
        // Return first available
        if (!animations.isEmpty()) {
            return animations.keySet().iterator().next();
        }
        return null;
    }
    
    public BufferedImage getCurrentSprite() {
        if (currentAnimation != null && animations.containsKey(currentAnimation)) {
            BufferedImage sprite = animations.get(currentAnimation).getCurrentFrame();
            // For east/west, we might need to flip if sprite sheet only has one direction
            // For now, assume sprite sheet has all directions
            return sprite;
        }
        // Fallback to first available animation if current doesn't exist
        if (!animations.isEmpty()) {
            String fallback = animations.keySet().iterator().next();
            return animations.get(fallback).getCurrentFrame();
        }
        return null;
    }
    
    private BufferedImage flipSprite(BufferedImage sprite) {
        int width = sprite.getWidth();
        int height = sprite.getHeight();
        BufferedImage flipped = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = flipped.createGraphics();
        g.drawImage(sprite, width, 0, -width, height, null);
        g.dispose();
        return flipped;
    }
    
    // Entity interface implementation
    @Override
    public Point3D getPosition() {
        return new Point3D(x, y, z);
    }
    
    @Override
    public void setPosition(Point3D position) {
        this.x = position.x;
        this.y = position.y;
        this.z = position.z;
    }
    
    @Override
    public boolean isAlive() {
        return health > 0;
    }
    
    // Collidable interface implementation (getPosition() already implemented above)
    @Override
    public Collidable.CollisionBounds getCollisionBounds() {
        return new Collidable.CollisionBounds(PLAYER_WIDTH, PLAYER_LENGTH, PLAYER_HEIGHT);
    }
    
    @Override
    public String getCollisionId() {
        return "player";
    }
    
    @Override
    public boolean isSolid() {
        return true; // Player is always solid (blocks other entities)
    }
    
    @Override
    public boolean canClimb() {
        return false; // Player cannot be climbed on
    }
    
    @Override
    public boolean isActive() {
        return isAlive(); // Player is active when alive
    }
    
    // GameObject interface implementation
    @Override
    public String getId() {
        return "player";
    }
    
    @Override
    public String getType() {
        return "PLAYER";
    }
    
    // Getters and setters (legacy support)
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    
    public void setPosition(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }
    
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    
    public void takeDamage(int damage) {
        health = Math.max(0, health - damage);
    }
    
    public void heal(int amount) {
        health = Math.min(maxHealth, health + amount);
    }
    
    // Player capabilities getters
    public double getStrength() { return strength; }
    public double getMaxCarryWeight() { return maxCarryWeight; }
    public double getMaxCarryVolume() { return maxCarryVolume; }
    
    private SpriteSheet createPlaceholderSpriteSheet(int width, int height) {
        // Create a simple placeholder sprite sheet with colored rectangles
        BufferedImage sheet = new BufferedImage(width * 16, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        
        Color[] colors = {Color.BLUE, Color.GREEN, Color.RED, Color.YELLOW, Color.CYAN};
        for (int i = 0; i < 16; i++) {
            g.setColor(colors[i % colors.length]);
            g.fillRect(i * width, 0, width, height);
            g.setColor(Color.WHITE);
            g.drawRect(i * width, 0, width - 1, height - 1);
        }
        g.dispose();
        
        return new SpriteSheet(sheet, width, height);
    }
}

