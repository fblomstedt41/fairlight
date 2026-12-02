package org.entos.fairlight.core.model;

/** A hole in a wall: a doorway, door, window or a fully open side. */
public final class Opening {
    public enum Kind { DOORWAY, DOOR, WINDOW, OPEN_SIDE }

    public Kind kind;
    /** Position along the wall, in world coordinates. */
    public double from, to;
    /** The hole's bottom and top edge in height. */
    public double z0, z1;
    /** True if the neighbouring space should show through the hole. */
    public boolean seeThrough = true;
    /** True if the hole has bars: it can be seen through but not walked through. */
    public boolean barred;

    public Opening(Kind kind, double from, double to, double z0, double z1) {
        this.kind = kind;
        this.from = from;
        this.to = to;
        this.z0 = z0;
        this.z1 = z1;
    }
}
