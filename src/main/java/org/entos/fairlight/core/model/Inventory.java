package org.entos.fairlight.core.model;

import java.util.ArrayList;
import java.util.List;

/** What the player carries: five slots, and a journal of scrolls read. */
public final class Inventory {
    /** Id of the thing carried in each slot, or -1. */
    public final int[] slots;
    public int selected;
    /** Texts from scrolls read, in the order they were found. */
    public final List<String> journal = new ArrayList<>();
    public boolean hasSword;

    public Inventory(int size) {
        slots = new int[size];
        java.util.Arrays.fill(slots, -1);
    }

    public int firstFree() {
        for (int i = 0; i < slots.length; i++) if (slots[i] < 0) return i;
        return -1;
    }

    public double carriedKg(World w) {
        double sum = 0;
        for (int id : slots) if (id >= 0) sum += w.bodies.get(id).massKg;
        return sum;
    }
}
