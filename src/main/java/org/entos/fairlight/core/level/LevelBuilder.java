package org.entos.fairlight.core.level;

import org.entos.fairlight.core.level.LevelDef.DoorDef;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.SpaceDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.core.level.LevelDef.WallDef;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.SpaceKind;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Writes a level in code. Spaces are laid out first, then autoWalls runs walls along every edge,
 * and after that doors and windows are opened in the wall between two named spaces.
 */
public final class LevelBuilder {
    public final LevelDef def;
    private static final double EPS = 1e-6;

    public LevelBuilder(String name, String title) {
        def = new LevelDef();
        def.name = name;
        def.title = title;
    }

    /** Works on an existing level. Used by the editor. */
    public LevelBuilder(LevelDef existing) { def = existing; }

    public SpaceDef space(String id, String name, SpaceKind kind, double minX, double minY, double maxX, double maxY,
                          double floorZ, double height, String floor) {
        SpaceDef s = new SpaceDef();
        s.id = id;
        s.name = name;
        s.kind = kind.name();
        s.minX = minX;
        s.minY = minY;
        s.maxX = maxX;
        s.maxY = maxY;
        s.floorZ = floorZ;
        s.height = height;
        s.floor = floor;
        def.spaces.add(s);
        return s;
    }

    private static boolean outdoors(SpaceDef s) { return SpaceKind.valueOf(s.kind).outdoors; }

    /** How high the wall around a space is, and what it is made of. */
    private static double wallHeight(SpaceDef s) {
        return switch (SpaceKind.valueOf(s.kind)) {
            case WALLWALK -> 2.0;
            case COURTYARD, FOREST -> 2.5;
            case FIELD -> 2.0;
            default -> s.height + Space.SLAB;
        };
    }

    private static String material(SpaceDef s) {
        return switch (SpaceKind.valueOf(s.kind)) {
            case FOREST -> "burnt".equals(s.floor) ? "burnttrees" : "treeline";
            case FIELD -> "haze";
            case WALLWALK -> "parapet";
            default -> "ashlar";
        };
    }

    private static boolean zOverlap(SpaceDef a, SpaceDef b) {
        return Math.min(a.floorZ + a.height, b.floorZ + b.height) - Math.max(a.floorZ, b.floorZ) > 0.5;
    }

    /** The neighbour of a on an edge, at position t along the edge. */
    private SpaceDef neighbour(SpaceDef a, boolean alongX, double at, boolean lowSide, double t) {
        for (SpaceDef b : def.spaces) {
            if (b == a || !zOverlap(a, b)) continue;
            double edge = alongX ? (lowSide ? b.maxY : b.minY) : (lowSide ? b.maxX : b.minX);
            if (Math.abs(edge - at) > EPS) continue;
            double lo = alongX ? b.minX : b.minY, hi = alongX ? b.maxX : b.maxY;
            if (t > lo + EPS && t < hi - EPS) return b;
        }
        return null;
    }

    /**
     * Runs walls along every edge. Each stretch with the same neighbour becomes a wall named
     * "A|B.k", or "A|.k" where there is no space beyond the edge.
     */
    public LevelBuilder autoWalls() {
        for (SpaceDef a : def.spaces) {
            edge(a, true, a.minY, true);
            edge(a, true, a.maxY, false);
            edge(a, false, a.minX, true);
            edge(a, false, a.maxX, false);
        }
        return this;
    }

    private void edge(SpaceDef a, boolean alongX, double at, boolean lowSide) {
        double lo = alongX ? a.minX : a.minY, hi = alongX ? a.maxX : a.maxY;
        TreeSet<Double> cuts = new TreeSet<>(List.of(lo, hi));
        for (SpaceDef b : def.spaces) {
            if (b == a) continue;
            double blo = alongX ? b.minX : b.minY, bhi = alongX ? b.maxX : b.maxY;
            if (blo > lo + EPS && blo < hi - EPS) cuts.add(blo);
            if (bhi > lo + EPS && bhi < hi - EPS) cuts.add(bhi);
        }
        List<Double> c = new ArrayList<>(cuts);
        int i = 0;
        while (i + 1 < c.size()) {
            SpaceDef n = neighbour(a, alongX, at, lowSide, (c.get(i) + c.get(i + 1)) / 2);
            int j = i + 1;
            while (j + 1 < c.size() && neighbour(a, alongX, at, lowSide, (c.get(j) + c.get(j + 1)) / 2) == n) j++;
            double from = c.get(i), to = c.get(j);
            i = j;
            if (n != null && n.id.compareTo(a.id) < 0) continue; // the wall is run from the neighbour's side
            WallDef w = new WallDef();
            w.alongX = alongX;
            w.at = at;
            w.from = from;
            w.to = to;
            if (n == null) {
                w.baseZ = a.floorZ;
                w.height = wallHeight(a);
                w.material = material(a);
            } else {
                // the wall stands on the higher of the two floors; below that the lower space has walls of its own
                w.baseZ = Math.max(a.floorZ, n.floorZ);
                double top = Math.max(a.floorZ + wallHeight(a), n.floorZ + wallHeight(n));
                if (outdoors(a) && outdoors(n)) top = Math.min(a.floorZ + wallHeight(a), n.floorZ + wallHeight(n));
                w.height = top - w.baseZ;
                w.material = outdoors(a) && !outdoors(n) ? material(n) : material(a);
            }
            String base = a.id + "|" + (n == null ? "" : n.id);
            int k = 1;
            while (def.wall(base + "." + k) != null) k++;
            w.id = base + "." + k;
            def.walls.add(w);
        }
    }

