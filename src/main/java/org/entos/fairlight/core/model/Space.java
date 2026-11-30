package org.entos.fairlight.core.model;

import java.util.ArrayList;
import java.util.List;

/** Ett rektangulärt utrymme: rum, gård, tornvåning, skogsdel eller fält. */
public final class Space {
    /** Bjälklagets tjocklek under golvet. */
    public static final double SLAB = 0.25;

    public final String id;
    public String name;
    public SpaceKind kind;
    public double minX, minY, maxX, maxY;
    public double floorZ;
    /** Fri höjd från golv till tak. */
    public double height;
    /** Golvets material, till exempel "plank". */
    public String floor;
    /** Atmosphere in the space: "mist", "ash", "embers", "dust" or null for none. */
    public String ambience;
    /** Hål i golvet som {minX, minY, maxX, maxY}. */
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

    /** Sant om punkten ligger i utrymmet, med marginal m i golvplanet och mz i höjdled. */
    public boolean contains(double x, double y, double z, double m, double mz) {
        return x >= minX - m && x <= maxX + m && y >= minY - m && y <= maxY + m
            && z >= zMin() - mz && z < zMax() + mz;
    }
}
