package org.entos.fairlight.core.level;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.SpaceDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.core.level.LevelDef.TriggerDef;
import org.entos.fairlight.core.level.LevelDef.WallDef;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.Wall;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.Invariants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Granskar en karta. Fel i uppbyggnaden gör kartan ospelbar. Därefter prövas om varje utrymme,
 * varje nyckel och målet går att nå, med hänsyn till lås, reglar och mekanismer.
 */
public final class LevelValidator {
    private static final double EPS = 1e-6;

    public record Report(List<String> errors, List<String> warnings, Set<String> reachable) {
        public boolean ok() { return errors.isEmpty(); }
    }

    private LevelValidator() { }

    public static Report check(LevelDef def) {
        List<String> err = new ArrayList<>(), warn = new ArrayList<>();
        Set<String> reach = new TreeSet<>();
        structure(def, err, warn);
        if (!err.isEmpty()) return new Report(err, warn, reach);
        World world;
        try {
            world = WorldFactory.build(def);
        } catch (RuntimeException e) {
            err.add("kartan går inte att bygga: " + e.getMessage());
            return new Report(err, warn, reach);
        }
        for (String s : Invariants.check(world, new Rules())) err.add("startläget: " + s);
        for (Body b : world.bodies.values()) {
            if (!b.present()) continue;
            if (world.spaceAt(b.x, b.y, b.z + 0.01) == null && b.door == null) {
                err.add(label(b) + " ligger utanför alla utrymmen vid " + b.x + ", " + b.y + ", " + b.z);
            } else if (!b.fixed && !b.grounded) {
                warn.add(label(b) + " svävar vid " + b.x + ", " + b.y + ", " + b.z);
            }
        }
        closedEdges(def, world, err);
        reachability(def, world, err, warn, reach);
        return new Report(err, warn, reach);
    }

    private static String label(Body b) { return b.kind + (b.name != null ? " (" + b.name + ")" : " #" + b.id); }

    private static void structure(LevelDef def, List<String> err, List<String> warn) {
        if (def.version > LevelDef.VERSION) err.add("kartan är gjord för en nyare version: " + def.version);
        Set<String> ids = new HashSet<>();
        for (SpaceDef s : def.spaces) {
            if (s.id == null || !ids.add("s:" + s.id)) err.add("utrymmets id saknas eller är upptaget: " + s.id);
            try {
                SpaceKind.valueOf(s.kind);
            } catch (RuntimeException e) {
                err.add("okänd typ av utrymme i " + s.id + ": " + s.kind);
            }
            if (s.maxX - s.minX < 1 || s.maxY - s.minY < 1 || s.height < 1) err.add("utrymmet " + s.id + " är för litet");
        }
        for (int i = 0; i < def.spaces.size(); i++) {
            for (int j = i + 1; j < def.spaces.size(); j++) {
                SpaceDef a = def.spaces.get(i), b = def.spaces.get(j);
                boolean xy = a.minX < b.maxX - EPS && b.minX < a.maxX - EPS && a.minY < b.maxY - EPS && b.minY < a.maxY - EPS;
                boolean z = a.floorZ - Space.SLAB < b.floorZ + b.height - EPS && b.floorZ - Space.SLAB < a.floorZ + a.height - EPS;
                if (xy && z) err.add("utrymmena " + a.id + " och " + b.id + " överlappar");
            }
        }
        Set<String> doors = new HashSet<>();
        for (WallDef w : def.walls) {
            if (w.id == null || !ids.add("w:" + w.id)) err.add("väggens id saknas eller är upptaget: " + w.id);
            if (w.to - w.from < EPS || w.height < EPS) err.add("väggen " + w.id + " saknar utsträckning");
            boolean onEdge = false;
            for (SpaceDef s : def.spaces) {
                double lo = w.alongX ? s.minX : s.minY, hi = w.alongX ? s.maxX : s.maxY;
                double e1 = w.alongX ? s.minY : s.minX, e2 = w.alongX ? s.maxY : s.maxX;
                if ((Math.abs(w.at - e1) < EPS || Math.abs(w.at - e2) < EPS) && w.from < hi - EPS && w.to > lo + EPS) onEdge = true;
            }
            if (!onEdge) err.add("väggen " + w.id + " ligger inte på någon kant");
            List<OpeningDef> ops = new ArrayList<>(w.openings);
            ops.sort((a, b) -> Double.compare(a.from, b.from));
            double last = w.from;
            for (OpeningDef o : ops) {
                if (o.from < last - EPS || o.to > w.to + EPS || o.to - o.from < EPS) {
                    err.add("öppning i " + w.id + " ligger utanför väggen eller över en annan: " + o.from + ".." + o.to);
                }
                if (o.z0 < -EPS || o.z1 > w.height + EPS || o.z1 - o.z0 < EPS) err.add("öppning i " + w.id + " har fel höjd");
                if (o.door != null && (o.door.name == null || !doors.add(o.door.name))) {
                    err.add("dörrens namn saknas eller är upptaget i " + w.id + ": " + (o.door == null ? null : o.door.name));
                }
                last = o.to;
            }
        }
        for (LevelDef.HatchDef h : def.hatches) {
            if (h.name == null || !doors.add(h.name)) err.add("luckans namn saknas eller är upptaget: " + h.name);
            if (def.space(h.space) == null) err.add("luckan " + h.name + " ligger i okänt utrymme " + h.space);
        }
        int players = 0;
        Set<String> names = new HashSet<>();
        for (ThingDef t : def.things) {
            if ("player".equals(t.kind)) players++;
            boolean custom = t.sx > 0 && t.sy > 0 && t.sz > 0;
            if (!"player".equals(t.kind) && !"dragon".equals(t.kind) && Catalog.thing(t.kind) == null
                && Catalog.enemy(t.kind) == null && !custom) err.add("okänd sak: " + t.kind);
            if (t.name != null && !names.add(t.name)) err.add("namnet " + t.name + " används av flera saker");
        }
        if (players != 1) err.add("kartan ska ha exakt en startplats, har " + players);
        for (ThingDef t : def.things) {
            if (t.opens != null && !doors.contains(t.opens)) err.add("nyckeln " + t.name + " öppnar en dörr som inte finns: " + t.opens);
            if (t.carriedBy != null && !names.contains(t.carriedBy)) err.add(t.kind + " bärs av någon som inte finns: " + t.carriedBy);
        }
        for (TriggerDef t : def.triggers) {
            if (!doors.contains(t.door)) err.add("mekanismen " + t.name + " styr en dörr som inte finns: " + t.door);
        }
        if (def.winBody != null && !names.contains(def.winBody)) err.add("målet " + def.winBody + " finns inte på kartan");
        if (def.winBody == null) warn.add("kartan saknar mål");
    }

