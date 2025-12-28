package org.entos.fairlight.input;

/**
 * Interface for input sources (keyboard, gamepad, etc.)
 */
public interface InputSource {
    /**
     * Check if an action is currently pressed
     */
    boolean isKeyDown(String action);
    
    /**
     * Check if an action was just pressed (one-time)
     */
    boolean isKeyJustPressed(String action);
    
    /**
     * Update input state (called each frame)
     */
    void update();
    
    /**
     * Bind a key/button to an action
     */
    void bindKey(String action, int keyCode);
}

