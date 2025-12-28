package org.entos.fairlight.world.systems;

import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.world.systems.interfaces.ICollisionSystem;
import org.entos.fairlight.world.Collidable;
import org.entos.fairlight.world.data.Room;
import org.entos.fairlight.world.data.WorldObject;

import java.util.List;

/**
 * Generic collision detection system
 * 
 * Works with any Collidable entity (Player, WorldObject, NPCs, etc.)
 * 
 * Responsibilities:
 * - Generic collision checking for any entity
 * - Check collisions with walls
 * - Check collisions with other entities
 * - Return collision results with type information
 * 
 * Architecture:
 * - Single generic checkCollision() method for all entities
 * - Entity-agnostic: works with Player, WorldObject, or any Collidable
 * - Extensible: easy to add new entity types (NPCs, projectiles, etc.)
 * 
 * Implements ICollisionSystem interface for abstraction and testability
 */
public class CollisionSystem implements ICollisionSystem {
    
    /**
     * Collision result indicating if movement is allowed and what type of collision occurred
     * @deprecated Use ICollisionSystem.CollisionResult instead
     */
    @Deprecated
    public static class CollisionResult extends ICollisionSystem.CollisionResult {
        public CollisionResult(boolean canMove, CollisionType type) {
            super(canMove, type.toInterfaceType());
        }
        
        public CollisionResult(boolean canMove, CollisionType type, String details) {
            super(canMove, type.toInterfaceType(), details);
        }
    }
    
    /**
     * Type of collision
     * @deprecated Use ICollisionSystem.CollisionType instead
     */
    @Deprecated
    public enum CollisionType {
        NONE(ICollisionSystem.CollisionType.NONE),
        ROOM_BOUNDS(ICollisionSystem.CollisionType.ROOM_BOUNDS),
        WALL(ICollisionSystem.CollisionType.WALL),
        OBJECT(ICollisionSystem.CollisionType.OBJECT);
        
        private final ICollisionSystem.CollisionType interfaceType;
        
        CollisionType(ICollisionSystem.CollisionType interfaceType) {
            this.interfaceType = interfaceType;
        }
        
        public ICollisionSystem.CollisionType toInterfaceType() {
            return interfaceType;
        }
    }
    
    /**
     * Generic collision check for any Collidable entity
     * 
     * This is the single, unified collision detection method used by:
     * - Player movement
     * - Object pushing
     * - Object placement
     * - Future: NPCs, projectiles, etc.
     * 
     * @param room Current room
     * @param entity The entity being moved (must implement Collidable)
     * @param newX Desired new X position
     * @param newY Desired new Y position
     * @param newZ Desired new Z position
     * @param otherEntities List of other collidable entities in the room (excluding the moving entity)
     * @return CollisionResult indicating if movement is allowed
     */
    @Override
    public ICollisionSystem.CollisionResult checkCollision(
        Room room,
        Collidable entity,
        double newX, double newY, double newZ,
        List<Collidable> otherEntities
    ) {
        Collidable.CollisionBounds bounds = entity.getCollisionBounds();
        String entityId = entity.getCollisionId();
        
        // 1. Check room bounds
        if (!room.contains(newX, newY, newZ)) {
            return new ICollisionSystem.CollisionResult(false, ICollisionSystem.CollisionType.ROOM_BOUNDS, "Entity outside room bounds");
        }
        
        // Check if entity would be outside bounds considering entity size
        double halfWidth = bounds.getHalfWidth();
        double halfLength = bounds.getHalfLength();
        if (!room.contains(newX - halfWidth, newY - halfLength, newZ) ||
            !room.contains(newX + halfWidth, newY + halfLength, newZ) ||
            !room.contains(newX, newY, newZ + bounds.height)) {
            return new ICollisionSystem.CollisionResult(false, ICollisionSystem.CollisionType.ROOM_BOUNDS, "Entity size exceeds room bounds");
        }
        
        // 2. Check wall collisions
        for (org.entos.fairlight.world.data.Room.Wall wall : room.getWalls()) {
            if (wall.isSolid() && intersectsWall(newX, newY, newZ, bounds.width, bounds.length, bounds.height, wall)) {
                return new ICollisionSystem.CollisionResult(false, ICollisionSystem.CollisionType.WALL, "Collision with wall: " + wall.getTexture());
            }
        }
        
        // 3. Check entity collisions (excluding the moving entity itself)
        for (Collidable other : otherEntities) {
            if (!other.isActive()) continue;
            if (other.getCollisionId().equals(entityId)) continue; // Skip self
            
            // Check if other entity blocks movement
            // Solid entities always block, non-solid entities block unless climbable
            if (other.isSolid() || (!other.canClimb() && other.isSolid())) {
                if (intersectsCollidable(newX, newY, newZ, bounds, other)) {
                    return new ICollisionSystem.CollisionResult(false, ICollisionSystem.CollisionType.OBJECT, "Collision with: " + other.getCollisionId());
                }
            }
        }
        
        return new ICollisionSystem.CollisionResult(true, ICollisionSystem.CollisionType.NONE);
    }
    
