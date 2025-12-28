package org.entos.fairlight.world.visibility;

import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.Direction;

import java.util.List;

/**
 * Handles height-based occlusion (visibility blocking).
 * 
 * Determines what is visible based on:
 * - Wall height (tall walls block view)
 * - Player/viewer height (can see over low walls)
 * - Object height (tall objects like towers visible over walls)
 */
public class OcclusionSystem {
    // Height threshold for visibility (walls below this don't block view)
    private static final double LOW_WALL_THRESHOLD = 0.5;
    
    /**
     * Check if a point is visible from viewer position
     */
    public boolean isVisible(
        double fromX, double fromY, double fromZ,
        double toX, double toY, double toZ,
        org.entos.fairlight.world.data.Room room,
        List<org.entos.fairlight.world.data.Room.Wall> walls
    ) {
        // Check if any wall blocks the line of sight
        for (org.entos.fairlight.world.data.Room.Wall wall : walls) {
            if (blocksLineOfSight(fromX, fromY, fromZ, toX, toY, toZ, wall)) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * Check if a wall blocks line of sight between two points
     */
    private boolean blocksLineOfSight(
        double fromX, double fromY, double fromZ,
        double toX, double toY, double toZ,
        org.entos.fairlight.world.data.Room.Wall wall
    ) {
        // Only solid walls can block
        if (!wall.isSolid()) return false;
        
        // Check if line of sight intersects with wall
        if (!lineIntersectsWall(fromX, fromY, toX, toY, wall)) {
            return false;
        }
        
        // Check if wall height blocks view
        double wallTop = wall.getStartZ() + wall.getHeight();
        double viewerHeight = fromZ;
        double targetHeight = toZ;
        
        // Wall blocks if it's taller than viewer and target
        return wallTop > viewerHeight && wallTop > targetHeight;
    }
    
    /**
     * Check if a line segment intersects with a wall
     */
    private boolean lineIntersectsWall(double x1, double y1, double x2, double y2, org.entos.fairlight.world.data.Room.Wall wall) {
        // Simple line-segment intersection check
        // This is a simplified version - could be improved with proper line-segment intersection
        double wallMinX = Math.min(wall.getStartX(), wall.getEndX());
        double wallMaxX = Math.max(wall.getStartX(), wall.getEndX());
        double wallMinY = Math.min(wall.getStartY(), wall.getEndY());
        double wallMaxY = Math.max(wall.getStartY(), wall.getEndY());
        
        // Check if line segment intersects wall bounding box
        return lineSegmentIntersectsBox(x1, y1, x2, y2, wallMinX, wallMinY, wallMaxX, wallMaxY);
    }
    
    /**
     * Check if line segment intersects axis-aligned bounding box
     */
    private boolean lineSegmentIntersectsBox(
        double x1, double y1, double x2, double y2,
        double boxMinX, double boxMinY, double boxMaxX, double boxMaxY
    ) {
        // Simplified: check if any point of line is inside box
        // Or if line crosses box boundaries
        if (pointInBox(x1, y1, boxMinX, boxMinY, boxMaxX, boxMaxY) ||
            pointInBox(x2, y2, boxMinX, boxMinY, boxMaxX, boxMaxY)) {
            return true;
        }
        
        // Check if line crosses box (simplified check)
        double lineMinX = Math.min(x1, x2);
        double lineMaxX = Math.max(x1, x2);
        double lineMinY = Math.min(y1, y2);
        double lineMaxY = Math.max(y1, y2);
        
        return !(lineMaxX < boxMinX || lineMinX > boxMaxX ||
                 lineMaxY < boxMinY || lineMinY > boxMaxY);
    }
    
    private boolean pointInBox(double x, double y, double boxMinX, double boxMinY, double boxMaxX, double boxMaxY) {
        return x >= boxMinX && x <= boxMaxX && y >= boxMinY && y <= boxMaxY;
    }
    
    /**
     * Get maximum visible height from a position
     * Returns the height at which objects become visible
     */
    public double getMaxVisibleHeight(
        double fromX, double fromY, double fromZ,
        org.entos.fairlight.world.data.Room room,
        List<org.entos.fairlight.world.data.Room.Wall> walls
    ) {
        double maxHeight = fromZ + 10.0; // Default: can see quite high
        
        // Check each wall to see if it limits visibility
        for (org.entos.fairlight.world.data.Room.Wall wall : walls) {
            if (!wall.isSolid()) continue;
            
            double wallTop = wall.getStartZ() + wall.getHeight();
            
            // If wall is low (fence/stake), can see over it
            if (wallTop < fromZ + LOW_WALL_THRESHOLD) {
                continue; // Low wall doesn't block
            }
            
            // Tall wall limits visibility
            if (wallTop < maxHeight) {
                maxHeight = wallTop;
            }
        }
        
        return maxHeight;
    }
    
    /**
     * Check if a room is visible from primary room
     * Based on walls between them
     */
    public boolean isRoomVisible(
        org.entos.fairlight.world.data.Room primaryRoom,
        org.entos.fairlight.world.data.Room neighborRoom,
        org.entos.fairlight.world.Direction direction,
        double viewerZ
    ) {
        // Check if primary room has a solid wall in that direction
        List<org.entos.fairlight.world.data.Room.Wall> blockingWalls = getWallsInDirection(primaryRoom, direction);
        
        for (org.entos.fairlight.world.data.Room.Wall wall : blockingWalls) {
            if (!wall.isSolid()) continue;
            
            double wallTop = wall.getStartZ() + wall.getHeight();
            
            // If wall is tall enough, it blocks view
            if (wallTop > viewerZ + LOW_WALL_THRESHOLD) {
                return false; // Wall blocks view
            }
        }
        
        return true; // No blocking walls
    }
    
    /**
     * Get walls in a specific direction
     */
    private List<org.entos.fairlight.world.data.Room.Wall> getWallsInDirection(org.entos.fairlight.world.data.Room room, org.entos.fairlight.world.Direction direction) {
        List<org.entos.fairlight.world.data.Room.Wall> walls = new java.util.ArrayList<>();
        
        for (org.entos.fairlight.world.data.Room.Wall wall : room.getWalls()) {
            if (isWallInDirection(wall, room, direction)) {
                walls.add(wall);
            }
        }
        
        return walls;
    }
    
    /**
     * Check if a wall is in a specific direction from room center
     */
    private boolean isWallInDirection(org.entos.fairlight.world.data.Room.Wall wall, org.entos.fairlight.world.data.Room room, org.entos.fairlight.world.Direction direction) {
        double roomCenterX = (room.getMinX() + room.getMaxX()) / 2.0;
        double roomCenterY = (room.getMinY() + room.getMaxY()) / 2.0;
        
        double wallCenterX = (wall.getStartX() + wall.getEndX()) / 2.0;
        double wallCenterY = (wall.getStartY() + wall.getEndY()) / 2.0;
        
        double dx = wallCenterX - roomCenterX;
        double dy = wallCenterY - roomCenterY;
        
        // Check if wall is in the given direction
        switch (direction) {
            case WEST:
                return dx < 0 && Math.abs(dx) > Math.abs(dy);
            case EAST:
                return dx > 0 && Math.abs(dx) > Math.abs(dy);
            case SOUTH:
                return dy < 0 && Math.abs(dy) > Math.abs(dx);
            case NORTH:
                return dy > 0 && Math.abs(dy) > Math.abs(dx);
            default:
                return false;
        }
    }
}

