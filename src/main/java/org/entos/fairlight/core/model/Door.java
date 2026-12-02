package org.entos.fairlight.core.model;

/** What makes a body a door, a grille or a hatch. */
public final class Door {
    public boolean open;
    /** True if the door needs a key. The key's opens field must then hold the door's name. */
    public boolean locked;
    /**
     * Bolt on one side: the door can only be opened by someone standing on that side.
     * +1 means the side with the higher coordinate across the wall, -1 the lower, 0 no bolt.
     */
    public int boltSide;
    /** True if the door is worked only by a mechanism and cannot be opened by hand. */
    public boolean mechanical;
    /** True if the door can be seen through when closed (a grille). */
    public boolean grille;
    /** True if the door lies in the floor (a hatch). */
    public boolean hatch;

    public Door() { }
}
