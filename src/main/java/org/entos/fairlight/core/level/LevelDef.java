package org.entos.fairlight.core.level;

import java.util.ArrayList;
import java.util.List;

/**
 * A level as a plain description. This is what is saved in the level file and what the editor changes.
 * WorldFactory builds a playable world from it.
 */
public final class LevelDef {
    public static final int VERSION = 2;

    public String format = "askvinge-level";
    public int version = VERSION;
    public String name = "";
    public String title = "";
    /** The name of the creature whose death wins the game. */
    public String winBody;
    /** The clock (since version 2). */
    public DayDef day = new DayDef();
    /** The weather outdoors (since version 2). */
    public WeatherDef weather = new WeatherDef();
    public List<SpaceDef> spaces = new ArrayList<>();
    public List<WallDef> walls = new ArrayList<>();
    public List<HatchDef> hatches = new ArrayList<>();
    public List<ThingDef> things = new ArrayList<>();
    public List<TriggerDef> triggers = new ArrayList<>();

    public static final class DayDef {
        public double startHour = 15;
        public double realMinutesPerDay = 72;
        /** A fixed hour, or null for a running clock. */
        public Double fixedHour;
    }

    public static final class WeatherDef {
        public long seed = 7;
        public double rain = 0.3;
        public double cloud = 0.4;
    }

    public static final class SpaceDef {
        public String id, name, kind;
        /** "mist", "ash", "embers", "dust" or null (since version 2). */
        public String ambience;
        public double minX, minY, maxX, maxY, floorZ, height;
        public String floor;
        /** Holes in the floor for stairs: {minX, minY, maxX, maxY}. */
        public List<double[]> holes = new ArrayList<>();
    }

    public static final class WallDef {
        public String id;
        public boolean alongX;
        public double at, from, to, baseZ, height;
        public String material;
        public List<OpeningDef> openings = new ArrayList<>();
    }

    public static final class OpeningDef {
        /** DOORWAY, DOOR, WINDOW or OPEN_SIDE. */
        public String kind;
        public double from, to;
        /** Height above the foot of the wall. */
        public double z0, z1;
        public boolean barred;
        public boolean seeThrough = true;
        public DoorDef door;
    }

    public static final class DoorDef {
        public String name;
        public boolean locked, mechanical, grille;
        /** +1 or -1 for the side the bolt is on, 0 if there is no bolt. */
        public int boltSide;
    }

    public static final class HatchDef {
        public String name, space;
        public double minX, minY, maxX, maxY;
    }

    public static final class ThingDef {
        public String kind;
        public String name;
        public double x, y, z;
        public boolean turned;
        public String label, text, opens;
        /** The name of the enemy that carries the thing. */
        public String carriedBy;
        public double[] patrol;
        public int faceX, faceY;
        /** Own size. Zero means the catalogue's size. */
        public double sx, sy, sz;
    }

    public static final class TriggerDef {
        public String name;
        /** PLATE or BASKET. */
        public String type;
        public double x, y, z, needKg;
        public String door;
    }

    public SpaceDef space(String id) {
        for (SpaceDef s : spaces) if (s.id.equals(id)) return s;
        return null;
    }

    public WallDef wall(String id) {
        for (WallDef w : walls) if (w.id.equals(id)) return w;
        return null;
    }

    public ThingDef thing(String name) {
        for (ThingDef t : things) if (name.equals(t.name)) return t;
        return null;
    }

    public ThingDef player() {
        for (ThingDef t : things) if ("player".equals(t.kind)) return t;
        return null;
    }
}