    /** Varje kant ska vara stängd av en vägg eller leda till ett grannutrymme. */
    private static void closedEdges(LevelDef def, World world, List<String> err) {
        for (Space s : world.spaces.values()) {
            for (int side = 0; side < 4; side++) {
                boolean alongX = side < 2;
                double at = side == 0 ? s.minY : side == 1 ? s.maxY : side == 2 ? s.minX : s.maxX;
                double out = side == 0 || side == 2 ? -0.3 : 0.3;
                double lo = alongX ? s.minX : s.minY, hi = alongX ? s.maxX : s.maxY;
                for (double t = lo + 0.125; t < hi; t += 0.25) {
                    boolean wall = false;
                    for (Wall w : world.walls) {
                        if (w.alongX == alongX && Math.abs(w.at - at) < EPS && w.from <= t && w.to >= t
                            && w.baseZ <= s.floorZ + EPS && w.topZ() > s.floorZ + 0.1) { wall = true; break; }
                    }
                    if (wall) continue;
                    double x = alongX ? t : at + out, y = alongX ? at + out : t;
                    if (world.spaceAt(x, y, s.floorZ + 0.05) == null) {
                        err.add("utrymmet " + s.id + " är öppet mot tomma intet vid " + (alongX ? t + ", " + at : at + ", " + t));
                        break;
                    }
                }
            }
        }
    }

    private static String spaceOf(World world, ThingDef t) {
        Space s = world.spaceAt(t.x, t.y, t.z + 0.01);
        return s == null ? null : s.id;
    }

    private record Link(String a, String b, String door) { }

