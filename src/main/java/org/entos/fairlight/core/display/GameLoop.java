package org.entos.fairlight.core.display;

import org.entos.fairlight.core.config.GameConstants;

/**
 * Game loop management
 */
public class GameLoop {
    private static final double FRAME_TIME = 1000.0 / GameConstants.TARGET_FPS;
    
    private boolean running = false;
    private Thread gameThread;
    private Runnable updateCallback;
    private Runnable renderCallback;
    
    public GameLoop(Runnable updateCallback, Runnable renderCallback) {
        this.updateCallback = updateCallback;
        this.renderCallback = renderCallback;
    }
    
    public synchronized void start() {
        if (running) return;
        
        running = true;
        gameThread = new Thread(this::run);
        gameThread.start();
    }
    
    public synchronized void stop() {
        if (!running) return;
        
        running = false;
        try {
            if (gameThread != null) {
                gameThread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    private void run() {
        long lastTime = System.nanoTime();
        double delta = 0;
        
        while (running) {
            long now = System.nanoTime();
            delta += (now - lastTime) / (1000000000.0 / GameConstants.TARGET_FPS);
            lastTime = now;
            
            while (delta >= 1) {
                if (updateCallback != null) {
                    updateCallback.run();
                }
                delta--;
            }
            
            if (renderCallback != null) {
                renderCallback.run();
            }
        }
    }
    
    public boolean isRunning() {
        return running;
    }
}

