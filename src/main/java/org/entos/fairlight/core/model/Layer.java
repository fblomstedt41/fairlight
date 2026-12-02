package org.entos.fairlight.core.model;

/** How a body takes part in collision. */
public enum Layer {
    /** Furniture, blocks, doors: block everything. */
    SOLID,
    /** Small things: rest on things but block nothing. */
    ITEM,
    /** Figures: block each other and are blocked by solid things. */
    ACTOR
}
