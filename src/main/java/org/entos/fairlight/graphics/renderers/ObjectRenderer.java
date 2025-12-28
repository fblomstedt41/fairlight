package org.entos.fairlight.graphics.renderers;

import org.entos.fairlight.graphics.RenderableObject;
import org.entos.fairlight.graphics.RenderableRoom;
import org.entos.fairlight.graphics.SpriteLoader;
import org.entos.fairlight.graphics.viewport.Viewport;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

/**
 * Renders world objects (barrels, chairs, tables, trees, etc.)
 * Supports:
 * - Single sprite objects
 * - Multi-part objects (tall objects like trees)
 * - Wall-mounted objects (torches on walls)
 * - Animated objects (torches with flickering)
 * 
 * Uses RenderableObject abstraction to break dependencies
 */
public class ObjectRenderer {
    private Map<String, org.entos.fairlight.world.AnimatedObject> animatedObjects;
    
    public ObjectRenderer() {
        this.animatedObjects = new java.util.HashMap<>();
    }
    
    public void render(List<RenderableObject> objects, RenderableRoom room, Viewport viewport, Graphics2D g) {
        if (objects == null) return;
        
        for (RenderableObject obj : objects) {
            if (obj.isCollected()) continue;
            
            // Check if object has animation (from animatedObjects map)
            java.awt.image.BufferedImage animatedFrame = null;
            if (animatedObjects.containsKey(obj.getId())) {
                var animated = animatedObjects.get(obj.getId());
                animatedFrame = animated.getCurrentFrame();
            }
            
            // Handle wall-mounted objects
            if (obj.isWallMounted()) {
                renderWallMounted(obj, room, viewport, g, animatedFrame);
                continue;
            }
            
            // Handle multi-part objects (TODO: Add to RenderableObject interface)
            // For now, skip multi-part rendering with abstraction
            
            // Handle regular single-sprite objects (with optional animation)
            renderSingle(obj, viewport, g, animatedFrame);
        }
    }
    
    private void renderSingle(RenderableObject obj, Viewport viewport, Graphics2D g, BufferedImage animatedFrame) {
        // Use animated frame if available, otherwise load sprite
        BufferedImage sprite = animatedFrame;
        if (sprite == null) {
            // Special handling for Player (via PlayerAdapter)
            if (obj instanceof org.entos.fairlight.graphics.adapters.PlayerAdapter) {
                sprite = ((org.entos.fairlight.graphics.adapters.PlayerAdapter) obj).getCurrentSprite();
            } else {
                // Use object type for new system, fallback to sprite path
                sprite = SpriteLoader.loadObjectSprite(
                    obj.getType(),  // Object type (e.g., "BARREL", "TORCH")
                    obj.getSpritePath(),  // Fallback sprite path
                    obj.getSpriteWidth(), 
                    obj.getSpriteHeight()
                );
            }
        }
        if (sprite == null) return;
        
        // Convert to screen coordinates
        Point screenPos = viewport.worldToScreen(obj.getX(), obj.getY(), obj.getZ());
        
        int width = (int)(sprite.getWidth() * viewport.getZoom());
        int height = (int)(sprite.getHeight() * viewport.getZoom());
        
        // FRUSTUM CULLING: Skip rendering if object is outside viewport (with margin)
        int margin = 100; // Render margin for objects that might be partially visible
        int screenWidth = viewport.getScreenWidth();
        int screenHeight = viewport.getScreenHeight();
        
        // Check if object is completely outside viewport
        if (screenPos.x + width < -margin || 
            screenPos.x - width > screenWidth + margin ||
            screenPos.y + height < -margin || 
            screenPos.y - height > screenHeight + margin) {
            return; // Object is outside viewport, skip rendering
        }
        
        // Special handling for Player: use TITLE_HEIGHT offset (legacy behavior)
        int yOffset = 0;
        if (obj instanceof org.entos.fairlight.graphics.adapters.PlayerAdapter) {
            // Player needs special offset (TITLE_HEIGHT)
            int playerTileHeight = org.entos.fairlight.graphics.TileSet.player.TITLE_HEIGHT;
            yOffset = (int)(playerTileHeight * viewport.getZoom());
        }
        
        // Render centered at base (with offset for player)
        g.drawImage(sprite, screenPos.x - width / 2, screenPos.y - height + yOffset, width, height, null);
    }
    