    /** The wall between two spaces that covers the stretch from..to. */
    public WallDef between(String a, String b, double from, double to) {
        for (WallDef w : def.walls) {
            String pair = w.id.substring(0, w.id.lastIndexOf('.'));
            if ((pair.equals(a + "|" + b) || pair.equals(b + "|" + a)) && w.from <= from + EPS && w.to >= to - EPS) return w;
        }
        throw new IllegalArgumentException("no wall between " + a + " and " + b + " covers " + from + ".." + to);
    }

    /** The outer wall on a space's edge (N, S, W or E) that covers the stretch. */
    public WallDef outer(String space, char side, double from, double to) {
        SpaceDef s = def.space(space);
        boolean alongX = side == 'N' || side == 'S';
        double at = switch (side) { case 'N' -> s.minY; case 'S' -> s.maxY; case 'W' -> s.minX; default -> s.maxX; };
        for (WallDef w : def.walls) {
            if (w.alongX == alongX && Math.abs(w.at - at) < EPS && w.from <= from + EPS && w.to >= to - EPS
                && w.id.startsWith(space + "|.")) return w;
        }
        throw new IllegalArgumentException("no outer wall " + side + " on " + space + " covers " + from + ".." + to);
    }

    public OpeningDef open(WallDef w, String kind, double from, double to, double z0, double z1) {
        OpeningDef o = new OpeningDef();
        o.kind = kind;
        o.from = from;
        o.to = to;
        o.z0 = z0;
        o.z1 = z1;
        w.openings.add(o);
        return o;
    }

    /** A doorway without a door, 1.5 high. */
    public OpeningDef doorway(String a, String b, double from, double to) {
        return open(between(a, b, from, to), "DOORWAY", from, to, 0, 1.5);
    }

    /** A fully open side between two spaces, for example between two parts of a forest. */
    public OpeningDef openSide(String a, String b, double from, double to) {
        WallDef w = between(a, b, from, to);
        return open(w, "OPEN_SIDE", from, to, 0, w.height);
    }

    public DoorDef door(String name, String a, String b, double from, double to) {
        OpeningDef o = open(between(a, b, from, to), "DOOR", from, to, 0, 1.5);
        o.door = new DoorDef();
        o.door.name = name;
        return o.door;
    }

    public OpeningDef window(WallDef w, double from, double to, double z0, double z1, boolean barred) {
        OpeningDef o = open(w, "WINDOW", from, to, z0, z1);
        o.barred = barred;
        return o;
    }

    public ThingDef thing(String kind, double x, double y, double z) {
        ThingDef t = new ThingDef();
        t.kind = kind;
        t.x = x;
        t.y = y;
        t.z = z;
        def.things.add(t);
        return t;
    }

    public ThingDef named(String name, String kind, double x, double y, double z) {
        ThingDef t = thing(kind, x, y, z);
        t.name = name;
        return t;
    }

    public ThingDef key(String label, String door, double x, double y, double z) {
        ThingDef t = named("key." + door, "key", x, y, z);
        t.label = label;
        t.opens = door;
        return t;
    }

    public ThingDef scroll(String name, String text, double x, double y, double z) {
        ThingDef t = named(name, "scroll", x, y, z);
        t.text = text;
        return t;
    }

    public ThingDef enemy(String name, String kind, double x, double y, double z, int faceX, int faceY) {
        ThingDef t = named(name, kind, x, y, z);
        t.faceX = faceX;
        t.faceY = faceY;
        return t;
    }

    public ThingDef box(String kind, double x, double y, double z, double sx, double sy, double sz) {
        ThingDef t = thing(kind, x, y, z);
        t.sx = sx;
        t.sy = sy;
        t.sz = sz;
        return t;
    }

    /** A stair of steps 0.25 high from (x, y) in the direction (dx, dy). */
    public void stairs(double x, double y, double z, int dx, int dy, int steps, double run, double width) {
        for (int i = 0; i < steps; i++) {
            double h = Space.SLAB * (i + 1);
            box("step", x + dx * run * (i + 0.5), y + dy * run * (i + 0.5), z, dx != 0 ? run : width,
                dy != 0 ? run : width, h);
        }
    }

    public void hatch(String name, String space, double minX, double minY, double maxX, double maxY) {
        LevelDef.HatchDef h = new LevelDef.HatchDef();
        h.name = name;
        h.space = space;
        h.minX = minX;
        h.minY = minY;
        h.maxX = maxX;
        h.maxY = maxY;
        def.hatches.add(h);
    }

    public void trigger(String name, String type, double x, double y, double z, double needKg, String door) {
        LevelDef.TriggerDef t = new LevelDef.TriggerDef();
        t.name = name;
        t.type = type;
        t.x = x;
        t.y = y;
        t.z = z;
        t.needKg = needKg;
        t.door = door;
        def.triggers.add(t);
    }
}
