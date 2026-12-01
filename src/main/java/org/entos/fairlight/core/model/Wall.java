package org.entos.fairlight.core.model;

import org.entos.fairlight.core.geom.Bounds3D;

import java.util.ArrayList;
import java.util.List;

/**
 * En vägg på kanten mellan två utrymmen. Den ägs av världen, inte av ett rum.
 * alongX betyder att väggen löper längs X vid ett fast Y (en nord- eller sydkant).
 */
public final class Wall {
    /** Väggens tjocklek. Halva ligger på var sida om kanten. */
    public static final double T = 0.25;

    public final String id;
    public boolean alongX;
    /** Kantens fasta koordinat: Y om alongX, annars X. */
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

    /** Lådan för sträckan a..b längs väggen mellan höjderna z0 och z1. */
    public Bounds3D box(double a, double b, double z0, double z1) {
        return alongX
            ? new Bounds3D(a, at - T / 2, z0, b, at + T / 2, z1)
            : new Bounds3D(at - T / 2, a, z0, at + T / 2, b, z1);
    }

    public Bounds3D box() { return box(from, to, baseZ, topZ()); }
}
