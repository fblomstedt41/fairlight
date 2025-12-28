package org.entos.fairlight.graphics.adapters;

import org.entos.fairlight.core.Bounds3D;
import org.entos.fairlight.core.Point3D;
import org.entos.fairlight.graphics.RenderableRoom;
import org.entos.fairlight.graphics.RenderableWall;
import org.entos.fairlight.graphics.RenderableOpening;
import org.entos.fairlight.world.data.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Adapter to convert Room (World Layer) to RenderableRoom (Rendering Layer)
 * This breaks the dependency between Rendering Layer and World Layer
 */
public class RoomAdapter implements RenderableRoom {
    private final Room room;
    
    public RoomAdapter(Room room) {
        this.room = room;
    }
    
    @Override
    public String getId() {
        return room.getId();
    }
    
    @Override
    public String getName() {
        return room.getName();
    }
    
    @Override
    public Bounds3D getBounds() {
        return room.getBounds();
    }
    
    @Override
    public String getFloorTexture() {
        return room.getFloorTexture();
    }
    
    @Override
    public String getWallTexture() {
        return room.getWallTexture();
    }
    
    @Override
    public List<RenderableWall> getWalls() {
        return room.getWalls().stream()
            .map(WallAdapter::new)
            .collect(Collectors.toList());
    }
    
    @Override
    public int getFloorLevel() {
        return room.getFloorLevel();
    }
    
    /**
     * Adapter for Room.Wall to RenderableWall
     */
    private static class WallAdapter implements RenderableWall {
        private final Room.Wall wall;
        
        public WallAdapter(Room.Wall wall) {
            this.wall = wall;
        }
        
        @Override
        public Point3D getStart() {
            return new Point3D(wall.getStartX(), wall.getStartY(), wall.getStartZ());
        }
        
        @Override
        public Point3D getEnd() {
            return new Point3D(wall.getEndX(), wall.getEndY(), wall.getEndZ());
        }
        
        @Override
        public double getHeight() {
            return wall.getHeight();
        }
        
        @Override
        public boolean isSolid() {
            return wall.isSolid();
        }
        
        @Override
        public String getTexture() {
            return wall.getTexture();
        }
        
        @Override
        public List<RenderableOpening> getOpenings() {
            if (wall.getOpenings() == null) {
                return new ArrayList<>();
            }
            return wall.getOpenings().stream()
                .map(OpeningAdapter::new)
                .collect(Collectors.toList());
        }
        
        @Override
        public double getLength() {
            return wall.getLength();
        }
        
        @Override
        public boolean isVertical() {
            return wall.isVertical();
        }
        
        @Override
        public boolean isHorizontal() {
            return wall.isHorizontal();
        }
    }
    
    /**
     * Adapter for Room.Wall.Opening to RenderableOpening
     */
    private static class OpeningAdapter implements RenderableOpening {
        private final Room.Wall.Opening opening;
        
        public OpeningAdapter(Room.Wall.Opening opening) {
            this.opening = opening;
        }
        
        @Override
        public double getStart() {
            return opening.getStart();
        }
        
        @Override
        public double getEnd() {
            return opening.getEnd();
        }
        
        @Override
        public double getMinZ() {
            return opening.getMinZ();
        }
        
        @Override
        public double getMaxZ() {
            return opening.getMaxZ();
        }
        
        @Override
        public boolean contains(double normalizedPos, double z) {
            return opening.contains(normalizedPos, z);
        }
    }
}

