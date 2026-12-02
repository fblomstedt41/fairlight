package org.entos.fairlight.editor;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.level.LevelBuilder;
import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.SpaceDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.core.level.LevelDef.WallDef;
import org.entos.fairlight.core.level.LevelValidator;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.io.LevelIO;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The editor's state and every change that can be made to a level. There is no window here:
 * every change is a call, so the tests can build a level the same way the mouse does.
 * Walls are rebuilt automatically when spaces change, and openings that still fit come along.
 */
public final class EditorState {
    public enum Tool { SELECT, SPACE, STAIRS, OPENING, THING, TRIGGER }

    public LevelDef def;
    public String spaceId;
    public Tool tool = Tool.SELECT;
    /** What the tools place. */
    public String thingKind = "crate";
    public String spaceKind = "ROOM";
    public String openingKind = "DOORWAY";
    public String triggerType = "PLATE";
    /** What is selected: a ThingDef, OpeningDef, SpaceDef or TriggerDef. Null if nothing. */
    public Object selected;
    public World world;
    public LevelValidator.Report report;
    public final Map<Integer, ThingDef> bodyIndex = new HashMap<>();
    public String status = "";
    /** The hour of day the editor shows. */
    public double previewHour = 13;
    private final Deque<String> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private int counter = 1;

    public EditorState(LevelDef def) { load(def); }

    public static LevelDef emptyLevel(String name) {
        LevelBuilder b = new LevelBuilder(name, name);
        b.space("A", "First room", SpaceKind.ROOM, 0, 0, 6, 6, 0, 2.25, "flagstone");
        b.autoWalls();
        b.thing("player", 3, 3, 0);
        return b.def;
    }

    public void load(LevelDef level) {
        def = level;
        undo.clear();
        redo.clear();
        selected = null;
        spaceId = def.spaces.isEmpty() ? null : def.spaces.get(0).id;
        if (def.player() != null) {
            for (SpaceDef s : def.spaces) if (inside(s, def.player().x, def.player().y, def.player().z)) spaceId = s.id;
        }
        rebuild();
    }

    // ---- undo -------------------------------------------------------------

    /** Called before every change. */
    private void remember() {
        undo.push(LevelIO.write(def));
        if (undo.size() > 200) undo.removeLast();
        redo.clear();
    }

    public boolean undo() { return swap(undo, redo); }

    public boolean redo() { return swap(redo, undo); }

    private boolean swap(Deque<String> from, Deque<String> to) {
        if (from.isEmpty()) return false;
        to.push(LevelIO.write(def));
        def = LevelIO.parse(from.pop());
        selected = null;
        if (def.space(spaceId) == null) spaceId = def.spaces.isEmpty() ? null : def.spaces.get(0).id;
        rebuild();
        return true;
    }

    public int undoDepth() { return undo.size(); }

    // ---- structure --------------------------------------------------------

    /** Builds the world anew and checks the level. */
    public void rebuild() {
        bodyIndex.clear();
        try {
            world = WorldFactory.build(def, new Rules(), bodyIndex);
        } catch (RuntimeException e) {
            world = null;
            status = "The level cannot be built: " + e.getMessage();
        }
        report = LevelValidator.check(def);
    }

    /** Rebuilds every wall along the spaces' edges. Openings that fit in a new wall come along. */
    private int rewall() {
        record Old(boolean alongX, double at, OpeningDef o) { }
        List<Old> old = new ArrayList<>();
        for (WallDef w : def.walls) for (OpeningDef o : w.openings) old.add(new Old(w.alongX, w.at, o));
        def.walls.clear();
        new LevelBuilder(def).autoWalls();
        int lost = 0;
        for (Old x : old) {
            WallDef target = null;
            for (WallDef w : def.walls) {
                if (w.alongX == x.alongX && Math.abs(w.at - x.at) < 1e-6 && w.from <= x.o.from + 1e-6 && w.to >= x.o.to - 1e-6
                    && x.o.z1 <= w.height + 1e-6) target = w;
            }
            if (target != null) target.openings.add(x.o);
            else lost++;
        }
        return lost;
    }

    private static boolean inside(SpaceDef s, double x, double y, double z) {
        return x >= s.minX && x <= s.maxX && y >= s.minY && y <= s.maxY && z >= s.floorZ - 0.3 && z < s.floorZ + s.height;
    }

    public SpaceDef space() { return spaceId == null ? null : def.space(spaceId); }

    public static double snap(double v, double step) { return Math.round(v / step) * step; }

