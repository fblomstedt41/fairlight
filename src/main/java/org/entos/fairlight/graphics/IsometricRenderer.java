package org.entos.fairlight.graphics;

import org.entos.fairlight.entities.Player;
import org.entos.fairlight.graphics.renderers.FloorRenderer;
import org.entos.fairlight.graphics.renderers.ObjectRenderer;
import org.entos.fairlight.graphics.renderers.WallRenderer;
import org.entos.fairlight.graphics.viewport.Viewport;
import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.data.WorldObject;
import org.entos.fairlight.world.interfaces.IRoomProvider;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Comparator;
import java.util.List;
import java.util.ArrayList;

/**
 * Main renderer - orchestrates all rendering components.
 * 
 * Clean separation: World data → Viewport → Renderers
 * 
 * Responsibilities:
 * - Coordinate rendering of floor, walls, objects, and player
 * - Handle depth sorting for proper rendering order
 * - Manage camera following player
 * - Orchestrate all renderer components
 */
public class IsometricRenderer {
    private Viewport viewport;
    private FloorRenderer floorRenderer;
    private WallRenderer wallRenderer;
    private ObjectRenderer objectRenderer;
    
    private IRoomProvider roomProvider;
    
    // Object pools for temporary objects
    private ObjectPool<java.awt.Point> pointPool;
    private ObjectPool<Renderable> renderablePool;
    
    public IsometricRenderer(int viewWidth, int viewHeight) {
        this.viewport = new Viewport(viewWidth, viewHeight);
        this.floorRenderer = new FloorRenderer();
        this.wallRenderer = new WallRenderer();
        this.objectRenderer = new ObjectRenderer();
        
        // Initialize object pools
        this.pointPool = new ObjectPool<>(() -> new java.awt.Point(), 100);
        // Renderable pool - create with null object, will be set via setObject/setPlayer
        this.renderablePool = new ObjectPool<>(() -> {
            Renderable r = new Renderable((WorldObject)null);
            return r;
        }, 200);
    }
    
    public void setRoomProvider(IRoomProvider roomProvider) {
        this.roomProvider = roomProvider;
        this.wallRenderer.setRoomProvider(roomProvider);
    }
    
    public void setCamera(double x, double y, double z) {
        viewport.setCamera(x, y, z);
    }
    
    public void setZoom(double zoom) {
        viewport.setZoom(zoom);
    }
    
