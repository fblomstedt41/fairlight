package org.entos.fairlight;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.core.Bounds3D;
import org.entos.fairlight.core.config.GameConfig;
import org.entos.fairlight.core.config.GameConstants;
import org.entos.fairlight.core.config.RenderingConstants;
import org.entos.fairlight.core.display.Display;
import org.entos.fairlight.core.display.GameLoop;
import org.entos.fairlight.core.state.StateManager;
import org.entos.fairlight.core.state.GameState;
import org.entos.fairlight.entities.Player;
import org.entos.fairlight.entities.PlayerDefinition;
import org.entos.fairlight.graphics.IsometricRenderer;
import org.entos.fairlight.graphics.viewport.Viewport;
import org.entos.fairlight.input.InputManager;
import org.entos.fairlight.inventory.Inventory;
import org.entos.fairlight.ui.GameUI;
import org.entos.fairlight.world.World;
import org.entos.fairlight.world.data.WorldObject;
import org.entos.fairlight.world.interfaces.IWorld;

import java.awt.*;
import java.util.List;

/**
 * Main game class - Fairlight Clone V2
 * Clean Architecture Implementation
 */
public class FairlightGame {
    private static final double FRAME_TIME = 1000.0 / GameConstants.TARGET_FPS;
    
    private Display display;
    private InputManager inputManager;
    private StateManager stateManager;
    private GameLoop gameLoop;
    
    // Game entities
    private Player player;
    private World world;
    private IsometricRenderer renderer;
    private GameUI ui;
    private Inventory inventory;
    private org.entos.fairlight.world.systems.CollisionSystem collisionSystem;
    private org.entos.fairlight.graphics.DirtyRectangleSystem dirtyRectSystem;
    
    // Menu state
    private int selectedMenuIndex = 0;
    private long lastMenuMoveTime = 0;
    
    // Track previous positions for dirty rectangle tracking
    private double prevPlayerX, prevPlayerY, prevPlayerZ;
    
    public FairlightGame() {
        display = new Display(GameConstants.DEFAULT_WINDOW_WIDTH, GameConstants.DEFAULT_WINDOW_HEIGHT, GameConstants.GAME_TITLE);
        inputManager = new InputManager();
        display.getCanvas().addKeyListener(inputManager);
        
        // Ensure canvas has focus to receive key events
        display.getCanvas().requestFocus();
        display.getCanvas().requestFocusInWindow();
        
        ui = new GameUI();
        // Inventory will be initialized with player's carry capacity after player is created
        inventory = null; // Will be set in startGame()
        renderer = new IsometricRenderer(GameConstants.DEFAULT_WINDOW_WIDTH, GameConstants.DEFAULT_WINDOW_HEIGHT);
        collisionSystem = new org.entos.fairlight.world.systems.CollisionSystem();
        dirtyRectSystem = new org.entos.fairlight.graphics.DirtyRectangleSystem();
        
        // Initialize state manager and game loop
        stateManager = new StateManager();
        gameLoop = new GameLoop(this::update, this::render);
    }
    
    public void start() {
        gameLoop.start();
    }
    
    public void stop() {
        gameLoop.stop();
    }
    
    private void update() {
        inputManager.update();
        
        switch (stateManager.getCurrentState()) {
            case MENU:
                updateMenu();
                break;
            case PLAYING:
                updateGame();
                break;
            case INVENTORY:
                updateInventory();
                break;
            case PAUSED:
                // Paused - do nothing
                break;
            case GAME_OVER:
                // Game over - wait for restart
                break;
        }
    }
    
    private void updateMenu() {
        long currentTime = System.currentTimeMillis();
        
        if (inputManager.isKeyJustPressed("UP") && currentTime - lastMenuMoveTime > GameConstants.MENU_MOVE_DELAY_MS) {
            selectedMenuIndex = Math.max(0, selectedMenuIndex - 1);
            lastMenuMoveTime = currentTime;
        }
        
        if (inputManager.isKeyJustPressed("DOWN") && currentTime - lastMenuMoveTime > GameConstants.MENU_MOVE_DELAY_MS) {
            selectedMenuIndex = Math.min(2, selectedMenuIndex + 1);
            lastMenuMoveTime = currentTime;
        }
        
        if (inputManager.isKeyJustPressed("SELECT") || inputManager.isKeyJustPressed("ENTER")) {
            if (selectedMenuIndex == 0) {
                startGame();
            } else if (selectedMenuIndex == 1) {
                // Options - not implemented
            } else if (selectedMenuIndex == 2) {
                stop();
                System.exit(0);
            }
        }
    }
    