    private String fresh(String prefix, java.util.function.Predicate<String> taken) {
        while (true) {
            String n = prefix + counter++;
            if (!taken.test(n)) return n;
        }
    }

    // ---- spaces -----------------------------------------------------------

    public static String defaultFloor(SpaceKind k) {
        return switch (k) {
            case FOREST -> "grass";
            case FIELD -> "ash";
            case COURTYARD -> "cobble";
            case LOW -> "earth";
            case HALL, TOWER, TOWER_TALL -> "plank";
            default -> "flagstone";
        };
    }

    public static double defaultHeight(SpaceKind k) {
        return k.outdoors ? 6 : k == SpaceKind.LOW ? 1.25 : k == SpaceKind.TOWER_TALL ? 4 : 2.25;
    }

    /** Adds a space. Null if it would overlap another or is too small. */
    public SpaceDef addSpace(double x0, double y0, double x1, double y1, double floorZ) {
        double minX = Math.min(x0, x1), minY = Math.min(y0, y1), maxX = Math.max(x0, x1), maxY = Math.max(y0, y1);
        if (maxX - minX < 2 || maxY - minY < 2) {
            status = "A space must be at least 2 by 2 squares";
            return null;
        }
        SpaceKind kind = SpaceKind.valueOf(spaceKind);
        double height = defaultHeight(kind);
        for (SpaceDef o : def.spaces) {
            boolean xy = minX < o.maxX - 1e-6 && o.minX < maxX - 1e-6 && minY < o.maxY - 1e-6 && o.minY < maxY - 1e-6;
            boolean z = floorZ - 0.25 < o.floorZ + o.height - 1e-6 && o.floorZ - 0.25 < floorZ + height - 1e-6;
            if (xy && z) {
                status = "The space would overlap " + o.name;
                return null;
            }
        }
        remember();
        SpaceDef s = new LevelBuilder(def).space(fresh("U", id -> def.space(id) != null), "New space", kind, minX, minY, maxX,
            maxY, floorZ, height, defaultFloor(kind));
        int lost = rewall();
        spaceId = s.id;
        selected = s;
        status = "Space " + s.id + " added" + (lost > 0 ? ", " + lost + " openings were lost" : "");
        rebuild();
        return s;
    }

    public void deleteSpace(String id) {
        SpaceDef s = def.space(id);
        if (s == null || def.spaces.size() <= 1) {
            status = "The level must have at least one space";
            return;
        }
        remember();
        def.things.removeIf(t -> !"player".equals(t.kind) && inside(s, t.x, t.y, t.z));
        def.hatches.removeIf(h -> id.equals(h.space));
        def.spaces.remove(s);
        rewall();
        if (id.equals(spaceId)) spaceId = def.spaces.get(0).id;
        selected = null;
        status = "Space " + id + " removed";
        rebuild();
    }

    /** Changes a space's properties. Size and height rebuild the walls. */
    public void editSpace(SpaceDef s, String name, String kind, String floor, double floorZ, double height) {
        remember();
        s.name = name;
        s.kind = kind;
        s.floor = floor;
        s.floorZ = floorZ;
        s.height = height;
        rewall();
        rebuild();
    }

    // ---- floors and stairs ------------------------------------------------

    /** Adds a new floor on top of the current space, with the same floor area. */
    public SpaceDef addFloorAbove() {
        SpaceDef s = space();
        if (s == null) return null;
        if (SpaceKind.valueOf(s.kind).outdoors) {
            status = "A space without a roof cannot have a floor above";
            return null;
        }
        double floorZ = s.floorZ + s.height + org.entos.fairlight.core.model.Space.SLAB;
        String keep = spaceKind;
        spaceKind = "TOWER";
        SpaceDef up = addSpace(s.minX, s.minY, s.maxX, s.maxY, floorZ);
        spaceKind = keep;
        if (up != null) {
            up.name = s.name + ", upper floor";
            status = "New floor " + up.id + " above " + s.id + ". Build stairs up to it from " + s.id;
        }
        return up;
    }

    /** The nearest space above the current one that covers the point, or null. */
    private SpaceDef above(SpaceDef s, double x, double y) {
        SpaceDef best = null;
        for (SpaceDef o : def.spaces) {
            if (o.floorZ <= s.floorZ + 0.5 || x < o.minX || x > o.maxX || y < o.minY || y > o.maxY) continue;
            if (best == null || o.floorZ < best.floorZ) best = o;
        }
        return best;
    }

