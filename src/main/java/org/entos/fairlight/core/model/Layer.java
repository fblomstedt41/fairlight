package org.entos.fairlight.core.model;

/** Hur en låda deltar i kollision. */
public enum Layer {
    /** Möbler, block, dörrar: hindrar allt. */
    SOLID,
    /** Småsaker: vilar på saker men hindrar ingen. */
    ITEM,
    /** Figurer: hindrar varandra och hindras av fasta saker. */
    ACTOR
}
