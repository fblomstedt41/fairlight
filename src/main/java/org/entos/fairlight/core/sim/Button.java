package org.entos.fairlight.core.sim;

/** Spelets knappar. Tangentbordet översätts till dessa i app-lagret. */
public enum Button {
    UP, DOWN, LEFT, RIGHT, RUN, JUMP, ATTACK, USE, DROP, EAT, INVENTORY, PAUSE,
    SLOT1, SLOT2, SLOT3, SLOT4, SLOT5, CONFIRM;

    public int bit() { return 1 << ordinal(); }
}
