package org.entos.fairlight.scene;

import java.util.ArrayList;
import java.util.List;

/** Allt som ska ritas för ett utrymme, i rätt ordning. Ren data utan grafikbibliotek. */
public final class Scene {
    /** En skymt av grannutrymmet genom en öppning i en bakre vägg. */
    public static final class Glimpse {
        /** Hålets fyrhörning på väggens fram- och baksida, som {x, y, z} per hörn. */
        public double[][] front, back;
        public String spaceId;
        public final List<DrawItem> floors = new ArrayList<>();
        public final List<DrawItem> items = new ArrayList<>();
    }

    public String spaceId;
    public boolean outdoors;
    public final List<Glimpse> glimpses = new ArrayList<>();
    public final List<DrawItem> floors = new ArrayList<>();
    /** Sorterade bakifrån och framåt. */
    public final List<DrawItem> items = new ArrayList<>();
    /** Antal ringar i djupordningen som inte gick att lösa. Ska vara noll. */
    public int unresolvedCycles;
}