    /**
     * Builds a stair up to the floor above, from the point where the mouse was pressed, in the direction
     * it was dragged. Each step is 0.25 high and 0.4 long. Where the head would otherwise hit the ceiling,
     * the floor above gets a hole.
     */
    public boolean addStairs(double x0, double y0, double x1, double y1) {
        SpaceDef s = space();
        if (s == null) return false;
        double dxRaw = x1 - x0, dyRaw = y1 - y0;
        if (Math.hypot(dxRaw, dyRaw) < 0.5) {
            status = "Drag in the direction the stairs should rise";
            return false;
        }
        int dx = Math.abs(dxRaw) >= Math.abs(dyRaw) ? (int) Math.signum(dxRaw) : 0;
        int dy = dx == 0 ? (int) Math.signum(dyRaw) : 0;
        double run = 0.4, width = 1.0, inner = org.entos.fairlight.core.model.Wall.T / 2;
        double sx = snap(x0, 0.125), sy = snap(y0, 0.125);
        // across the stair: keep it within the walls
        if (dx != 0) sy = Math.max(s.minY + inner + width / 2, Math.min(s.maxY - inner - width / 2, sy));
        else sx = Math.max(s.minX + inner + width / 2, Math.min(s.maxX - inner - width / 2, sx));
        SpaceDef up = above(s, sx + dx * 1.0, sy + dy * 1.0);
        if (up == null) {
            status = "There is no floor above. Add one with New floor above";
            return false;
        }
        double rise = up.floorZ - s.floorZ;
        int steps = (int) Math.round(rise / org.entos.fairlight.core.model.Space.SLAB);
        double len = steps * run;
        double ex = sx + dx * len, ey = sy + dy * len;
        if (ex < s.minX + inner - 1e-6 || ex > s.maxX - inner + 1e-6 || ey < s.minY + inner - 1e-6 || ey > s.maxY - inner + 1e-6) {
            status = "The stairs need " + steps + " steps, " + String.format(java.util.Locale.ROOT, "%.1f", len) + " squares, and do not fit";
            return false;
        }
        if (ex < up.minX || ex > up.maxX || ey < up.minY || ey > up.maxY) {
            status = "The stairs end outside the floor above";
            return false;
        }
        remember();
        new LevelBuilder(def).stairs(sx, sy, s.floorZ, dx, dy, steps, run, width);
        // a hole where the head would otherwise hit: from the step whose top is 1.75 below the floor above, to the end of the stair
        int first = 0;
        while (first < steps && (first + 1) * org.entos.fairlight.core.model.Space.SLAB <= rise - 1.75) first++;
        double a = first * run, b = len;
        double hx0 = dx != 0 ? sx + dx * a : sx - width / 2, hx1 = dx != 0 ? sx + dx * b : sx + width / 2;
        double hy0 = dy != 0 ? sy + dy * a : sy - width / 2, hy1 = dy != 0 ? sy + dy * b : sy + width / 2;
        up.holes.add(new double[] { Math.min(hx0, hx1), Math.min(hy0, hy1), Math.max(hx0, hx1), Math.max(hy0, hy1) });
        selected = null;
        status = "Stairs with " + steps + " steps up to " + up.id + ". Undo removes them";
        rebuild();
        return true;
    }

    /** Removes the latest hole made in the current space's floor. */
    public void removeHole() {
        SpaceDef s = space();
        if (s == null || s.holes.isEmpty()) return;
        remember();
        s.holes.remove(s.holes.size() - 1);
        status = "Floor hole removed";
        rebuild();
    }

    // ---- things -----------------------------------------------------------

    /** The height to put a thing at a point: the floor, or the top of whatever stands there. */
    public double restingZ(double x, double y) {
        SpaceDef s = space();
        double z = s == null ? 0 : s.floorZ;
        if (world == null || s == null) return z;
        for (Body b : world.bodies.values()) {
            if (!b.present() || b.actor != null || b.layer == org.entos.fairlight.core.model.Layer.ITEM || b.door != null) continue;
            if (x > b.x - b.sx / 2 && x < b.x + b.sx / 2 && y > b.y - b.sy / 2 && y < b.y + b.sy / 2
                && b.z >= s.floorZ - 0.01 && b.top() <= s.floorZ + s.height) z = Math.max(z, b.top());
        }
        return z;
    }

