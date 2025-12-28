package org.entos.fairlight.input;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages keyboard input
 */
public class InputManager implements KeyListener, InputSource {
    private Map<Integer, Boolean> keyStates = new HashMap<>();
    private Map<String, Integer> keyBindings = new HashMap<>();
    
    public InputManager() {
        // Default key bindings
        keyBindings.put("UP", KeyEvent.VK_UP);
        keyBindings.put("DOWN", KeyEvent.VK_DOWN);
        keyBindings.put("LEFT", KeyEvent.VK_LEFT);
        keyBindings.put("RIGHT", KeyEvent.VK_RIGHT);
        keyBindings.put("JUMP", KeyEvent.VK_SPACE);
        keyBindings.put("CROUCH", KeyEvent.VK_S);
        keyBindings.put("RUN", KeyEvent.VK_SHIFT);
        keyBindings.put("INTERACT", KeyEvent.VK_E);
        keyBindings.put("INVENTORY", KeyEvent.VK_I);
        keyBindings.put("MENU", KeyEvent.VK_ESCAPE);
        keyBindings.put("SELECT", KeyEvent.VK_ENTER);
    }
    
    private Map<Integer, Boolean> previousKeyStates = new HashMap<>();
    private Map<Integer, Boolean> justPressedKeys = new HashMap<>();
    
    public void update() {
        // Clear just-pressed keys from last frame
        justPressedKeys.clear();
        
        // Find keys that were just pressed (in keyStates but not in previousKeyStates)
        for (Map.Entry<Integer, Boolean> entry : keyStates.entrySet()) {
            if (entry.getValue() && !previousKeyStates.getOrDefault(entry.getKey(), false)) {
                justPressedKeys.put(entry.getKey(), true);
            }
        }
        
        // Store current states as previous for next frame
        previousKeyStates.clear();
        previousKeyStates.putAll(keyStates);
    }
    
    public boolean isKeyJustPressed(String action) {
        Integer keyCode = keyBindings.get(action);
        if (keyCode == null) return false;
        return justPressedKeys.getOrDefault(keyCode, false);
    }
    
    @Override
    public void keyTyped(KeyEvent e) {
        // Not used
    }
    
    @Override
    public void keyPressed(KeyEvent e) {
        keyStates.put(e.getKeyCode(), true);
    }
    
    @Override
    public void keyReleased(KeyEvent e) {
        keyStates.put(e.getKeyCode(), false);
    }
    
    public boolean isKeyDown(String action) {
        Integer keyCode = keyBindings.get(action);
        if (keyCode == null) return false;
        return keyStates.getOrDefault(keyCode, false);
    }
    
    public boolean isKeyPressed(String action) {
        // For one-time press detection (would need to track previous state)
        return isKeyDown(action);
    }
    
    public void bindKey(String action, int keyCode) {
        keyBindings.put(action, keyCode);
    }
}

