package org.entos.fairlight.core;

/**
 * 3D bounds value object
 */
public final class Bounds3D {
    public final double minX, minY, minZ;
    public final double maxX, maxY, maxZ;
    
    public Bounds3D(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
    }
    
    public boolean contains(Point3D point) {
        return point.x >= minX && point.x <= maxX &&
               point.y >= minY && point.y <= maxY &&
               point.z >= minZ && point.z <= maxZ;
    }
    
    public boolean contains(double x, double y, double z) {
        return x >= minX && x <= maxX &&
               y >= minY && y <= maxY &&
               z >= minZ && z <= maxZ;
    }
    
    public boolean contains2D(double x, double y) {
        return x >= minX && x <= maxX &&
               y >= minY && y <= maxY;
    }
    
    public Point3D getCenter() {
        return new Point3D(
            (minX + maxX) / 2.0,
            (minY + maxY) / 2.0,
            (minZ + maxZ) / 2.0
        );
    }
    
    public double getWidth() { return maxX - minX; }
    public double getHeight() { return maxY - minY; }
    public double getDepth() { return maxZ - minZ; }
    
    @Override
    public String toString() {
        return String.format("Bounds3D(%.2f-%.2f, %.2f-%.2f, %.2f-%.2f)", 
            minX, maxX, minY, maxY, minZ, maxZ);
    }
}