    public ThingDef placeThing(double x, double y) {
        if (space() == null) return null;
        x = snap(x, 0.25);
        y = snap(y, 0.25);
        remember();
        ThingDef t;
        if ("player".equals(thingKind)) {
            t = def.player();
            if (t == null) t = new LevelBuilder(def).thing("player", x, y, space().floorZ);
            t.x = x;
            t.y = y;
            t.z = space().floorZ;
        } else {
            double z = restingZ(x, y);
            t = new LevelBuilder(def).thing(thingKind, x, y, z);
            boolean enemy = Catalog.enemy(thingKind) != null || "dragon".equals(thingKind);
            Catalog.Archetype a = Catalog.thing(thingKind);
            if (enemy) {
                t.name = fresh(thingKind + ".", n -> def.thing(n) != null);
                t.faceY = 1;
            } else if (a != null && a.item() == org.entos.fairlight.core.model.Item.Type.KEY) {
                t.name = fresh("key.", n -> def.thing(n) != null);
                t.label = "Key";
            } else if (a != null && a.item() == org.entos.fairlight.core.model.Item.Type.SCROLL) {
                t.name = fresh("scroll.", n -> def.thing(n) != null);
                t.text = "No text yet.";
            }
        }
        selected = t;
        status = Catalog.label(t.kind) + " placed";
        rebuild();
        return t;
    }

    public void moveThing(ThingDef t, double x, double y) {
        remember();
        t.x = snap(x, 0.25);
        t.y = snap(y, 0.25);
        ThingDef keep = t;
        selected = null;
        rebuildWithout(keep);
        t.z = restingZ(t.x, t.y);
        selected = t;
        rebuild();
    }

    /** Builds the world without a given thing, so it does not count as its own support. */
    private void rebuildWithout(ThingDef t) {
        int i = def.things.indexOf(t);
        def.things.remove(t);
        rebuild();
        def.things.add(i, t);
    }

    public void deleteSelected() {
        if (selected == null) return;
        remember();
        if (selected instanceof ThingDef t) {
            if ("player".equals(t.kind)) {
                undo.pop();
                status = "The start position can only be moved";
                return;
            }
            def.things.remove(t);
        } else if (selected instanceof OpeningDef o) {
            for (WallDef w : def.walls) w.openings.remove(o);
        } else if (selected instanceof LevelDef.TriggerDef t) {
            def.triggers.remove(t);
        } else if (selected instanceof SpaceDef s) {
            undo.pop();
            deleteSpace(s.id);
            return;
        }
        selected = null;
        status = "Removed";
        rebuild();
    }

