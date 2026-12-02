package org.entos.fairlight.core.model;

import org.entos.fairlight.core.geom.Bounds3D;

import java.util.ArrayList;
import java.util.List;

/**
 * A wall on the edge between two spaces. It belongs to the world, not to a room.
 * alongX means the wall runs along X at a fixed Y (a north or south edge).
 */
public final class Wall {
    /** The wall's thickness. Half lies on each side of the edge. */
    public static final double T = 0.25;

    public final String id;
    public boolean alongX;
    /** The edge's fixed coordinate: Y if alongX, otherwise X. */
    public double at;
    public double from, to;
    public double baseZ, height;
    public String material;
    public final List<Opening> openings = new ArrayList<>();

    public Wall(String id, boolean alongX, double at, double from, double to, double baseZ, double height,
                String material) {
        this.id = id;
        this.alongX = alongX;
        this.at = at;
        this.from = from;
        this.to = to;
        this.baseZ = baseZ;
        this.height = height;
        this.material = material;
    }

    public double topZ() { return baseZ + height; }

    /** The box for the stretch a..b along the wall, between the heights z0 and z1. */
    public Bounds3D box(double a, double b, double z0, double z1) {
        return alongX
            ? new Bounds3D(a, at - T / 2, z0, b, at + T / 2, z1)
            : new Bounds3D(at - T / 2, a, z0, at + T / 2, b, z1);
    }

    public Bounds3D box() { return box(from, to, baseZ, topZ()); }
}
