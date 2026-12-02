package org.entos.fairlight.core.level;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Actor;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Door;
import org.entos.fairlight.core.model.Item;
import org.entos.fairlight.core.model.Trigger;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Opening;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.Wall;
import org.entos.fairlight.core.model.World;

/** Builds a world in code. Used by tests, by the base level and by the editor. */
public final class WorldBuilder {
    public final World world = new World();
    private final Rules rules;

    public WorldBuilder() { this(new Rules()); }

    public WorldBuilder(Rules rules) { this.rules = rules; }

    public Space space(String id, String name, SpaceKind kind, double minX, double minY, double maxX, double maxY,
                       double floorZ, double height, String floor) {
        Space s = new Space(id, name, kind, minX, minY, maxX, maxY, floorZ, height, floor);
        world.spaces.put(id, s);
        return s;
    }

    public Wall wall(String id, boolean alongX, double at, double from, double to, double baseZ, double height,
                     String material) {
        Wall w = new Wall(id, alongX, at, from, to, baseZ, height, material);
        world.walls.add(w);
        return w;
    }

    /** A space with four whole walls. The walls are named id + ".N", ".S", ".W", ".E". */
    public Space room(String id, SpaceKind kind, double minX, double minY, double maxX, double maxY,
                      double floorZ, double height, double wallHeight) {
        Space s = space(id, id, kind, minX, minY, maxX, maxY, floorZ, height, "flagstone");
        wall(id + ".N", true, minY, minX, maxX, floorZ, wallHeight, "ashlar");
        wall(id + ".S", true, maxY, minX, maxX, floorZ, wallHeight, "ashlar");
        wall(id + ".W", false, minX, minY, maxY, floorZ, wallHeight, "ashlar");
        wall(id + ".E", false, maxX, minY, maxY, floorZ, wallHeight, "ashlar");
        return s;
    }

    public Wall findWall(String id) {
        for (Wall w : world.walls) if (w.id.equals(id)) return w;
        throw new IllegalArgumentException("no wall is called " + id);
    }

    public Opening opening(String wallId, Opening.Kind kind, double from, double to, double z0, double z1) {
        Wall w = findWall(wallId);
        Opening o = new Opening(kind, from, to, w.baseZ + z0, w.baseZ + z1);
        w.openings.add(o);
        world.invalidateStatics();
        return o;
    }

    /** A doorway 1.5 high from the floor. */
    public Opening doorway(String wallId, double from, double to) {
        return opening(wallId, Opening.Kind.DOORWAY, from, to, 0, 1.5);
    }

    public Body body(String kind, double x, double y, double z, double sx, double sy, double sz, double kg,
                     Layer layer, boolean fixed) {
        Body b = new Body(world.newId(), kind, x, y, z, sx, sy, sz, kg);
        b.layer = layer;
        b.fixed = fixed;
        return world.add(b);
    }

    /** A movable piece of furniture or a block. */
    public Body solid(String kind, double x, double y, double z, double sx, double sy, double sz, double kg) {
        return body(kind, x, y, z, sx, sy, sz, kg, Layer.SOLID, false);
    }

    /** A fixed thing: a stair step, an anvil, an altar. */
    public Body fixture(String kind, double x, double y, double z, double sx, double sy, double sz) {
        return body(kind, x, y, z, sx, sy, sz, 1000, Layer.SOLID, true);
    }

    public Body player(double x, double y, double z) {
        Body b = body("player", x, y, z, 0.5, 0.5, 1.0, 70, Layer.ACTOR, false);
        b.actor = new Actor(rules.playerHealth, true);
        b.name = "player";
        world.playerId = b.id;
        return b;
    }

    /** A stair of steps 0.25 high. Runs from (x, y) in the direction (dx, dy), one of them zero. */
    public void stairs(double x, double y, double z, int dx, int dy, int steps, double run, double width) {
        for (int i = 0; i < steps; i++) {
            double h = Space.SLAB * (i + 1);
            double cx = x + dx * run * (i + 0.5), cy = y + dy * run * (i + 0.5);
            double sx = dx != 0 ? run : width, sy = dy != 0 ? run : width;
            fixture("step", cx, cy, z, sx, sy, h);
        }
    }

    // ---- things from the catalogue ---------------------------------------

    /** A thing of a known archetype, with the catalogue's size and weight. */
    public Body thing(String kind, double x, double y, double z) {
        Catalog.Archetype a = Catalog.thing(kind);
        if (a == null) throw new IllegalArgumentException("unknown archetype " + kind);
        Body b = body(kind, x, y, z, a.sx(), a.sy(), a.sz(), a.kg(), a.layer(), a.fixed());
        if (a.item() != null) {
            b.item = new Item(a.item(), a.label());
            b.item.heal = a.heal();
        }
        return b;
    }

    /** Like thing, but turned a quarter turn. */
    public Body thingTurned(String kind, double x, double y, double z) {
        Body b = thing(kind, x, y, z);
        double t = b.sx;
        b.sx = b.sy;
        b.sy = t;
        return b;
    }

