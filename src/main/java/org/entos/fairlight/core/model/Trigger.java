package org.entos.fairlight.core.model;

/** A mechanism: a trigger that works a door. */
public final class Trigger {
    public enum Type {
        /** Weight on an area of floor: the door is open as long as there is enough weight. */
        PLATE,
        /** Weight in a basket: the door opens and latches for good. */
        BASKET
    }

    public final String name;
    public Type type;
    /** The area that senses weight: {minX, minY, maxX, maxY} at height z. */
    public double minX, minY, maxX, maxY, z;
    public double needKg;
    /** The name of the door it works. */
    public String door;
    /** True once the mechanism has latched for good. */
    public boolean latched;
    /** The weight last measured. */
    public double loadKg;
    public boolean active;

    public Trigger(String name, Type type, double minX, double minY, double maxX, double maxY, double z,
                   double needKg, String door) {
        this.name = name;
        this.type = type;
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
        this.z = z;
        this.needKg = needKg;
        this.door = door;
    }
}