    // Multi-part rendering removed - not supported with RenderableObject abstraction yet
    // TODO: Add sprite parts support to RenderableObject interface
    
    private void renderWallMounted(RenderableObject obj, RenderableRoom room, Viewport viewport, Graphics2D g, BufferedImage animatedFrame) {
        // Find the wall this object is mounted on
        var walls = room.getWalls();
        org.entos.fairlight.graphics.RenderableWall wall = findWall(walls, obj.getWallId(), room);
        if (wall == null) {
            // Fallback to regular rendering
            renderSingle(obj, viewport, g, animatedFrame);
            return;
        }
        
        // Calculate position along wall
        double wallLength = wall.getLength();
        double wallPos = obj.getWallPosition() * wallLength;
        
        // Calculate world position on wall
        var start = wall.getStart();
        var end = wall.getEnd();
        double dx = end.x - start.x;
        double dy = end.y - start.y;
        double normalizedDx = dx / wallLength;
        double normalizedDy = dy / wallLength;
        
        double objX = start.x + normalizedDx * wallPos;
        double objY = start.y + normalizedDy * wallPos;
        double objZ = obj.getZ();
        
        // Use animated frame if available, otherwise load sprite
        BufferedImage sprite = animatedFrame;
        if (sprite == null) {
            sprite = SpriteLoader.loadObjectSprite(
                obj.getType(),
                obj.getSpritePath(),
                obj.getSpriteWidth(),
                obj.getSpriteHeight()
            );
        }
        if (sprite == null) return;
        
        // Convert to screen coordinates
        Point screenPos = viewport.worldToScreen(objX, objY, objZ);
        
        int width = (int)(sprite.getWidth() * viewport.getZoom());
        int height = (int)(sprite.getHeight() * viewport.getZoom());
        
        // FRUSTUM CULLING: Skip rendering if object is outside viewport (with margin)
        int margin = 100; // Render margin for objects that might be partially visible
        int screenWidth = viewport.getScreenWidth();
        int screenHeight = viewport.getScreenHeight();
        
        // Check if object is completely outside viewport
        if (screenPos.x + width < -margin || 
            screenPos.x - width > screenWidth + margin ||
            screenPos.y + height < -margin || 
            screenPos.y - height > screenHeight + margin) {
            return; // Object is outside viewport, skip rendering
        }
        
        // Render on wall (offset slightly from wall surface)
        g.drawImage(sprite, screenPos.x - width / 2, screenPos.y - height, width, height, null);
    }
    
    private org.entos.fairlight.graphics.RenderableWall findWall(List<org.entos.fairlight.graphics.RenderableWall> walls, String wallId, RenderableRoom room) {
        if (walls == null || wallId == null) return null;
        
        var bounds = room.getBounds();
        
        // Try to find wall by matching wallId to wall characteristics
        for (var wall : walls) {
            var start = wall.getStart();
            var end = wall.getEnd();
            
            // Simple matching - can be improved
            if (wallId.contains("west") && wall.isVertical() && start.x < bounds.minX + 1) {
                return wall;
            }
            if (wallId.contains("north") && wall.isHorizontal() && start.y > bounds.maxY - 1) {
                return wall;
            }
            if (wallId.contains("east") && wall.isVertical() && start.x > bounds.maxX - 1) {
                return wall;
            }
            if (wallId.contains("south") && wall.isHorizontal() && start.y < bounds.minY + 1) {
                return wall;
            }
        }
        
        // Fallback to first wall
        if (!walls.isEmpty()) {
            return walls.get(0);
        }
        return null;
    }
    
    public void updateAnimatedObjects(double deltaTime) {
        for (var animated : animatedObjects.values()) {
            animated.update(deltaTime);
        }
    }
    
    public void registerAnimatedObject(String objectId, org.entos.fairlight.world.AnimatedObject animated) {
        animatedObjects.put(objectId, animated);
    }
}