    public Body key(String label, String opensDoor, double x, double y, double z) {
        Body b = thing("key", x, y, z);
        b.name = "key." + opensDoor;
        b.item.label = label;
        b.item.opens = opensDoor;
        return b;
    }

    public Body scroll(String name, String text, double x, double y, double z) {
        Body b = thing("scroll", x, y, z);
        b.name = name;
        b.item.text = text;
        return b;
    }

    public Body enemy(String kind, double x, double y, double z) {
        Catalog.Enemy e = Catalog.enemy(kind);
        if (e == null) throw new IllegalArgumentException("unknown enemy " + kind);
        Body b = body(kind, x, y, z, e.sx(), e.sy(), e.sz(), e.kg(), Layer.ACTOR, false);
        b.actor = new Actor(e.health(), false);
        b.brain = new Brain(x, y);
        return b;
    }

    /** Lets an enemy carry a thing that falls to the ground when the enemy dies. */
    public void carries(Body enemy, Body item) { item.heldBy = enemy.id; }

    /** A sleeping dragon facing south. The head is a separate box in front of the body. */
    public Body dragon(String name, double x, double y, double z) {
        Catalog.Enemy e = Catalog.enemy("dragon");
        Body d = body("dragon", x, y, z, e.sx(), e.sy(), e.sz(), e.kg(), Layer.ACTOR, true);
        d.name = name;
        d.actor = new Actor(e.health(), false);
        d.brain = new Brain(x, y);
        d.brain.state = Brain.State.SLEEP;
        d.brain.faceX = 0;
        d.brain.faceY = 1;
        Body head = body("dragonhead", x, y + Catalog.Dragon.HEAD_OFFSET, z, 1, 1, 1, 100, Layer.ITEM, true);
        head.name = name + ".head";
        d.brain.headId = head.id;
        return d;
    }

    /** A door in a wall: a hole with a door body in it. */
    public Body door(String name, String wallId, double from, double to, double height) {
        Wall w = findWall(wallId);
        opening(wallId, Opening.Kind.DOOR, from, to, 0, height);
        Bounds3D box = w.box(from, to, w.baseZ, w.baseZ + height);
        Body b = body("door", box.centreX(), box.centreY(), box.minZ(), box.sizeX(), box.sizeY(), box.sizeZ(), 200,
            Layer.SOLID, true);
        b.name = name;
        b.door = new Door();
        return b;
    }

    public Body lockedDoor(String name, String wallId, double from, double to) {
        Body b = door(name, wallId, from, to, 1.5);
        b.door.locked = true;
        return b;
    }

    /** A hatch in the floor. Closed it is floor, open it is a hole. */
    public Body hatch(String name, String spaceId, double minX, double minY, double maxX, double maxY) {
        Space s = world.spaces.get(spaceId);
        s.floorHoles.add(new double[] { minX, minY, maxX, maxY });
        world.invalidateStatics();
        Body b = body("hatch", (minX + maxX) / 2, (minY + maxY) / 2, s.floorZ - Space.SLAB, maxX - minX, maxY - minY,
            Space.SLAB, 200, Layer.SOLID, true);
        b.name = name;
        b.door = new Door();
        b.door.hatch = true;
        return b;
    }

    /** A pressure plate: the door is open as long as at least needKg stands on the plate. */
    public Trigger plate(String name, double x, double y, double z, double needKg, String door) {
        thing("plate", x, y, z).name = name + ".plate";
        Trigger t = new Trigger(name, Trigger.Type.PLATE, x - 0.5, y - 0.5, x + 0.5, y + 0.5, z + 0.05, needKg, door);
        world.triggers.add(t);
        return t;
    }

    /** A counterweighted basket: the door opens for good once at least needKg lies in the basket. */
    public Trigger basket(String name, double x, double y, double z, double needKg, String door) {
        Body b = thing("basket", x, y, z);
        b.name = name + ".basket";
        Trigger t = new Trigger(name, Trigger.Type.BASKET, x - 0.35, y - 0.35, x + 0.35, y + 0.35, z + b.sz, needKg, door);
        world.triggers.add(t);
        return t;
    }

    /** Marks the bodies that already stand on something, so the first tick does not start in mid-air. */
    public static void settle(World world) {
        org.entos.fairlight.core.sim.MoveResolver mover = new org.entos.fairlight.core.sim.MoveResolver(world);
        for (Body b : world.bodies.values()) {
            if (!b.present() || b.fixed) continue;
            var h = mover.sweep(b, org.entos.fairlight.core.geom.Axis.Z, -0.01);
            if (h.box != null && h.allowed > -1e-4) {
                b.grounded = true;
                b.supportId = h.body != null ? h.body.id : -1;
                b.surface = h.body != null ? h.body.kind
                    : h.piece != null && h.piece.space() != null ? h.piece.space().floor : "stone";
                b.airPeakZ = b.z;
            }
        }
    }

    /** Sets the space of each body and hands out the finished world. */
    public World build() {
        world.invalidateStatics();
        for (Body b : world.bodies.values()) {
            if (b.spaceId == null) {
                Space s = world.spaceAt(b.x, b.y, b.z);
                if (s != null) b.spaceId = s.id;
            }
        }
        settle(world);
        return world;
    }
}