    private void updateGame() {
        if (inputManager.isKeyJustPressed("MENU")) {
            stateManager.setState(GameState.MENU);
            selectedMenuIndex = 0;
            return;
        }
        
        if (inputManager.isKeyDown("INVENTORY")) {
            stateManager.setState(GameState.INVENTORY);
            return;
        }
        
        // Player movement
        double dx = 0, dy = 0;
        if (inputManager.isKeyDown("LEFT")) dx -= 1;
        if (inputManager.isKeyDown("RIGHT")) dx += 1;
        if (inputManager.isKeyDown("UP")) dy -= 1;
        if (inputManager.isKeyDown("DOWN")) dy += 1;
        
        boolean running = inputManager.isKeyDown("RUN");
        player.move(dx, dy, running);
        
        // Jump (only on key press, not while held)
        if (inputManager.isKeyJustPressed("JUMP")) {
            player.jump();
        }
        
        // Crouch
        player.crouch(inputManager.isKeyDown("CROUCH"));
        
        // Set collision context for player
        if (world.getCurrentRoom() != null) {
            player.setCollisionContext(
                collisionSystem,
                world.getCurrentRoom(),
                world.getObjectsInCurrentRoom()
            );
        }
        
        // Track player position for dirty rectangle system
        double currentPlayerX = player.getX();
        double currentPlayerY = player.getY();
        double currentPlayerZ = player.getZ();
        
        // Update player (with collision checking)
        player.update(FRAME_TIME / 1000.0);
        
        // Mark dirty areas for player movement
        if (player != null) {
            markPlayerDirtyAreas(prevPlayerX, prevPlayerY, prevPlayerZ, 
                                currentPlayerX, currentPlayerY, currentPlayerZ);
            prevPlayerX = currentPlayerX;
            prevPlayerY = currentPlayerY;
            prevPlayerZ = currentPlayerZ;
        }
        
        // Update animated objects (e.g., flickering torches)
        // TODO: Implement animated object tracking and update
        
        // Check room transitions
        IWorld.TransitionResult transition = world.checkTransition(
            player.getX(), player.getY(), player.getZ());
        if (transition != null) {
            world.setCurrentRoom(transition.roomId);
            player.setPosition(transition.spawnX, transition.spawnY, transition.spawnZ);
            // Room transition = full screen update needed
            dirtyRectSystem.markFullScreenDirty();
            prevPlayerX = transition.spawnX;
            prevPlayerY = transition.spawnY;
            prevPlayerZ = transition.spawnZ;
            
            // Update camera to new room center when transitioning
            updateCameraToRoomCenter();
        }
        
        // Check object interactions
        if (inputManager.isKeyDown("INTERACT")) {
            checkObjectInteraction();
        }
        
        // Check push mechanics
        checkPushMechanics();
        
        // Camera is fixed at room center - no need to update every frame
        // Only update when room changes (handled above)
        
        // Check game over
        if (!player.isAlive()) {
            stateManager.setState(GameState.GAME_OVER);
        }
    }
    
    /**
     * Update camera to center on current room
     */
    private void updateCameraToRoomCenter() {
        if (world == null || world.getCurrentRoom() == null) return;
        
        var room = world.getCurrentRoom();
        double centerX = (room.getMinX() + room.getMaxX()) / 2.0;
        double centerY = (room.getMinY() + room.getMaxY()) / 2.0;
        double centerZ = 0; // Camera at floor level
        
        renderer.setCamera(centerX, centerY, centerZ);
    }
    
    /**
     * Mark dirty areas for player movement
     */
    private void markPlayerDirtyAreas(double oldX, double oldY, double oldZ,
                                      double newX, double newY, double newZ) {
        if (renderer == null || world == null || world.getCurrentRoom() == null) {
            return;
        }
        
        // Get viewport from renderer (we need to access it)
        // For now, estimate player sprite size (will be improved)
        int playerSpriteWidth = 40;  // Approximate
        int playerSpriteHeight = 60;  // Approximate
        
        // Get screen positions for old and new player positions
        // We need viewport, but it's private in IsometricRenderer
        // For now, mark full screen dirty if player moved significantly
        double dx = Math.abs(newX - oldX);
        double dy = Math.abs(newY - oldY);
        double dz = Math.abs(newZ - oldZ);
        
        // If player moved significantly, mark dirty areas
        if (dx > 0.01 || dy > 0.01 || dz > 0.01) {
            // For now, mark a reasonable area around player
            // TODO: Get actual viewport to calculate exact screen positions
            int margin = 100;
            dirtyRectSystem.markDirty(0, 0, display.getWidth(), display.getHeight());
        }
    }
    