    /** Changes the selected thing's properties. Empty texts count as no value. */
    public void editThing(ThingDef t, String name, String label, String text, String opens, String carriedBy, boolean turned) {
        remember();
        t.name = blank(name);
        t.label = blank(label);
        t.text = blank(text);
        t.opens = blank(opens);
        t.carriedBy = blank(carriedBy);
        t.turned = turned;
        rebuild();
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    // ---- openings ---------------------------------------------------------

    /** The wall on the current space's edge nearest to a point, within 0.75 squares. */
    public WallDef wallNear(double x, double y) {
        SpaceDef s = space();
        if (s == null) return null;
        WallDef best = null;
        double bd = 0.75;
        for (WallDef w : def.walls) {
            double e1 = w.alongX ? s.minY : s.minX, e2 = w.alongX ? s.maxY : s.maxX;
            if (Math.abs(w.at - e1) > 1e-6 && Math.abs(w.at - e2) > 1e-6) continue;
            if (w.baseZ > s.floorZ + 1e-6 || w.baseZ + w.height <= s.floorZ) continue;
            double along = w.alongX ? x : y, across = w.alongX ? y : x;
            if (along < w.from || along > w.to) continue;
            double d = Math.abs(across - w.at);
            if (d < bd) {
                bd = d;
                best = w;
            }
        }
        return best;
    }

    public OpeningDef openingNear(double x, double y) {
        WallDef w = wallNear(x, y);
        if (w == null) return null;
        double along = w.alongX ? x : y;
        for (OpeningDef o : w.openings) if (along >= o.from && along <= o.to) return o;
        return null;
    }

    /** Puts an opening in the wall nearest the point. Null if there is no room. */
    public OpeningDef addOpening(double x, double y) {
        WallDef w = wallNear(x, y);
        if (w == null) {
            status = "Click closer to a wall";
            return null;
        }
        double width = "OPEN_SIDE".equals(openingKind) ? 2.0 : 1.0;
        double c = snap((w.alongX ? x : y), 0.5);
        double from = c - width / 2, to = c + width / 2;
        if (from < w.from + 0.25 || to > w.to - 0.25) {
            status = "The opening does not fit in the wall";
            return null;
        }
        for (OpeningDef o : w.openings) {
            if (from < o.to + 0.25 && o.from < to + 0.25) {
                status = "There is already an opening there";
                return null;
            }
        }
        remember();
        OpeningDef o = new OpeningDef();
        o.from = from;
        o.to = to;
        switch (openingKind) {
            case "WINDOW" -> {
                o.kind = "WINDOW";
                o.z0 = 0.75;
                o.z1 = Math.min(1.75, w.height);
                o.barred = true;
            }
            case "OPEN_SIDE" -> {
                o.kind = "OPEN_SIDE";
                o.z1 = w.height;
            }
            case "DOOR", "LOCKED" -> {
                o.kind = "DOOR";
                o.z1 = Math.min(1.5, w.height);
                o.door = new LevelDef.DoorDef();
                o.door.name = fresh("door", this::doorTaken);
                o.door.locked = "LOCKED".equals(openingKind);
            }
            default -> {
                o.kind = "DOORWAY";
                o.z1 = Math.min(1.5, w.height);
            }
        }
        w.openings.add(o);
        selected = o;
        status = "Opening placed" + (o.door != null ? ", the door is called " + o.door.name : "");
        rebuild();
        return o;
    }

    private boolean doorTaken(String name) {
        for (WallDef w : def.walls) for (OpeningDef o : w.openings) if (o.door != null && name.equals(o.door.name)) return true;
        for (LevelDef.HatchDef h : def.hatches) if (name.equals(h.name)) return true;
        return false;
    }

    public List<String> doorNames() {
        List<String> out = new ArrayList<>();
        for (WallDef w : def.walls) for (OpeningDef o : w.openings) if (o.door != null) out.add(o.door.name);
        for (LevelDef.HatchDef h : def.hatches) out.add(h.name);
        return out;
    }

    public void editDoor(OpeningDef o, String name, boolean locked, boolean mechanical, boolean grille, int boltSide) {
        if (o.door == null) return;
        remember();
        String old = o.door.name;
        o.door.name = blank(name) == null ? old : name.trim();
        o.door.locked = locked;
        o.door.mechanical = mechanical;
        o.door.grille = grille;
        o.door.boltSide = boltSide;
        // whatever pointed to the old name follows along
        for (ThingDef t : def.things) if (old.equals(t.opens)) t.opens = o.door.name;
        for (LevelDef.TriggerDef t : def.triggers) if (old.equals(t.door)) t.door = o.door.name;
        rebuild();
    }

    // ---- mechanisms and goal ---------------------------------------------

    public LevelDef.TriggerDef addTrigger(double x, double y, String door) {
        if (space() == null) return null;
        remember();
        new LevelBuilder(def).trigger(fresh("mech", n -> def.triggers.stream().anyMatch(t -> n.equals(t.name))), triggerType,
            snap(x, 0.5), snap(y, 0.5), space().floorZ, "BASKET".equals(triggerType) ? 15 : 40, door);
        LevelDef.TriggerDef t = def.triggers.get(def.triggers.size() - 1);
        selected = t;
        status = "Mechanism placed";
        rebuild();
        return t;
    }

    public void editTrigger(LevelDef.TriggerDef t, String door, double needKg) {
        remember();
        t.door = door;
        t.needKg = needKg;
        rebuild();
    }

    /** Sets the clock and the weather of the map. */
    public void editDayAndWeather(double startHour, double realMinutesPerDay, Double fixedHour, double rain, double cloud) {
        remember();
        def.day.startHour = ((startHour % 24) + 24) % 24;
        def.day.realMinutesPerDay = Math.max(1, realMinutesPerDay);
        def.day.fixedHour = fixedHour;
        def.weather.rain = Math.max(0, Math.min(1, rain));
        def.weather.cloud = Math.max(0, Math.min(1, cloud));
        rebuild();
    }

    /** Sets the atmosphere of a space: "mist", "ash", "embers", "dust" or null. */
    public void setAmbience(SpaceDef s, String ambience) {
        remember();
        s.ambience = ambience == null || ambience.isBlank() || "none".equals(ambience) ? null : ambience;
        rebuild();
    }

    public void setWin(String name) {
        remember();
        def.winBody = blank(name);
        rebuild();
    }

    /** A playable world from the level as it is now, for play-testing. */
    public World playWorld() { return WorldFactory.build(LevelIO.parse(LevelIO.write(def))); }

    /** True if the level has no errors in its structure and so can be play-tested and saved. */
    public boolean playable() {
        if (world == null) return false;
        for (String e : report.errors()) if (!e.contains("cannot be reached") && !e.contains("can never be opened")) return false;
        return true;
    }
}
