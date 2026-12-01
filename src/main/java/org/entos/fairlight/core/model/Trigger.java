package org.entos.fairlight.core.model;

/** En mekanism: en utlösare som styr en dörr. */
public final class Trigger {
    public enum Type {
        /** Vikt på en golvyta: dörren är öppen så länge vikten räcker. */
        PLATE,
        /** Vikt i en korg: dörren öppnas och går i lås för gott. */
        BASKET
    }

    public final String name;
    public Type type;
    /** Ytan som känner av vikt: {minX, minY, maxX, maxY} vid höjden z. */
    public double minX, minY, maxX, maxY, z;
    public double needKg;
    /** Namnet på dörren som styrs. */
    public String door;
    /** Sant när mekanismen gått i lås för gott. */
    public boolean latched;
    /** Senast uppmätt vikt. */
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