    /**
     * Legacy method returning old CollisionResult type (for backward compatibility)
     * @deprecated Use checkCollision() which returns ICollisionSystem.CollisionResult
     */
    @Deprecated
    public CollisionResult checkCollisionLegacy(
        Room room,
        Collidable entity,
        double newX, double newY, double newZ,
        List<Collidable> otherEntities
    ) {
        ICollisionSystem.CollisionResult result = checkCollision(room, entity, newX, newY, newZ, otherEntities);
        // Convert to legacy type
        CollisionType legacyType = convertToLegacyType(result.type);
        return new CollisionResult(result.canMove, legacyType, result.details);
    }
    
    private CollisionType convertToLegacyType(ICollisionSystem.CollisionType type) {
        switch (type) {
            case NONE: return CollisionType.NONE;
            case ROOM_BOUNDS: return CollisionType.ROOM_BOUNDS;
            case WALL: return CollisionType.WALL;
            case OBJECT: return CollisionType.OBJECT;
            default: return CollisionType.NONE;
        }
    }
    
    /**
     * Legacy method for player movement (for backward compatibility)
     * @deprecated Use checkCollision() with Collidable instead
     */
    @Deprecated
    public CollisionResult checkMovement(
        Room room,
        double currentX, double currentY, double currentZ,
        double newX, double newY, double newZ,
        List<WorldObject> objects,
        double playerWidth, double playerLength, double playerHeight
    ) {
        // Create temporary Collidable for player
        Collidable playerEntity = new Collidable() {
            @Override
            public Point3D getPosition() { return new Point3D(currentX, currentY, currentZ); }
            @Override
            public CollisionBounds getCollisionBounds() { return new CollisionBounds(playerWidth, playerLength, playerHeight); }
            @Override
            public String getCollisionId() { return "player"; }
            @Override
            public boolean isSolid() { return true; }
            @Override
            public boolean canClimb() { return false; }
            @Override
            public boolean isActive() { return true; }
        };
        
        // Convert WorldObjects to Collidables
        List<Collidable> collidables = new java.util.ArrayList<>();
        for (WorldObject obj : objects) {
            if (obj.isSolid() && !obj.canClimb() && !obj.isCollected()) {
                collidables.add(obj);
            }
        }
        
        ICollisionSystem.CollisionResult result = checkCollision(room, playerEntity, newX, newY, newZ, collidables);
        // Convert to legacy type for backward compatibility
        CollisionType legacyType = convertToLegacyType(result.type);
        return new CollisionResult(result.canMove, legacyType, result.details);
    }
    
    /**
     * Check if a point/box intersects with a wall
     * 
     * For isometric view, we check if the player's bounding box intersects with the wall's line segment
     */
    private boolean intersectsWall(
        double x, double y, double z,
        double width, double length, double height,
        org.entos.fairlight.world.data.Room.Wall wall
    ) {
        // Check Z-height: player must be within wall height range
        double wallTopZ = wall.getStartZ() + wall.getHeight();
        if (z + height < wall.getStartZ() || z > wallTopZ) {
            return false; // Player is above or below wall
        }
        
        // Get wall line segment
        double wallStartX = wall.getStartX();
        double wallStartY = wall.getStartY();
        double wallEndX = wall.getEndX();
        double wallEndY = wall.getEndY();
        
        // Calculate player bounding box
        double halfWidth = width / 2.0;
        double halfLength = length / 2.0;
        double playerMinX = x - halfWidth;
        double playerMaxX = x + halfWidth;
        double playerMinY = y - halfLength;
        double playerMaxY = y + halfLength;
        
        // Check if wall is vertical (along Y-axis)
        if (wall.isVertical()) {
            // Wall is vertical: check if player X is on the "wrong" side
            double wallX = wallStartX;
            double wallMinY = Math.min(wallStartY, wallEndY);
            double wallMaxY = Math.max(wallStartY, wallEndY);
            
            // Check if player box overlaps with wall line segment
            if (playerMinX <= wallX && playerMaxX >= wallX) {
                // Player X overlaps with wall X
                // Check if player Y overlaps with wall Y range
                if (playerMinY <= wallMaxY && playerMaxY >= wallMinY) {
                    return true;
                }
            }
        } else if (wall.isHorizontal()) {
            // Wall is horizontal: check if player Y is on the "wrong" side
            double wallY = wallStartY;
            double wallMinX = Math.min(wallStartX, wallEndX);
            double wallMaxX = Math.max(wallStartX, wallEndX);
            
            // Check if player box overlaps with wall line segment
            if (playerMinY <= wallY && playerMaxY >= wallY) {
                // Player Y overlaps with wall Y
                // Check if player X overlaps with wall X range
                if (playerMinX <= wallMaxX && playerMaxX >= wallMinX) {
                    return true;
                }
            }
        } else {
            // Diagonal wall: use line-segment intersection
            return lineSegmentIntersectsBox(
                wallStartX, wallStartY, wallEndX, wallEndY,
                playerMinX, playerMinY, playerMaxX, playerMaxY
            );
        }
        
        return false;
    }
    
