package org.entos.fairlight.graphics;

import java.awt.image.BufferedImage;

/**
 * Handles sprite animation
 */
public class Animation {
    private SpriteSheet spriteSheet;
    private int startFrame;
    private int frameCount;
    private long frameDuration; // milliseconds
    private boolean looping;
    
    private long lastFrameTime;
    private int currentFrame;
    private boolean playing;
    
    public Animation(SpriteSheet spriteSheet, int startFrame, int frameCount, 
                     int frameDuration, boolean looping) {
        this.spriteSheet = spriteSheet;
        this.startFrame = startFrame;
        this.frameCount = frameCount;
        this.frameDuration = frameDuration;
        this.looping = looping;
        this.currentFrame = 0;
        this.playing = false;
    }
    
    public void play() {
        playing = true;
        lastFrameTime = System.currentTimeMillis();
        currentFrame = 0;
    }
    
    public void stop() {
        playing = false;
        currentFrame = 0;
    }
    
    public void update() {
        if (!playing) return;
        
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastFrameTime >= frameDuration) {
            currentFrame++;
            if (currentFrame >= frameCount) {
                if (looping) {
                    currentFrame = 0;
                } else {
                    currentFrame = frameCount - 1;
                    playing = false;
                }
            }
            lastFrameTime = currentTime;
        }
    }
    
    public BufferedImage getCurrentFrame() {
        return spriteSheet.getSprite(startFrame, currentFrame);
    }
    
    public boolean isFinished() {
        return !looping && currentFrame >= frameCount - 1;
    }
    
    public void reset() {
        currentFrame = 0;
        lastFrameTime = System.currentTimeMillis();
    }
}

