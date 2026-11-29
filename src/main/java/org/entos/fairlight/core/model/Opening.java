package org.entos.fairlight.core.model;

/** Ett hål i en vägg: dörrhål, dörr, fönster eller en helt öppen sida. */
public final class Opening {
    public enum Kind { DOORWAY, DOOR, WINDOW, OPEN_SIDE }

    public Kind kind;
    /** Läge längs väggen, i världskoordinater. */
    public double from, to;
    /** Hålets underkant och överkant i höjdled. */
    public double z0, z1;
    /** Sant om grannutrymmet ska skymta genom hålet. */
    public boolean seeThrough = true;
    /** Sant om hålet har galler: går att se igenom men inte gå igenom. */
    public boolean barred;

    public Opening(Kind kind, double from, double to, double z0, double z1) {
        this.kind = kind;
        this.from = from;
        this.to = to;
        this.z0 = z0;
        this.z1 = z1;
    }
}