    /**
     * Check if a line segment intersects with an axis-aligned bounding box
     */
    private boolean lineSegmentIntersectsBox(
        double lineX1, double lineY1, double lineX2, double lineY2,
        double boxMinX, double boxMinY, double boxMaxX, double boxMaxY
    ) {
        // Check if line segment endpoints are inside box
        if (isPointInBox(lineX1, lineY1, boxMinX, boxMinY, boxMaxX, boxMaxY) ||
            isPointInBox(lineX2, lineY2, boxMinX, boxMinY, boxMaxX, boxMaxY)) {
            return true;
        }
        
        // Check if line segment intersects any of the box edges
        // Top edge
        if (lineSegmentIntersectsLineSegment(lineX1, lineY1, lineX2, lineY2, boxMinX, boxMinY, boxMaxX, boxMinY)) {
            return true;
        }
        // Bottom edge
        if (lineSegmentIntersectsLineSegment(lineX1, lineY1, lineX2, lineY2, boxMinX, boxMaxY, boxMaxX, boxMaxY)) {
            return true;
        }
        // Left edge
        if (lineSegmentIntersectsLineSegment(lineX1, lineY1, lineX2, lineY2, boxMinX, boxMinY, boxMinX, boxMaxY)) {
            return true;
        }
        // Right edge
        if (lineSegmentIntersectsLineSegment(lineX1, lineY1, lineX2, lineY2, boxMaxX, boxMinY, boxMaxX, boxMaxY)) {
            return true;
        }
        
        return false;
    }
    
    /**
     * Check if a point is inside a box
     */
    private boolean isPointInBox(double px, double py, double boxMinX, double boxMinY, double boxMaxX, double boxMaxY) {
        return px >= boxMinX && px <= boxMaxX && py >= boxMinY && py <= boxMaxY;
    }
    
    /**
     * Check if two line segments intersect
     * Using cross product method
     */
    private boolean lineSegmentIntersectsLineSegment(
        double x1, double y1, double x2, double y2,
        double x3, double y3, double x4, double y4
    ) {
        double d = (x1 - x2) * (y3 - y4) - (y1 - y2) * (x3 - x4);
        if (Math.abs(d) < 1e-10) return false; // Lines are parallel
        
        double t = ((x1 - x3) * (y3 - y4) - (y1 - y3) * (x3 - x4)) / d;
        double u = -((x1 - x2) * (y1 - y3) - (y1 - y2) * (x1 - x3)) / d;
        
        return t >= 0 && t <= 1 && u >= 0 && u <= 1;
    }
    
    /**
     * Check if two Collidable entities intersect
     * Uses AABB (Axis-Aligned Bounding Box) collision
     */
    private boolean intersectsCollidable(
        double x, double y, double z,
        Collidable.CollisionBounds bounds,
        Collidable other
    ) {
        Point3D otherPos = other.getPosition();
        Collidable.CollisionBounds otherBounds = other.getCollisionBounds();
        
        // Calculate first entity bounding box
        double halfWidth = bounds.getHalfWidth();
        double halfLength = bounds.getHalfLength();
        double minX = x - halfWidth;
        double maxX = x + halfWidth;
        double minY = y - halfLength;
        double maxY = y + halfLength;
        double minZ = z;
        double maxZ = z + bounds.height;
        
        // Calculate other entity bounding box
        double otherHalfWidth = otherBounds.getHalfWidth();
        double otherHalfLength = otherBounds.getHalfLength();
        double otherMinX = otherPos.x - otherHalfWidth;
        double otherMaxX = otherPos.x + otherHalfWidth;
        double otherMinY = otherPos.y - otherHalfLength;
        double otherMaxY = otherPos.y + otherHalfLength;
        double otherMinZ = otherPos.z;
        double otherMaxZ = otherPos.z + otherBounds.height;
        
        // AABB collision check
        return minX <= otherMaxX && maxX >= otherMinX &&
               minY <= otherMaxY && maxY >= otherMinY &&
               minZ <= otherMaxZ && maxZ >= otherMinZ;
    }
    
    /**
     * Legacy method for object-object intersection (for backward compatibility)
     * @deprecated Use intersectsCollidable() instead
     */
    @Deprecated
    private boolean intersectsObject(
        double x, double y, double z,
        double playerWidth, double playerLength, double playerHeight,
        WorldObject obj
    ) {
        Collidable.CollisionBounds bounds = new Collidable.CollisionBounds(playerWidth, playerLength, playerHeight);
        return intersectsCollidable(x, y, z, bounds, obj);
    }
}

