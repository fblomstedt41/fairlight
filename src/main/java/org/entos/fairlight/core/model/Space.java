package org.entos.fairlight.core.model;

import java.util.ArrayList;
import java.util.List;

/** A rectangular space: a room, yard, tower floor, part of a forest or a field. */
public final class Space {
    /** Thickness of the slab under the floor. */
    public static final double SLAB = 0.25;

    public final String id;
    public String name;
    public SpaceKind kind;
    public double minX, minY, maxX, maxY;
    public double floorZ;
    /** Clear height from floor to ceiling. */
    public double height;
    /** The floor's material, for example "plank". */
    public String floor;
    /** Atmosphere in the space: "mist", "ash", "embers", "dust" or null for none. */
    public String ambience;
    /** Holes in the floor as {minX, minY, maxX, maxY}. */
    public final List<double[]> floorHoles = new ArrayList<>();

    public Space(String id, String name, SpaceKind kind, double minX, double minY, double maxX, double maxY,
                 double floorZ, double height, String floor) {
        this.id = id;
        this.name = name;
        this.kind = kind;
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
        this.floorZ = floorZ;
        this.height = height;
        this.floor = floor;
    }

    public double zMin() { return floorZ - SLAB; }
    public double zMax() { return floorZ + height; }

    /** True if the point lies in the space, with margin m in the floor plane and mz in height. */
    public boolean contains(double x, double y, double z, double m, double mz) {
        return x >= minX - m && x <= maxX + m && y >= minY - m && y <= maxY + m
            && z >= zMin() - mz && z < zMax() + mz;
    }
}
