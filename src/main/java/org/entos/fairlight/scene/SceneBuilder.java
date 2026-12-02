package org.entos.fairlight.scene;

import org.entos.fairlight.core.def.Rules;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Opening;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.Wall;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.WallGeometry;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds the scene for the space the figure stands in: the floor, far walls whole, near walls
 * as a plinth and door frames, boxes, and glimpses of neighbouring spaces through openings in far walls.
 */
public final class SceneBuilder {
    /** The plinth's height for near walls. */
    public static final double PLINTH = 0.2;
    /** A closed door in a near wall is drawn as a low gate. */
    public static final double LOW_DOOR = 0.35;
    /** Wall pieces are split into lengths of at most this much, for a safer depth order. */
    public static final double MAX_SEGMENT = 2.0;
    private static final double POST = 0.125;
    private static final double EPS = 1e-6;

    private SceneBuilder() { }

    public static Scene build(World world, String spaceId, boolean editor) {
        Scene scene = new Scene();
        Space s = world.spaces.get(spaceId);
        if (s == null) return scene;
        scene.spaceId = s.id;
        scene.outdoors = s.kind.outdoors;
        scene.kind = s.kind.name();
        scene.ambience = s.ambience;
        scene.bounds = new double[] { s.minX, s.minY, s.maxX, s.maxY, s.floorZ };
        scene.tick = world.tick;
        Set<Integer> drawn = new TreeSet<>();
        List<DrawItem> items = new ArrayList<>();
        collect(world, s, true, editor, scene.floors, items, drawn);
        DepthSorter.Result r = DepthSorter.sort(items);
        scene.items.addAll(r.order());
        scene.unresolvedCycles = r.unresolvedCycles();
        if (!editor) addGlimpses(world, s, scene, drawn);
        return scene;
    }