    private void checkObjectInteraction() {
        if (player == null || world == null || world.getCurrentRoom() == null) return;
        
        List<WorldObject> objects = world.getObjectsInCurrentRoom();
        if (objects == null) return;
        
        for (WorldObject obj : objects) {
            if (obj.isCollected()) continue;
            if (!obj.canInteract()) continue;
            
            double dx = obj.getX() - player.getX();
            double dy = obj.getY() - player.getY();
            double distance = Math.sqrt(dx * dx + dy * dy);
            
            if (distance < GameConstants.INTERACTION_RANGE) {
                // Check if player can lift/carry this object
                if (obj.canLift(player.getStrength()) && obj.canCarry(inventory.getAvailableWeight(), inventory.getAvailableVolume())) {
                    // Add to inventory
                    if (inventory.addItem(obj)) {
                        obj.collect();
                        // Mark dirty area for object removal
                        markObjectDirtyArea(obj);
                    }
                } else if (obj.canInteract()) {
                    // Interactive object (e.g., door, lever)
                    // TODO: Handle interaction
                }
            }
        }
    }
    
    /**
     * Mark dirty area for object
     */
    private void markObjectDirtyArea(WorldObject obj) {
        // Estimate object size and mark dirty area
        // TODO: Get actual screen position from viewport
        int margin = 100;
        dirtyRectSystem.markDirty(0, 0, display.getWidth(), display.getHeight());
    }
    
    private void checkPushMechanics() {
        if (player == null || world == null || world.getCurrentRoom() == null) return;
        
        List<WorldObject> objects = world.getObjectsInCurrentRoom();
        if (objects == null) return;
        
        // Get player movement direction
        double playerDx = 0, playerDy = 0;
        if (inputManager.isKeyDown("LEFT")) playerDx -= 1;
        if (inputManager.isKeyDown("RIGHT")) playerDx += 1;
        if (inputManager.isKeyDown("UP")) playerDy -= 1;
        if (inputManager.isKeyDown("DOWN")) playerDy += 1;
        
        double dirLength = Math.sqrt(playerDx * playerDx + playerDy * playerDy);
        if (dirLength > 0) {
            playerDx /= dirLength;
            playerDy /= dirLength;
        }
        
        boolean running = inputManager.isKeyDown("RUN");
        double playerSpeed = running ? 4.0 : 2.0; // Approximate from GameConstants
        
        for (WorldObject obj : objects) {
            if (obj.isCollected()) continue;
            
            // Check if player can push this object (based on weight and strength)
            if (!obj.canPush(player.getStrength())) continue;
            
            // Check if player is close enough and moving towards object
            double dx = obj.getX() - player.getX();
            double dy = obj.getY() - player.getY();
            double distance = Math.sqrt(dx * dx + dy * dy);
            
            // Push range: slightly larger than interaction range
            double pushRange = GameConstants.INTERACTION_RANGE + 0.5;
            
            if (distance < pushRange && distance > 0.1) {
                // Check if player is moving towards object (dot product)
                double dotProduct = (dx * playerDx + dy * playerDy) / distance;
                if (dotProduct < 0.3) continue; // Player not moving towards object
                
                // Calculate push direction (away from player)
                double pushDx = dx / distance;
                double pushDy = dy / distance;
                
                // Push strength based on player speed and object weight
                // Heavier objects are harder to push
                double pushStrength = Math.min(playerSpeed * 0.05, 0.15); // Max push per frame
                double weightFactor = Math.max(0.1, 1.0 / (1.0 + obj.getWeight() * 0.1));
                
                // Strength factor: stronger player can push heavier objects
                double strengthFactor = Math.min(1.0, player.getStrength() / (obj.getWeight() + 1.0));
                
                double finalPush = pushStrength * weightFactor * strengthFactor;
                
                // Get all other objects (excluding the one being pushed)
                List<WorldObject> otherObjects = new java.util.ArrayList<>(objects);
                otherObjects.remove(obj);
                
                // Track object position before push
                double oldObjX = obj.getX();
                double oldObjY = obj.getY();
                double oldObjZ = obj.getZ();
                
                // Push object with collision checking
                boolean pushed = obj.push(
                    pushDx * finalPush, 
                    pushDy * finalPush,
                    collisionSystem,
                    world.getCurrentRoom(),
                    otherObjects
                );
                
                // Mark dirty area if object moved
                if (pushed) {
                    double newObjX = obj.getX();
                    double newObjY = obj.getY();
                    double newObjZ = obj.getZ();
                    if (Math.abs(newObjX - oldObjX) > 0.01 || 
                        Math.abs(newObjY - oldObjY) > 0.01 || 
                        Math.abs(newObjZ - oldObjZ) > 0.01) {
                        markObjectDirtyArea(obj);
                    }
                }
                
                // TODO: If push failed due to collision, could show feedback to player
                // (e.g., "Object blocked by wall" or "Object blocked by other object")
            }
        }
    }
    
