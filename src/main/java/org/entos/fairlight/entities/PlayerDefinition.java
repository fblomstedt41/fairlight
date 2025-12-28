package org.entos.fairlight.entities;

import java.util.Map;

/**
 * JSON definition for player character
 */
public class PlayerDefinition {
    public String name;
    public String spriteSheet;
    public int spriteWidth;
    public int spriteHeight;
    public Map<String, AnimationDefinition> animations;
    public double walkSpeed;
    public double runSpeed;
    public double jumpHeight;
    public int maxHealth;
    public int startHealth;
    
    // Player capabilities
    public Double strength;        // Max weight player can lift/push (default: 50.0)
    public Double maxCarryWeight; // Max total weight in inventory (default: 100.0)
    public Double maxCarryVolume; // Max total volume in inventory (default: 50.0)
    
    public static class AnimationDefinition {
        public int startFrame;
        public int frameCount;
        public int frameDuration; // milliseconds per frame
        public boolean looping;
    }
}