    private static void collect(World world, Space s, boolean withNear, boolean editor,
                                List<DrawItem> floors, List<DrawItem> items, Set<Integer> drawn) {
        for (Piece p : world.statics()) {
            if (p.part() == Piece.Part.FLOOR && p.space() == s) {
                floors.add(DrawItem.fixed(DrawItem.Kind.FLOOR, p.box(), s.floor));
            }
        }
        double top = s.floorZ + s.height;
        for (Wall w : world.walls) {
            WallPresentation pres = WallPresentation.of(w, s);
            if (pres == WallPresentation.NONE) continue;
            // Walls along X are stretched over the corners, walls along Y are shortened. Then two
            // walls never overlap in a corner, which the depth order needs.
            double lo = w.alongX ? s.minX - Wall.T / 2 : s.minY + Wall.T / 2;
            double hi = w.alongX ? s.maxX + Wall.T / 2 : s.maxY - Wall.T / 2;
            if (pres == WallPresentation.FAR && !editor) {
                for (Piece p : WallGeometry.solidPieces(w)) {
                    double a = Math.max(lo, start(w, s, p.box())), b = Math.min(hi, end(w, s, p.box()));
                    double z0 = Math.max(p.box().minZ(), s.floorZ), z1 = Math.min(p.box().maxZ(), top);
                    if (b - a < EPS || z1 - z0 < EPS) continue;
                    DrawItem.Kind kind = p.part() == Piece.Part.BARS ? DrawItem.Kind.BARS : DrawItem.Kind.WALL;
                    segment(w, a, b, z0, z1, kind, w.material, items);
                }
            } else if (withNear || editor) {
                for (Piece p : WallGeometry.solidPieces(w)) {
                    if (p.part() == Piece.Part.LINTEL) continue;
                    double a = Math.max(lo, start(w, s, p.box())), b = Math.min(hi, end(w, s, p.box()));
                    if (b - a < EPS || p.box().minZ() > s.floorZ + EPS) continue;
                    segment(w, a, b, s.floorZ, s.floorZ + PLINTH, DrawItem.Kind.PLINTH, w.material, items);
                }
                for (Opening o : w.openings) {
                    if (o.kind != Opening.Kind.DOOR && o.kind != Opening.Kind.DOORWAY) continue;
                    if (o.to < lo || o.from > hi || o.z0 > s.floorZ + EPS) continue;
                    double z1 = Math.min(o.z1, top);
                    items.add(DrawItem.fixed(DrawItem.Kind.FRAME, thin(w, o.from - POST, o.from, s.floorZ + PLINTH, z1), "frame"));
                    items.add(DrawItem.fixed(DrawItem.Kind.FRAME, thin(w, o.to, o.to + POST, s.floorZ + PLINTH, z1), "frame"));
                    items.add(DrawItem.fixed(DrawItem.Kind.FRAME, thin(w, o.from - POST, o.to + POST, z1, z1 + POST), "frame"));
                }
            }
        }
        Bounds3D region = new Bounds3D(s.minX, s.minY, s.zMin(), s.maxX, s.maxY, s.zMax());
        for (Body b : world.bodies.values()) {
            if (!b.present() || drawn.contains(b.id)) continue;
            boolean mine = s.id.equals(b.spaceId) || b.bounds().intersects(region, 1e-4);
            if (b.door != null) {
                DrawItem d = doorItem(b, s, withNear || editor);
                if (d != null && b.bounds().intersects(region, 1e-4)) {
                    items.add(d);
                    drawn.add(b.id);
                }
                continue;
            }
            if (!mine) continue;
            drawn.add(b.id);
            int flags = (b.fixed && b.brain == null && !"dragonhead".equals(b.kind) ? DrawItem.STILL : 0)
                | (b.actor != null && b.actor.player ? DrawItem.PLAYER : 0);
            String state = stateOf(b);
            if (b.item != null && !b.fixed && b.heldBy < 0) flags |= DrawItem.LOOSE;
            if ("dragon".equals(b.kind) && b.brain != null) state = dragonState(world, b);
            if (FIGURES.contains(b.kind) && b.actor != null) {
                state = poseOf(b, world.tick);
                if (b.actor.player && world.inventory.hasSword) flags |= DrawItem.SWORD;
            }
            // the dragon moves in steps of three ticks, so its picture can be kept between them
            long phase = "dragon".equals(b.kind) ? world.tick - Math.floorMod(world.tick, DRAGON_STEP) : world.tick;
            items.add(new DrawItem(DrawItem.Kind.BODY, b.bounds(), b.kind, b.id, b.facing, state, phase, flags));
        }
    }

    /**
     * A door that has just been opened, drawn swinging (or, for a grille, rising) at progress p from 0 to 1, as it
     * would stand in this scene if it were closed; null if it would not be drawn here.
     */
    public static DrawItem openingDoor(World world, Scene scene, Body b, double p) {
        Space s = world.spaces.get(scene.spaceId);
        if (s == null || b.door == null || b.door.hatch) return null;
        DrawItem d = closedDoorItem(b, s, false);
        if (d == null || d.state().startsWith("low")) return null;
        return new DrawItem(d.kind(), d.box(), d.sprite(), d.bodyId(), d.facing(), "opening:" + p + "|" + d.state(), world.tick, 0);
    }

    private static DrawItem doorItem(Body b, Space s, boolean withNear) {
        if (b.door.open) return null;
        return closedDoorItem(b, s, withNear);
    }

    private static DrawItem closedDoorItem(Body b, Space s, boolean withNear) {
        if (b.door.hatch) {
            return new DrawItem(DrawItem.Kind.HATCH, b.bounds(), b.kind, b.id, Dir8.S, "closed", 0, DrawItem.STILL);
        }
        boolean alongX = b.sx > b.sy;
        boolean near = alongX ? Math.abs(b.y - s.maxY) < 0.01 : Math.abs(b.x - s.maxX) < 0.01;
        boolean far = alongX ? Math.abs(b.y - s.minY) < 0.01 : Math.abs(b.x - s.minX) < 0.01;
        if (near) {
            if (!withNear) return null;
            Bounds3D bb = b.bounds();
            Bounds3D low = new Bounds3D(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.minZ() + LOW_DOOR);
            return new DrawItem(DrawItem.Kind.DOOR, low, b.kind, b.id, Dir8.S, "low|" + doorTag(b), 0, DrawItem.STILL);
        }
        if (!far) return null;
        return new DrawItem(DrawItem.Kind.DOOR, b.bounds(), b.kind, b.id, Dir8.S, "closed|" + doorTag(b), 0, DrawItem.STILL);
    }

