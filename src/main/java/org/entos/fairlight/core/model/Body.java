package org.entos.fairlight.core.model;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;

/** A moving or movable box in the world: a figure, a piece of furniture or an item. */
public final class Body {
    public final int id;
    /** Archetype, for example "player", "barrel", "key". Decides picture and sound. */
    public String kind;
    /** Unique name in the level, or null. Used by mechanisms, scripts and saving. */
    public String name;

    /** Centre in the floor plane and bottom in height. */
    public double x, y, z;
    public double sx, sy, sz;
    public double vx, vy, vz;
    public double massKg;
    public Layer layer = Layer.SOLID;
    /** Fixed: never moved by the physics. */
    public boolean fixed;
    public boolean grounded;
    /** Id of the body this one stands on, or -1. */
    public int supportId = -1;
    /** Highest point since the body last stood on something. Gives the height of the fall on landing. */
    public double airPeakZ;
    public String spaceId;
    /** What the body last stood on: a floor material or an archetype. */
    public String surface = "";
    public Dir8 facing = Dir8.S;
    /** Carried by this figure, and then not in the world. -1 if it is not carried. */
    public int heldBy = -1;
    /** False when the body has been taken out of the game (a dead enemy, a used-up thing). */
    public boolean alive = true;

    public Actor actor;
    public Item item;
    public Door door;
    public Brain brain;

    public Body(int id, String kind, double x, double y, double z, double sx, double sy, double sz, double massKg) {
        this.id = id;
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.massKg = massKg;
        this.airPeakZ = z;
    }

    public Bounds3D bounds() { return Bounds3D.ofCentre(x, y, z, sx, sy, sz); }

    /** True if the body is in the world and can block or be drawn. */
    public boolean present() { return alive && heldBy < 0; }

    /** True if the body takes up room: it is present and is not an open door. */
    public boolean solidNow() { return present() && (door == null || !door.open); }

    public double top() { return z + sz; }
}
