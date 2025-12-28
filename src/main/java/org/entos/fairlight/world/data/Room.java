package org.entos.fairlight.world.data;

import org.entos.fairlight.core.Bounds3D;
import org.entos.fairlight.world.data.LevelDefinition.RoomDefinition;
import org.entos.fairlight.world.data.LevelDefinition.WallDefinition;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a room in the game world - PURE DATA
 * No rendering logic here!
 */
public class Room {
    private String id;
    private String name;
    private double minX, minY, minZ;
    private double maxX, maxY, maxZ;
    private int floorLevel;
    private String floorTexture;
    private String wallTexture;
    private List<Wall> walls;
    private List<WorldObject> objects;
    
    public Room(RoomDefinition def) {
        this.id = def.id;
        this.name = def.name;
        this.floorLevel = def.floorLevel;
        this.floorTexture = def.floorTexture != null ? def.floorTexture : "default";
        this.wallTexture = def.wallTexture != null ? def.wallTexture : "default";
        
        var bounds = def.bounds;
        this.minX = bounds.minX;
        this.minY = bounds.minY;
        this.minZ = bounds.minZ;
        this.maxX = bounds.maxX;
        this.maxY = bounds.maxY;
        this.maxZ = bounds.maxZ;
        
        // Create walls from definitions
        walls = new ArrayList<>();
        if (def.walls != null) {
            for (WallDefinition wallDef : def.walls) {
                walls.add(new Wall(wallDef));
            }
        }
        
        objects = new ArrayList<>();
    }
    
    public boolean contains(double x, double y, double z) {
        return x >= minX && x <= maxX && 
               y >= minY && y <= maxY && 
               z >= minZ && z <= maxZ;
    }
    
    public boolean contains(double x, double y) {
        return x >= minX && x <= maxX && 
               y >= minY && y <= maxY;
    }
    
    public Bounds3D getBounds() {
        return new Bounds3D(minX, minY, minZ, maxX, maxY, maxZ);
    }
    
    // Getters
    public String getId() { return id; }
    public String getName() { return name; }
    public int getFloorLevel() { return floorLevel; }
    public double getMinX() { return minX; }
    public double getMinY() { return minY; }
    public double getMinZ() { return minZ; }
    public double getMaxX() { return maxX; }
    public double getMaxY() { return maxY; }
    public double getMaxZ() { return maxZ; }
    public String getFloorTexture() { return floorTexture; }
    public String getWallTexture() { return wallTexture; }
    public List<Wall> getWalls() { return walls; }
    public List<WorldObject> getObjects() { return objects; }
    
    public void addObject(WorldObject obj) {
        objects.add(obj);
    }
    
    /**
     * Wall definition - PURE DATA
     * Contains geometric information and openings
     */
    public static class Wall {
        private double startX, startY, startZ;
        private double endX, endY, endZ;
        private double height;
        private boolean solid;
        private String texture;
        private List<Opening> openings;
        
        public Wall(WallDefinition def) {
            this.startX = def.start.x;
            this.startY = def.start.y;
            this.startZ = def.start.z;
            this.endX = def.end.x;
            this.endY = def.end.y;
            this.endZ = def.end.z;
            this.height = def.height;
            this.solid = def.solid;
            this.texture = def.texture != null ? def.texture : "default";
            
            // Convert opening definitions
            this.openings = new ArrayList<>();
            if (def.openings != null) {
                for (var openingDef : def.openings) {
                    openings.add(new Opening(openingDef));
                }
            }
        }
        
        public double getStartX() { return startX; }
        public double getStartY() { return startY; }
        public double getStartZ() { return startZ; }
        public double getEndX() { return endX; }
        public double getEndY() { return endY; }
        public double getEndZ() { return endZ; }
        public double getHeight() { return height; }
        public boolean isSolid() { return solid; }
        public String getTexture() { return texture; }
        public List<Opening> getOpenings() { return openings; }
        
        /**
         * Calculate wall length
         */
        public double getLength() {
            double dx = endX - startX;
            double dy = endY - startY;
            return Math.sqrt(dx * dx + dy * dy);
        }
        
        /**
         * Check if wall is vertical (along Y-axis)
         */
        public boolean isVertical() {
            return Math.abs(endX - startX) < 0.1;
        }
        
        /**
         * Check if wall is horizontal (along X-axis)
         */
        public boolean isHorizontal() {
            return Math.abs(endY - startY) < 0.1;
        }
        
        /**
         * Opening definition - normalized position (0.0 to 1.0) along wall
         */
        public static class Opening {
            private double start;  // 0.0 to 1.0
            private double end;    // 0.0 to 1.0
            private double minZ;   // Height start
            private double maxZ;   // Height end
            
            public Opening(LevelDefinition.OpeningDefinition def) {
                this.start = def.start;
                this.end = def.end;
                this.minZ = def.minZ;
                this.maxZ = def.maxZ;
            }
            
            public double getStart() { return start; }
            public double getEnd() { return end; }
            public double getMinZ() { return minZ; }
            public double getMaxZ() { return maxZ; }
            
            /**
             * Check if a normalized position (0.0-1.0) and Z-height is in this opening
             */
            public boolean contains(double normalizedPos, double z) {
                return normalizedPos >= start && normalizedPos < end &&
                       z >= minZ && z < maxZ;
            }
        }
    }
}