    private static String doorTag(Body b) {
        return (b.door.locked ? "locked:" : b.door.boltSide != 0 ? "bolted:" : "plain:") + (b.name == null ? "" : b.name);
    }

    /** People and hounds: drawn from pictures kept per pose, frame and direction. */
    public static final java.util.Set<String> FIGURES = java.util.Set.of("player", "guard", "captain", "hound");

    /**
     * A figure's pose and animation frame, as "pose:frame", from the rules' state alone. The frame follows the tick
     * while moving, and the strike's own timer while striking, so a picture can be kept per frame. The game's
     * session refines it with what it remembers of how the figure has moved (see game.Motion).
     */
    public static String poseOf(Body b, long tick) {
        org.entos.fairlight.core.model.Actor a = b.actor;
        if (a.health <= 0) return "dead:0";
        if (a.climbTicks > 0) return "climb:" + Math.min(5, (CLIMB_TICKS - a.climbTicks) * 6 / CLIMB_TICKS);
        // a stroke of nine frames over its first 18 ticks; the blow lands at frame 4
        if (a.attackTick >= 0) return "attack:" + Math.min(8, a.attackTick / 2);
        double v = Math.sqrt(b.vx * b.vx + b.vy * b.vy);
        if (b.brain != null) {
            org.entos.fairlight.core.model.Brain br = b.brain;
            if (a.stun > 0) return "stagger:0";
            org.entos.fairlight.core.def.Catalog.Enemy def = org.entos.fairlight.core.def.Catalog.enemy(b.kind);
            if (br.state == org.entos.fairlight.core.model.Brain.State.ATTACK && def != null) {
                int w = Math.max(1, Rules.ticks(def.windup())), t = br.timer;
                if ("hound".equals(b.kind)) return "attack:" + (t < w ? Math.min(2, t * 3 / w) : t < w + 5 ? 3 : t < w + 12 ? 4 : 5);
                // the wind-up is drawn out over the first three frames, then the stroke runs at its own pace
                return "attack:" + (t < w ? Math.min(2, t * 3 / w) : Math.min(8, 3 + (t - w) / 2));
            }
            if (v > 0.01) return (v > 2.6 ? "run:" : "walk:") + Math.floorMod(tick / (v > 2.6 ? 4 : 6), 8);
            if (br.state == org.entos.fairlight.core.model.Brain.State.ALERT) return "alert:0";
            return "idle:" + Math.floorMod(tick / 20, 4);
        }
        if (!b.grounded) return "jump:" + (b.vz > 1.2 ? 0 : b.vz < -1.2 ? 2 : 1);
        if (a.gripId >= 0) return "push:" + (v > 0.01 ? 1 + Math.floorMod(tick / 8, 7) : 0);
        if (v > 3) return "run:" + Math.floorMod(tick / 4, 8);
        if (v > 0.01) return "walk:" + Math.floorMod(tick / 6, 8);
        return "idle:" + Math.floorMod(tick / 20, 4);
    }

