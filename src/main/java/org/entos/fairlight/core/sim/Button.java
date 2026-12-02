package org.entos.fairlight.core.sim;

/** The game's buttons. The keyboard is translated to these in the app layer. */
public enum Button {
    UP, DOWN, LEFT, RIGHT, RUN, JUMP, ATTACK, USE, DROP, EAT, INVENTORY, PAUSE,
    SLOT1, SLOT2, SLOT3, SLOT4, SLOT5, CONFIRM;

    public int bit() { return 1 << ordinal(); }
}
