package org.entos.fairlight.core.geom;

/** An axis-aligned box in world coordinates. Immutable. */
public record Bounds3D(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    /** The smallest penetration that counts as overlap. Edge to edge is not overlap. */
    public static final double EPS = 1e-6;

    /** A box centred on (cx, cy) in the floor plane, with its bottom at z and the size sx, sy, sz. */
    public static Bounds3D ofCentre(double cx, double cy, double z, double sx, double sy, double sz) {
        return new Bounds3D(cx - sx / 2, cy - sy / 2, z, cx + sx / 2, cy + sy / 2, z + sz);
    }

    public double min(Axis a) {
        return switch (a) { case X -> minX; case Y -> minY; case Z -> minZ; };
    }

    public double max(Axis a) {
        return switch (a) { case X -> maxX; case Y -> maxY; case Z -> maxZ; };
    }

    public double size(Axis a) { return max(a) - min(a); }
    public double sizeX() { return maxX - minX; }
    public double sizeY() { return maxY - minY; }
    public double sizeZ() { return maxZ - minZ; }
    public double centreX() { return (minX + maxX) / 2; }
    public double centreY() { return (minY + maxY) / 2; }

    /** True if the boxes overlap by more than eps along axis a. */
    public boolean overlapsOn(Axis a, Bounds3D o, double eps) {
        return min(a) < o.max(a) - eps && max(a) > o.min(a) + eps;
    }

    public boolean intersects(Bounds3D o, double eps) {
        return minX < o.maxX - eps && maxX > o.minX + eps
            && minY < o.maxY - eps && maxY > o.minY + eps
            && minZ < o.maxZ - eps && maxZ > o.minZ + eps;
    }

    public boolean intersects(Bounds3D o) { return intersects(o, EPS); }

    public boolean containsPoint(double x, double y, double z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public Bounds3D translate(double dx, double dy, double dz) {
        return new Bounds3D(minX + dx, minY + dy, minZ + dz, maxX + dx, maxY + dy, maxZ + dz);
    }

    public Bounds3D translate(Axis a, double d) {
        return switch (a) {
            case X -> translate(d, 0, 0);
            case Y -> translate(0, d, 0);
            case Z -> translate(0, 0, d);
        };
    }

    /** The box stretched by d along axis a (d may be negative). */
    public Bounds3D extrude(Axis a, double d) {
        double lo = Math.min(0, d), hi = Math.max(0, d);
        return switch (a) {
            case X -> new Bounds3D(minX + lo, minY, minZ, maxX + hi, maxY, maxZ);
            case Y -> new Bounds3D(minX, minY + lo, minZ, maxX, maxY + hi, maxZ);
            case Z -> new Bounds3D(minX, minY, minZ + lo, maxX, maxY, maxZ + hi);
        };
    }

    public Bounds3D growXY(double m) {
        return new Bounds3D(minX - m, minY - m, minZ, maxX + m, maxY + m, maxZ);
    }
}