    private static void reachability(LevelDef def, World world, List<String> err, List<String> warn, Set<String> reach) {
        Rules rules = new Rules();
        // förbindelser mellan utrymmen
        List<Link> links = new ArrayList<>();
        Map<String, int[]> bolts = new HashMap<>();
        Map<String, String[]> sides = new HashMap<>();
        Set<String> locked = new HashSet<>(), mechanical = new HashSet<>();
        for (WallDef w : def.walls) {
            for (OpeningDef o : w.openings) {
                if ("WINDOW".equals(o.kind) || o.barred) continue;
                double mid = (o.from + o.to) / 2, z = w.baseZ + o.z0 + 0.05;
                Space lowSide = w.alongX ? world.spaceAt(mid, w.at - 0.3, z) : world.spaceAt(w.at - 0.3, mid, z);
                Space highSide = w.alongX ? world.spaceAt(mid, w.at + 0.3, z) : world.spaceAt(w.at + 0.3, mid, z);
                if (lowSide == null || highSide == null) continue;
                String door = o.door != null ? o.door.name : null;
                links.add(new Link(lowSide.id, highSide.id, door));
                if (o.door != null) {
                    if (o.door.locked) locked.add(door);
                    if (o.door.mechanical) mechanical.add(door);
                    if (o.door.boltSide != 0) bolts.put(door, new int[] { o.door.boltSide });
                    sides.put(door, new String[] { lowSide.id, highSide.id });
                }
            }
        }
        for (Space s : world.spaces.values()) {
            for (double[] h : s.floorHoles) {
                Space below = world.spaceAt((h[0] + h[2]) / 2, (h[1] + h[3]) / 2, s.floorZ - Space.SLAB - 0.3);
                if (below != null) links.add(new Link(s.id, below.id, null));
            }
        }
        ThingDef start = def.player();
        String startSpace = spaceOf(world, start);
        if (startSpace == null) {
            err.add("startplatsen ligger utanför alla utrymmen");
            return;
        }
        reach.add(startSpace);
        Map<String, ThingDef> byName = new HashMap<>();
        for (ThingDef t : def.things) if (t.name != null) byName.put(t.name, t);
        boolean grew = true;
        Set<String> open = new HashSet<>();
        while (grew) {
            grew = false;
            // vilka dörrar går att öppna med det som går att nå
            for (Link l : links) {
                if (l.door() == null || open.contains(l.door())) continue;
                boolean ok = true;
                if (locked.contains(l.door())) {
                    ok = false;
                    for (ThingDef t : def.things) {
                        if (!l.door().equals(t.opens)) continue;
                        String where = t.carriedBy != null && byName.containsKey(t.carriedBy)
                            ? spaceOf(world, byName.get(t.carriedBy)) : spaceOf(world, t);
                        if (where != null && reach.contains(where)) ok = true;
                    }
                }
                if (ok && bolts.containsKey(l.door())) {
                    String[] sd = sides.get(l.door());
                    ok = reach.contains(bolts.get(l.door())[0] > 0 ? sd[1] : sd[0]);
                }
                if (ok && mechanical.contains(l.door())) {
                    ok = false;
                    for (TriggerDef t : def.triggers) {
                        if (!l.door().equals(t.door)) continue;
                        Space ts = world.spaceAt(t.x, t.y, t.z + 0.05);
                        if (ts == null || !reach.contains(ts.id)) continue;
                        double sum = 0, best = 0;
                        for (ThingDef th : def.things) {
                            Catalog.Archetype a = Catalog.thing(th.kind);
                            String where = spaceOf(world, th);
                            if (a == null || a.fixed() || where == null || !reach.contains(where)) continue;
                            if (a.kg() <= rules.pickupMaxKg) sum += a.kg();
                            if (a.kg() <= rules.pushMaxKg && where.equals(ts.id)) best = Math.max(best, a.kg());
                        }
                        ok = "BASKET".equals(t.type) ? sum >= t.needKg : Math.max(best, sum) >= t.needKg;
                    }
                }
                if (ok) {
                    open.add(l.door());
                    grew = true;
                }
            }
            for (Link l : links) {
                if (l.door() != null && !open.contains(l.door())) continue;
                if (reach.contains(l.a()) && reach.add(l.b())) grew = true;
                if (reach.contains(l.b()) && reach.add(l.a())) grew = true;
            }
        }
        for (SpaceDef s : def.spaces) {
            if (!reach.contains(s.id)) err.add("utrymmet " + s.id + " (" + s.name + ") går inte att nå");
        }
        for (ThingDef t : def.things) {
            if (t.opens != null && !open.contains(t.opens)) err.add("dörren " + t.opens + " går aldrig att öppna");
        }
        if (def.winBody != null && byName.containsKey(def.winBody)) {
            String ws = spaceOf(world, byName.get(def.winBody));
            if (ws == null || !reach.contains(ws)) err.add("målet " + def.winBody + " går inte att nå");
        }
    }
}