    /**
     * Everything the dragon's picture needs, as fields separated by '|': state, ticks in it, the head's position,
     * the aim, the claw or tail blow and its ticks, the chosen turn, health, and ticks left of its death.
     */
    static String dragonState(World world, Body d) {
        org.entos.fairlight.core.model.Brain br = d.brain;
        Body head = world.bodies.get(br.headId);
        double hx = head != null ? head.x : d.x, hy = head != null ? head.y : d.y, hz = head != null ? head.z : d.z;
        String st = d.actor != null && d.actor.health <= 0 ? "dead" : br.state.name().toLowerCase();
        // the picture moves in steps of three ticks, and the aim in steps of four degrees
        int lag = (int) Math.floorMod(world.tick, DRAGON_STEP);
        double a = StrictMath.atan2(br.aimY - hy, br.aimX - hx), q = Math.toRadians(4);
        a = Math.round(a / q) * q;
        double ax = hx + 8 * StrictMath.cos(a), ay = hy + 8 * StrictMath.sin(a);
        return st + '|' + Math.max(0, br.timer - lag) + '|' + hx + '|' + hy + '|' + hz + '|' + ax + '|' + ay + '|' + br.limb + '|'
            + Math.max(0, br.limbTimer - lag) + '|' + br.turnX + '|' + br.turnY + '|' + (d.actor != null ? d.actor.health : 0) + '|'
            + (br.deathTimer < 0 ? -1 : br.deathTimer + lag) + '|' + br.phase;
    }

    /** Ticks a climb takes with the default rules. */
    private static final int CLIMB_TICKS = Rules.ticks(new Rules().climbSeconds);

    /** Ticks between two pictures of the dragon. */
    public static final int DRAGON_STEP = 3;

    public static String stateOf(Body b) {
        if (b.item != null && b.item.opens != null) return "key:" + b.item.opens;
        if (b.actor == null) return "";
        if (b.actor.health <= 0) return "dead";
        if (b.actor.climbTicks > 0) return "climb";
        if (b.actor.attackTick >= 0) return "attack";
        if (b.brain != null) return b.brain.state.name().toLowerCase();
        if (!b.grounded) return "jump";
        double v = Math.sqrt(b.vx * b.vx + b.vy * b.vy);
        if (b.actor.gripId >= 0) return "push";
        return v > 3 ? "run" : v > 0.01 ? "walk" : "idle";
    }

    private static void segment(Wall w, double a, double b, double z0, double z1, DrawItem.Kind kind, String sprite,
                                List<DrawItem> out) {
        int n = Math.max(1, (int) Math.ceil((b - a) / MAX_SEGMENT - EPS));
        for (int i = 0; i < n; i++) {
            double x0 = a + (b - a) * i / n, x1 = a + (b - a) * (i + 1) / n;
            out.add(DrawItem.fixed(kind, w.box(x0, x1, z0, z1), sprite));
        }
    }

    /** A thin piece in the middle of the wall's thickness, for door frames that should hide as little as possible. */
    private static Bounds3D thin(Wall w, double a, double b, double z0, double z1) {
        return w.alongX
            ? new Bounds3D(a, w.at - POST / 2, z0, b, w.at + POST / 2, z1)
            : new Bounds3D(w.at - POST / 2, a, z0, w.at + POST / 2, b, z1);
    }

    /** Where the piece starts along the wall. A wall along X that starts in the space's corner is stretched over the corner. */
    private static double start(Wall w, Space s, Bounds3D b) {
        if (!w.alongX) return b.minY();
        return Math.abs(b.minX() - s.minX) < EPS ? s.minX - Wall.T / 2 : b.minX();
    }

    private static double end(Wall w, Space s, Bounds3D b) {
        if (!w.alongX) return b.maxY();
        return Math.abs(b.maxX() - s.maxX) < EPS ? s.maxX + Wall.T / 2 : b.maxX();
    }

    // ---- glimpses ---------------------------------------------------------

