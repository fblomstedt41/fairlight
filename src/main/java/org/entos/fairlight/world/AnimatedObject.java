package org.entos.fairlight.world;

import org.entos.fairlight.world.data.WorldObject;

import org.entos.fairlight.graphics.Animation;
import org.entos.fairlight.graphics.SpriteSheet;

/**
 * Wrapper for animated world objects (e.g., torch with flickering flame)
 */
public class AnimatedObject {
    private WorldObject object;
    private Animation animation;
    private double animationTime = 0.0;
    
    public AnimatedObject(WorldObject object, String spritePath, int spriteWidth, int spriteHeight,
                         int frameCount, int frameDuration, boolean looping) {
        this.object = object;
        try {
            SpriteSheet spriteSheet = new SpriteSheet(spritePath, spriteWidth, spriteHeight);
            this.animation = new Animation(spriteSheet, 0, frameCount, frameDuration, looping);
            this.animation.play();
        } catch (Exception e) {
            this.animation = null;
        }
    }
    
    public void update(double deltaTime) {
        if (animation != null) {
            // Animation.update() needs to be called with deltaTime
            // For now, we'll update it manually - Animation class should handle this
            // This is a workaround until Animation class is updated
            animationTime += deltaTime;
        }
    }
    
    public WorldObject getObject() {
        return object;
    }
    
    public java.awt.image.BufferedImage getCurrentFrame() {
        if (animation != null) {
            return animation.getCurrentFrame();
        }
        return null;
    }
    
    public boolean hasAnimation() {
        return animation != null;
    }
}