    /**
     * Main render method - orchestrates all rendering
     * Now supports zoom-based multi-room visibility
     */
    public void render(Graphics2D g, Room currentRoom, Player player, List<WorldObject> objects) {
        if (g == null) return;
        
        // Clear background
        g.setColor(new Color(20, 20, 30));
        g.fillRect(0, 0, viewport.getScreenWidth(), viewport.getScreenHeight());
        
        if (currentRoom == null) {
            // Draw message if no room
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.PLAIN, 18));
            g.drawString("No room loaded", 50, 50);
            return;
        }
        
        // Calculate visible rooms based on zoom level
        int visibleLayers = viewport.getVisibleRoomLayers();
        List<org.entos.fairlight.world.visibility.RoomVisibilitySystem.VisibleRoom> visibleRooms = 
            calculateVisibleRooms(currentRoom, player != null ? player.getZ() : 0, visibleLayers);
        
        // Render all visible rooms
        for (var visibleRoom : visibleRooms) {
            Room room = visibleRoom.room;
            org.entos.fairlight.graphics.RenderableRoom renderableRoom = new org.entos.fairlight.graphics.adapters.RoomAdapter(room);
            
            // 1. Render floor for this room
            floorRenderer.render(renderableRoom, viewport, g);
        }
        
        // 2. Collect all objects from visible rooms and sort by depth
        List<Renderable> renderables = new ArrayList<>();
        for (var visibleRoom : visibleRooms) {
            Room room = visibleRoom.room;
            List<WorldObject> roomObjects = room.getObjects();
            if (roomObjects != null) {
                for (WorldObject obj : roomObjects) {
                    if (!obj.isCollected()) {
                        renderables.add(new Renderable(obj));
                    }
                }
            }
        }
        
        // Add player
        if (player != null) {
            renderables.add(new Renderable(player));
        }
        
        // Sort by depth (front edge: Y - length/2 + Z) with secondary sort for stability
        renderables.sort(
            Comparator.comparingDouble(Renderable::getDepth)
                      .thenComparingInt(Renderable::getSecondarySort)
        );
        
        // 3. Render objects and player in sorted order (ALL using generic ObjectRenderer)
        for (Renderable r : renderables) {
            // Find which room this object belongs to
            Room objectRoom = null;
            org.entos.fairlight.graphics.RenderableObject renderableObject = null;
            
            if (r.isPlayer()) {
                // Player: use current room
                objectRoom = currentRoom;
                    renderableObject = new org.entos.fairlight.graphics.adapters.PlayerAdapter(player);
            } else {
                // WorldObject: find room
                objectRoom = findRoomForObject(r.getObject(), visibleRooms);
                if (objectRoom != null) {
                        renderableObject = new org.entos.fairlight.graphics.adapters.WorldObjectAdapter(r.getObject());
                }
            }
            
            // Render using generic ObjectRenderer (works for both Player and WorldObject)
            if (objectRoom != null && renderableObject != null) {
                org.entos.fairlight.graphics.RenderableRoom renderableRoom = new org.entos.fairlight.graphics.adapters.RoomAdapter(objectRoom);
                objectRenderer.render(List.of(renderableObject), renderableRoom, viewport, g);
            }
        }
        
        // Release renderables back to pool (after rendering is complete)
        for (Renderable r : renderables) {
            r.clear();
            renderablePool.release(r);
        }
        
        // 4. Render walls for all visible rooms (on top)
        for (var visibleRoom : visibleRooms) {
            Room room = visibleRoom.room;
            org.entos.fairlight.graphics.RenderableRoom renderableRoom = new org.entos.fairlight.graphics.adapters.RoomAdapter(room);
            wallRenderer.render(renderableRoom, viewport, g);
        }
    }
    
    /**
     * Calculate visible rooms based on zoom level
     */
    private List<org.entos.fairlight.world.visibility.RoomVisibilitySystem.VisibleRoom> calculateVisibleRooms(
            Room primaryRoom, double playerZ, int layers) {
        if (roomProvider == null) {
            // Fallback: only primary room
            return List.of(new org.entos.fairlight.world.visibility.RoomVisibilitySystem.VisibleRoom(
                primaryRoom,
                org.entos.fairlight.world.visibility.RoomVisibilitySystem.VisibilityLevel.FULL,
                Double.MAX_VALUE,
                primaryRoom.getBounds()
            ));
        }
        
        org.entos.fairlight.world.visibility.RoomVisibilitySystem visibilitySystem = 
            new org.entos.fairlight.world.visibility.RoomVisibilitySystem(roomProvider);
        return visibilitySystem.calculateVisibleRooms(primaryRoom, playerZ, layers);
    }
    
    /**
     * Find which room an object belongs to
     */
    private Room findRoomForObject(WorldObject obj, List<org.entos.fairlight.world.visibility.RoomVisibilitySystem.VisibleRoom> visibleRooms) {
        for (var visibleRoom : visibleRooms) {
            Room room = visibleRoom.room;
            if (room.contains(obj.getX(), obj.getY(), obj.getZ())) {
                return room;
            }
        }
        return null;
    }
    
    // renderPlayer() removed - now using generic ObjectRenderer for all objects (Player and WorldObject)
    
    /**
     * Helper class for depth sorting
     * Supports object pooling for performance
     */
    private static class Renderable {
        private WorldObject object;
        private Player player;
        
        public Renderable(WorldObject obj) {
            this.object = obj;
            this.player = null;
        }
        
        public Renderable(Player player) {
            this.player = player;
            this.object = null;
        }
        
        // Methods for object pooling
        public void setObject(WorldObject obj) {
            this.object = obj;
            this.player = null;
        }
        
        public void setPlayer(Player player) {
            this.player = player;
            this.object = null;
        }
        
        public void clear() {
            this.object = null;
            this.player = null;
        }
        
        public boolean isPlayer() {
            return player != null;
        }
        
        public WorldObject getObject() {
            return object;
        }
        
        public double getDepth() {
            if (player != null) {
                // Player: Use Y + Z (front edge)
                return player.getY() + player.getZ();
            }
            
            // For wall-mounted objects, use special depth calculation
            if (object.isWallMounted()) {
                // Wall-mounted: Use wall depth + small offset (rendered slightly in front of wall)
                // For now, use object position + small offset
                return object.getY() + object.getZ() + 0.001;
            }
            
            // Regular objects: Use front edge (Y - length/2) + Z
            // This ensures objects with length > 1 are sorted correctly
            double frontY = object.getY() - (object.getLength() / 2.0);
            return frontY + object.getZ();
        }
        
        public int getSecondarySort() {
            if (player != null) {
                return Integer.MAX_VALUE; // Player always renders last (on top)
            }
            // Secondary sort: Use X coordinate + ID hash for stability
            // This prevents objects with same depth from "flimmering"
            return (int)(object.getX() * 1000) + object.getId().hashCode();
        }
    }
}

