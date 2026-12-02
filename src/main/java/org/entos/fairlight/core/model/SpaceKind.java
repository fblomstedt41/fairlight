package org.entos.fairlight.core.model;

/** Kind of space. Sets the camera's zoom and the background sound. */
public enum SpaceKind {
    ROOM(1.0, false, false), CORRIDOR(1.0, false, false), TOWER(1.0, false, false),
    TOWER_TALL(0.85, false, false), HALL(0.9, false, false), LOW(1.2, false, false),
    WALLWALK(1.0, false, true), COURTYARD(0.75, true, true), FOREST(0.8, false, true),
    FIELD(0.75, true, true);

    /** Zoom at rest. */
    public final double zoom;
    /** True if the view follows the figure instead of standing still. */
    public final boolean follows;
    /** True if the space has no roof. */
    public final boolean outdoors;

    SpaceKind(double zoom, boolean follows, boolean outdoors) {
        this.zoom = zoom;
        this.follows = follows;
        this.outdoors = outdoors;
    }
}
