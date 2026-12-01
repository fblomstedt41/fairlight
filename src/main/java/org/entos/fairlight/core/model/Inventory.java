package org.entos.fairlight.core.model;

import java.util.ArrayList;
import java.util.List;

/** Det spelaren bär: fem platser, och en dagbok över lästa rullar. */
public final class Inventory {
    /** Id för buren sak per plats, eller -1. */
    public final int[] slots;
    public int selected;
    /** Texter från lästa rullar, i den ordning de hittades. */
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
