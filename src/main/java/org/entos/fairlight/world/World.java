package org.entos.fairlight.world;

import org.entos.fairlight.core.config.GameConfig;
import org.entos.fairlight.world.interfaces.IWorld;
import org.entos.fairlight.world.interfaces.IRoomProvider;
import org.entos.fairlight.world.RoomNeighborSystem;
import org.entos.fairlight.world.Direction;
import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.data.WorldObject;
import org.entos.fairlight.world.data.LevelDefinition;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manages the game world - rooms, transitions, objects.
 * 
 * This is a PURE DATA MANAGEMENT class - no rendering logic here.
 * All sprite loading and rendering is handled in the rendering layer.
 * 
 * Responsibilities:
 * - Load and manage room definitions from JSON
 * - Handle room transitions
 * - Manage world objects (data only, no sprites)
 * - Provide query methods for room/object data
 * 
 * Implements IWorld and IRoomProvider interfaces for abstraction and testability
 */
public class World implements IWorld, IRoomProvider {
    private LevelDefinition levelDef;
    private Map<String, Room> rooms;
    private List<LevelDefinition.TransitionDefinition> transitions;
    private Room currentRoom;
    private List<WorldObject> allObjects;
    private RoomNeighborSystem neighborSystem;
    
    public World(String levelResourcePath) {
        levelDef = GameConfig.loadJson(levelResourcePath, LevelDefinition.class);
        rooms = new HashMap<>();
        transitions = levelDef.transitions != null ? levelDef.transitions : new ArrayList<>();
        allObjects = new ArrayList<>();
        
        // Create rooms
        for (var roomDef : levelDef.rooms) {
            Room room = new Room(roomDef);
            rooms.put(roomDef.id, room);
            
            // Create objects in room (without sprites - sprites loaded in rendering layer)
            if (roomDef.objects != null) {
                for (var objDef : roomDef.objects) {
                    // Convert sprite parts
                    List<WorldObject.SpritePart> spriteParts = null;
                    if (objDef.spriteParts != null && !objDef.spriteParts.isEmpty()) {
                        spriteParts = new ArrayList<>();
                        for (var partDef : objDef.spriteParts) {
                            spriteParts.add(new WorldObject.SpritePart(
                                partDef.part,
                                partDef.z,
                                partDef.sprite,
                                partDef.offsetX != null ? partDef.offsetX : 0.0,
                                partDef.offsetY != null ? partDef.offsetY : 0.0
                            ));
                        }
                    }
                    
                    // Default solid = true, unless climbable (then solid = false)
                    boolean solid = objDef.solid != null ? objDef.solid : !objDef.climbable;
                    
                    WorldObject obj = new WorldObject(
                        objDef.id, objDef.type,
                        objDef.position.x, objDef.position.y, objDef.position.z,
                        objDef.climbable, objDef.interactive,
                        objDef.fixed != null && objDef.fixed,
                        objDef.movable != null && objDef.movable,
                        objDef.pushable != null && objDef.pushable,
                        objDef.wallMounted != null && objDef.wallMounted,
                        objDef.wallId,
                        objDef.wallPosition != null ? objDef.wallPosition : 0.0,
                        objDef.weight != null ? objDef.weight : 0.0,
                        objDef.sprite,
                        objDef.spriteWidth,
                        objDef.spriteHeight,
                        objDef.width != null ? objDef.width : 1.0,
                        objDef.length != null ? objDef.length : 1.0,
                        objDef.height != null ? objDef.height : 1.0,
                        spriteParts,
                        solid
                    );
                    room.addObject(obj);
                    allObjects.add(obj);
                }
            }
        }
        
        // Set first room as current
        if (!rooms.isEmpty()) {
            currentRoom = rooms.values().iterator().next();
        }
        
        // Initialize neighbor system
        this.neighborSystem = new RoomNeighborSystem(this);
    }
    
    @Override
    public Room findNeighborRoom(Room room, Direction direction) {
        return neighborSystem.findNeighborRoom(room, direction);
    }
    
    @Override
    public Room getCurrentRoom() {
        return currentRoom;
    }
    
    @Override
    public Room getRoom(String id) {
        return rooms.get(id);
    }
    
    @Override
    public void setCurrentRoom(String roomId) {
        Room room = rooms.get(roomId);
        if (room != null) {
            currentRoom = room;
        }
    }
    
    @Override
    public List<WorldObject> getObjectsInCurrentRoom() {
        return currentRoom != null ? currentRoom.getObjects() : new ArrayList<>();
    }
    
    @Override
    public List<Room> getAllRooms() {
        return new ArrayList<>(rooms.values());
    }
    
    /**
     * Check if player should transition to another room
     */
    @Override
    public IWorld.TransitionResult checkTransition(double playerX, double playerY, double playerZ) {
        for (LevelDefinition.TransitionDefinition trans : transitions) {
            if (trans.fromRoom.equals(currentRoom.getId())) {
                var trigger = trans.triggerArea;
                if (playerX >= trigger.minX && playerX <= trigger.maxX &&
                    playerY >= trigger.minY && playerY <= trigger.maxY &&
                    playerZ >= trigger.minZ && playerZ <= trigger.maxZ) {
                    
                    return new IWorld.TransitionResult(
                        trans.toRoom,
                        trans.spawnPosition.x,
                        trans.spawnPosition.y,
                        trans.spawnPosition.z
                    );
                }
            }
        }
        return null;
    }
    
    /**
     * Get all objects in the world (not just current room)
     * @return List of all objects
     */
    public List<WorldObject> getAllObjects() {
        return allObjects;
    }
    
    /**
     * Get all rooms as a map (for internal use)
     * @return Map of room ID to Room
     */
    public Map<String, Room> getAllRoomsMap() {
        return rooms;
    }
    
    /**
     * Legacy TransitionResult class (for backward compatibility)
     * @deprecated Use IWorld.TransitionResult instead
     */
    @Deprecated
    public static class TransitionResult {
        public final String roomId;
        public final double spawnX, spawnY, spawnZ;
        
        public TransitionResult(String roomId, double x, double y, double z) {
            this.roomId = roomId;
            this.spawnX = x;
            this.spawnY = y;
            this.spawnZ = z;
        }
        
        public IWorld.TransitionResult toInterfaceResult() {
            return new IWorld.TransitionResult(roomId, spawnX, spawnY, spawnZ);
        }
    }
    
}