    private static void addGlimpses(World world, Space s, Scene scene, Set<Integer> drawn) {
        double top = s.floorZ + s.height;
        for (Wall w : world.walls) {
            if (WallPresentation.of(w, s) != WallPresentation.FAR) continue;
            double lo = w.alongX ? s.minX : s.minY, hi = w.alongX ? s.maxX : s.maxY;
            for (Opening o : w.openings) {
                double a = Math.max(lo, o.from), b = Math.min(hi, o.to);
                double z0 = Math.max(o.z0, s.floorZ), z1 = Math.min(Math.min(o.z1, w.topZ()), top);
                // an open side has no lintel: the view goes up to the sky
                if (o.kind == Opening.Kind.OPEN_SIDE) z1 = z0 + 30;
                if (b - a < EPS || z1 - z0 < EPS || !seeThrough(world, w, o)) continue;
                Space n = spaceBeyond(world, w, (a + b) / 2, z0 + 0.05);
                if (n == null || n == s) continue;
                Scene.Glimpse g = new Scene.Glimpse();
                g.spaceId = n.id;
                g.bounds = new double[] { n.minX, n.minY, n.maxX, n.maxY, n.floorZ };
                g.outdoors = n.kind.outdoors;
                g.kind = n.kind.name();
                g.ambience = n.ambience;
                g.front = quad(w, a, b, z0, z1, w.at + Wall.T / 2);
                g.back = quad(w, a, b, z0, z1, w.at - Wall.T / 2);
                List<DrawItem> items = new ArrayList<>();
                collect(world, n, false, false, g.floors, items, new TreeSet<>(drawn));
                if (o.kind == Opening.Kind.OPEN_SIDE) {
                    // through an open side the ground runs on away from the edge: show that strip and what stands on it
                    double far = (w.alongX ? n.minY : n.minX) - 0.5, roof = Math.max(z0 + 2.5, n.floorZ + n.height);
                    g.view = box(w, a, b, far, w.at, z0, roof);
                    g.ground = box(w, a, b, far, w.at, n.floorZ, n.floorZ);
                    double lo2 = a, hi2 = b;
                    items.removeIf(it -> (w.alongX ? it.box().maxX() : it.box().maxY()) <= lo2
                        || (w.alongX ? it.box().minX() : it.box().minY()) >= hi2);
                }
                g.items.addAll(DepthSorter.sort(items).order());
                scene.glimpses.add(g);
            }
        }
    }

    /** True if the opening can be seen through right now. A closed door blocks the view, a grille does not. */
    public static boolean seeThrough(World world, Wall w, Opening o) {
        if (!o.seeThrough) return false;
        if (o.kind != Opening.Kind.DOOR) return true;
        Body door = doorIn(world, w, o);
        return door == null || door.door.open || door.door.grille;
    }

    public static Body doorIn(World world, Wall w, Opening o) {
        Bounds3D hole = w.box(o.from, o.to, o.z0, o.z1);
        for (Body b : world.bodies.values()) {
            if (b.door != null && b.alive && !b.door.hatch
                && hole.containsPoint(b.x, b.y, b.z + b.sz / 2)) return b;
        }
        return null;
    }

    /** The space on the far side of a far wall, at the position along the wall. */
    public static Space spaceBeyond(World world, Wall w, double along, double z) {
        double across = w.at - 0.5;
        return w.alongX ? world.spaceAt(along, across, z) : world.spaceAt(across, along, z);
    }

    /** The eight corners of a box spanning a..b along the wall, c0..c1 across it and z0..z1 in height. */
    private static double[][] box(Wall w, double a, double b, double c0, double c1, double z0, double z1) {
        double[][] out = new double[8][];
        int i = 0;
        for (double along : new double[] { a, b }) {
            for (double across : new double[] { c0, c1 }) {
                for (double z : new double[] { z0, z1 }) {
                    out[i++] = w.alongX ? new double[] { along, across, z } : new double[] { across, along, z };
                }
            }
        }
        return out;
    }

    private static double[][] quad(Wall w, double a, double b, double z0, double z1, double across) {
        return w.alongX
            ? new double[][] { { a, across, z0 }, { b, across, z0 }, { b, across, z1 }, { a, across, z1 } }
            : new double[][] { { across, a, z0 }, { across, b, z0 }, { across, b, z1 }, { across, a, z1 } };
    }
}
