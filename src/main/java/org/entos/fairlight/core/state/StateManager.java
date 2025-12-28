package org.entos.fairlight.core.state;

/**
 * Manages game state transitions
 */
public class StateManager {
    private GameState currentState = GameState.MENU;
    
    public GameState getCurrentState() {
        return currentState;
    }
    
    public void setState(GameState newState) {
        if (newState != null && newState != currentState) {
            GameState previousState = currentState;
            currentState = newState;
            onStateChanged(previousState, newState);
        }
    }
    
    protected void onStateChanged(GameState previousState, GameState newState) {
        // Override in subclasses if needed
    }
    
    public boolean isInState(GameState state) {
        return currentState == state;
    }
}