    private void updateInventory() {
        if (inputManager.isKeyDown("INVENTORY") || inputManager.isKeyDown("MENU")) {
            stateManager.setState(GameState.PLAYING);
        }
    }
    
    private void render() {
        Graphics2D g = display.getGraphics();
        if (g == null) {
            return;
        }
        
        int width = display.getWidth();
        int height = display.getHeight();
        
        // Ensure canvas has focus to receive key events
        if (!display.getCanvas().hasFocus() && stateManager.isInState(GameState.MENU)) {
            display.getCanvas().requestFocusInWindow();
        }
        
        // Anti-aliasing
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        
        // Check if we need to render (dirty rectangle system)
        // For now, always render (will optimize later with partial updates)
        // TODO: Implement partial rendering based on dirty rectangles
        
        // Clear background
        g.setColor(new Color(RenderingConstants.BACKGROUND_R, RenderingConstants.BACKGROUND_G, RenderingConstants.BACKGROUND_B));
        g.fillRect(0, 0, width, height);
        
        switch (stateManager.getCurrentState()) {
            case MENU:
                dirtyRectSystem.markFullScreenDirty(); // Menu always needs full update
                ui.renderStartMenu(g, width, height, selectedMenuIndex);
                break;
            case PLAYING:
            case INVENTORY:
                renderGame(g);
                ui.renderHUD(g, width, height, player, inventory, world != null ? world.getCurrentRoom() : null);
                if (stateManager.isInState(GameState.INVENTORY)) {
                    ui.renderInventory(g, width, height, inventory);
                }
                break;
            case GAME_OVER:
                dirtyRectSystem.markFullScreenDirty(); // Game over always needs full update
                renderGame(g);
                ui.renderGameOver(g, width, height);
                break;
        }
        
        // Clear dirty rectangles after rendering
        dirtyRectSystem.clear();
        
        g.dispose();
        display.showBuffer();
    }
    
    private void renderGame(Graphics2D g) {
        if (world == null || player == null) return;
        
        List<WorldObject> objects = world.getObjectsInCurrentRoom();
        renderer.render(g, world.getCurrentRoom(), player, objects);
    }
    
    private void startGame() {
        try {
            // Load level
            world = new World("/levels/castle.json");
            
            // Set world in renderer (for window visibility)
            renderer.setRoomProvider(world); // World implements IRoomProvider
            
            // Load player definition
            // Use complete player definition with 3-frame animations
            // To use old player, change back to: "/data/player.json"
            PlayerDefinition playerDef = GameConfig.loadJson("/data/player_complete_3frames.json", PlayerDefinition.class);
            player = new Player(playerDef);
            
            // Initialize inventory with player's carry capacity
            inventory = new Inventory(
                GameConstants.DEFAULT_INVENTORY_SIZE,
                player.getMaxCarryWeight(),
                player.getMaxCarryVolume()
            );
            
            // Set initial position
            if (world.getCurrentRoom() != null) {
                var room = world.getCurrentRoom();
                double startX = (room.getMinX() + room.getMaxX()) / 2;
                double startY = (room.getMinY() + room.getMaxY()) / 2;
                double startZ = 0;
                player.setPosition(startX, startY, startZ);
                prevPlayerX = startX;
                prevPlayerY = startY;
                prevPlayerZ = startZ;
                
                // Set camera to center on room at start
                updateCameraToRoomCenter();
            }
            
            // Mark full screen dirty on game start
            dirtyRectSystem.markFullScreenDirty();
            
            stateManager.setState(GameState.PLAYING);
        } catch (Exception e) {
            stateManager.setState(GameState.MENU);
        }
    }
    
    public static void main(String[] args) {
        FairlightGame game = new FairlightGame();
        game.start();
    }
}
