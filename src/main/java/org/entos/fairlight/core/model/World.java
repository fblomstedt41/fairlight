package org.entos.fairlight.core.model;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Hela världen: utrymmen, väggar och lådor. Alla samlingar är ordnade. */
public final class World {
    public final TreeMap<String, Space> spaces = new TreeMap<>();
    public final List<Wall> walls = new ArrayList<>();
    public final TreeMap<Integer, Body> bodies = new TreeMap<>();
    public final List<Trigger> triggers = new ArrayList<>();
    public final Inventory inventory = new Inventory(5);
    public int playerId = -1;
    public long tick;
    public String name = "";
    /** Namnet på den varelse vars död ger seger, eller null. */
    public String winBody;
    public boolean won;
    /** The clock and the weather. */
    public DaySettings day = DaySettings.DEFAULT;
    public WeatherSettings weather = WeatherSettings.CLEAR;

    private int nextId = 1;
    private List<Piece> statics;

    public int newId() { return nextId++; }

    public void setNextId(int id) { nextId = id; }

    public int peekNextId() { return nextId; }

    public Body add(Body b) {
        bodies.put(b.id, b);
        return b;
    }

    public Body player() { return bodies.get(playerId); }

    public Body byName(String name) {
        for (Body b : bodies.values()) if (name.equals(b.name)) return b;
        return null;
    }

    /** Fasta bitar: väggar minus öppningar, och golv minus hål. Räknas en gång. */
    public List<Piece> statics() {
        if (statics == null) statics = org.entos.fairlight.core.sim.WallGeometry.buildStatics(this);
        return statics;
    }

    public void invalidateStatics() { statics = null; }

    /** Utrymmet som innehåller punkten, lägst id först. Null om inget gör det. */
    public Space spaceAt(double x, double y, double z) {
        for (Space s : spaces.values()) if (s.contains(x, y, z, 0, 0)) return s;
        return null;
    }
}
