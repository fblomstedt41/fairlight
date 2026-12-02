package org.entos.fairlight.game;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.core.sim.Simulation;
import org.entos.fairlight.core.sim.StepResult;
import org.entos.fairlight.scene.CameraDirector;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.scene.SceneBuilder;

import java.util.ArrayList;
import java.util.List;

/** A game in progress: the world, the rules and the camera. Can run without a window. */
public final class Session {
    public final World world;
    public final Simulation sim;
    public final CameraDirector director = new CameraDirector();

    public Session(World world, Rules rules) {
        this.world = world;
        this.sim = new Simulation(world, rules);
        director.snap(world);
        motion.step(world, List.of());
    }

    public Session(World world) { this(world, new Rules()); }

    /** A short-lived effect: sparks, dust or ash. Only for the eye; it does not affect the game. */
    public record Effect(String kind, double x, double y, double z, String spaceId, long start, int ticks) { }

    private final List<Effect> effects = new ArrayList<>();
    private final Motion motion = new Motion();

    /** A thing on its way from where it lay to the hand that picked it up. */
    private record Flight(int item, double x, double y, double z, long start) { }

    private final List<Flight> flights = new ArrayList<>();
    private int pickedItem = -1;
    private long pickedTick;

    public List<Effect> effects() { return effects; }

    /** The picture's memory of how figures move. */
    Motion motion() { return motion; }

    public StepResult step(InputFrame in) {
        StepResult r = sim.step(in);
        motion.step(world, r.events());
        for (GameEvent e : r.events()) react(e);
        effects.removeIf(fx -> world.tick - fx.start() >= fx.ticks());
        flights.removeIf(f -> world.tick - f.start() >= FLIGHT_END);
        director.step(world, Rules.DT);
        return r;
    }

    /** Ticks since the thing was picked up, while it is still news (for the inventory to greet it), or -1. */
    public int pickedAge(int item) {
        long age = world.tick - pickedTick;
        return item == pickedItem && age < 40 ? (int) age : -1;
    }

    // the hand reaches the ground five ticks into picking up; the thing then rises to it over eight
    private static final int FLIGHT_START = 5, FLIGHT_END = 13;

    private void add(String kind, Body b, double zFrac, int ticks) {
        if (b == null) return;
        effects.add(new Effect(kind, b.x, b.y, b.z + b.sz * zFrac, b.spaceId, world.tick, ticks));
    }

    private void react(GameEvent e) {
        if (e instanceof GameEvent.Hit h) {
            Body t = world.bodies.get(h.target());
            // a blow on the dragon lands on its head
            if (t != null && "dragon".equals(t.kind) && t.brain != null && t.brain.headId >= 0) t = world.bodies.get(t.brain.headId);
            // what flies from the blow follows what was struck: sparks from iron, ash from the ash folk, dust from cloth
            switch (h.targetKind()) {
                case "guard", "captain" -> {
                    add("spark", t, 0.6, 10);
                    add("puff:ash", t, 0.55, 16);
                }
                case "hound" -> add("puff:ash", t, 0.45, 16);
                case "player" -> add("puff:dust", t, 0.55, 14);
                default -> add("spark", t, 0.6, 10);
            }
            if (t != null && t.id == world.playerId) director.shake(8, 2);
        } else if (e instanceof GameEvent.Struck s) {
            Body a = world.bodies.get(s.attacker());
            if (a != null) {
                Dir8 f = a.facing;
                double x = a.x + f.dx * 0.7, y = a.y + f.dy * 0.7, z = a.z + 0.6;
                switch (s.material()) {
                    case "metal" -> effects.add(new Effect("spark", x, y, z, a.spaceId, world.tick, 10));
                    case "stone" -> {
                        effects.add(new Effect("spark", x, y, z, a.spaceId, world.tick, 6));
                        effects.add(new Effect("grit", x, y, z, a.spaceId, world.tick, 16));
                    }
                    default -> effects.add(new Effect("chips", x, y, z, a.spaceId, world.tick, 20));
                }
            }
        } else if (e instanceof GameEvent.PickedUp p) {
            Body item = world.bodies.get(p.item());
            if (item != null && p.body() == world.playerId) {
                flights.add(new Flight(item.id, item.x, item.y, item.z, world.tick));
                pickedItem = item.id;
                pickedTick = world.tick;
            }
        } else if (e instanceof GameEvent.Footstep f) {
            footprint(f);
        } else if (e instanceof GameEvent.Blocked b) {
            Body a = world.bodies.get(b.attacker());
            if (a != null) {
                Dir8 f = a.facing;
                effects.add(new Effect("spark", a.x + f.dx * 0.6, a.y + f.dy * 0.6, a.z + 0.6, a.spaceId, world.tick, 8));
            }
        } else if (e instanceof GameEvent.Landed l && l.height() >= 0.6) {
            Body b = world.bodies.get(l.body());
            int power = l.height() < 1.0 ? 1 : 2;
            add("ring:" + power, b, 0, 18 + 6 * power);
            if (b != null && b.id == world.playerId && power == 2) director.shake(6, 2);
        } else if (e instanceof GameEvent.DoorOpened d) {
            Body door = world.bodies.get(d.door());
            if (door != null && door.door != null && !door.door.hatch) {
                effects.add(new Effect("opening:" + door.id, door.x, door.y, door.z, "*", world.tick, 18));
            }
        } else if (e instanceof GameEvent.Pushed p) {
            add("dust", world.bodies.get(p.target()), 0, 18);
        } else if (e instanceof GameEvent.Died d && !"player".equals(d.kind()) && !"dragon".equals(d.kind())) {
            Body b = world.bodies.get(d.body());
            add("ash", b, 0.2, 45);
            // the figure falls apart into ash where it stood
            if (b != null && SceneBuilder.FIGURES.contains(b.kind)) add("crumble:" + b.kind + ":" + b.facing.name(), b, 0, 42);
        } else if (e instanceof GameEvent.Dragon d) {
            switch (d.what()) {
                case "thud", "stunned" -> director.shake(20, 5);
                case "wake", "rage" -> director.shake(30, 3);
                case "claw" -> director.shake(8, 2);
                case "takeoff", "land" -> {
                    // the wings drive the dust out across the ground; the landing shakes it
                    director.shake("land".equals(d.what()) ? 22 : 12, "land".equals(d.what()) ? 4 : 2);
                    for (Body b : world.bodies.values()) if ("dragon".equals(b.kind) && b.brain != null) {
                        effects.add(new Effect("ring:4", b.x, b.y, b.brain.groundZ, b.spaceId, world.tick, 36));
                    }
                }
                case "tail" -> director.shake(10, 3);
                case "death" -> {
                    director.shake(45, 4);
                    for (Body b : world.bodies.values()) if ("dragon".equals(b.kind)) add("ash", b, 0.3, 90);
                }
                default -> { }
            }
        }
    }

    /** Ash and dust under a running foot, and prints left in the ash. */
    private void footprint(GameEvent.Footstep f) {
        Body b = world.bodies.get(f.body());
        Motion.Track t = motion.track(f.body());
        if (b == null || t == null || !SceneBuilder.FIGURES.contains(b.kind) || "hound".equals(b.kind)) return;
        boolean ash = "ash".equals(f.surface()) || "burnt".equals(f.surface());
        double speed = Math.hypot(b.vx, b.vy);
        // the foot that came down: left and right in turn, a little to the side of the line walked
        double side = (t.steps & 1) == 0 ? 0.08 : -0.08, l = Math.max(1e-9, Math.hypot(b.facing.dx, b.facing.dy));
        double x = b.x - b.facing.dy / l * side, y = b.y + b.facing.dx / l * side;
        if (ash) {
            effects.add(new Effect("print:" + b.facing.name(), x, y, b.z, b.spaceId, world.tick, PRINT));
            long prints = effects.stream().filter(fx -> fx.kind().startsWith("print:")).count();
            if (prints > 80) effects.remove(effects.stream().filter(fx -> fx.kind().startsWith("print:")).findFirst().orElseThrow());
        }
        if (speed > 3 && (ash || "dirt".equals(f.surface()) || "earth".equals(f.surface()))) {
            effects.add(new Effect(ash ? "puff:ash" : "puff:dirt", x, y, b.z, b.spaceId, world.tick, 14));
        }
    }

    /** Ticks a footprint stays in the ash. */
    static final int PRINT = 480;

    /** What the Use button would do now, as a short line such as "E  Pick up Bread", or null. */
    public String usePrompt() {
        Body t = sim.useTarget();
        if (t == null) return null;
        if (t.door != null) {
            if (t.door.locked) {
                for (int id : world.inventory.slots) {
                    Body k = id < 0 ? null : world.bodies.get(id);
                    if (k != null && k.item != null && t.name != null && t.name.equals(k.item.opens)) return "E  Unlock the door";
                }
                return "E  Try the door";
            }
            return t.door.hatch ? "E  Open the hatch" : "E  Open the door";
        }
        if ("well".equals(t.kind)) return "E  Drink from the well";
        String label = t.item != null && t.item.label != null ? t.item.label : org.entos.fairlight.core.def.Catalog.label(t.kind);
        if (t.item != null && t.item.type == org.entos.fairlight.core.model.Item.Type.SCROLL) return "E  Read the scroll";
        if (t.item != null && t.item.type == org.entos.fairlight.core.model.Item.Type.SWORD) return "E  Take the sword";
        return "E  Pick up " + label;
    }

    public Scene scene() {
        Scene scene = SceneBuilder.build(world, world.player().spaceId, false);
        Body focus = sim.useTarget();
        if (focus != null) scene.focusBodyId = focus.id;
        dress(scene.items);
        for (Scene.Glimpse g : scene.glimpses) dress(g.items);
        for (Flight f : flights) {
            DrawItem it = flying(f);
            if (it != null && world.player().spaceId.equals(scene.spaceId)) scene.items.add(it);
        }
        for (DrawItem it : new ArrayList<>(scene.items)) {
            DrawItem trail = trail(it);
            if (trail != null) scene.items.add(trail);
        }
        for (Effect fx : effects) {
            if (fx.kind().startsWith("opening:")) {
                // a door swinging open, wherever it can be seen from here
                Body door = world.bodies.get(Integer.parseInt(fx.kind().substring(8)));
                double p = Math.min(1, (world.tick - fx.start()) / (double) fx.ticks());
                DrawItem it = door == null ? null : SceneBuilder.openingDoor(world, scene, door, p);
                if (it != null) scene.items.add(it);
                continue;
            }
            if (!fx.spaceId().equals(scene.spaceId)) continue;
            DrawItem it = new DrawItem(DrawItem.Kind.EFFECT, Bounds3D.ofCentre(fx.x(), fx.y(), fx.z(), 0.1, 0.1, 0.1),
                fx.kind(), -1, Dir8.S, String.valueOf(fx.ticks()), world.tick - fx.start());
            // prints lie in the ground, under everything that stands on it
            if (fx.kind().startsWith("print:")) scene.floors.add(it);
            else scene.items.add(it);
        }
        return org.entos.fairlight.scene.Atmosphere.decorate(scene, world);
    }

    /** Gives each figure in a list the movement the picture remembers for it. */
    private void dress(List<DrawItem> items) {
        for (int i = 0; i < items.size(); i++) {
            DrawItem it = items.get(i);
            if (it.kind() == DrawItem.Kind.BODY && it.bodyId() >= 0 && SceneBuilder.FIGURES.contains(it.sprite())) items.set(i, motion.dress(it, world));
        }
    }

    /** A thing rising from the ground to the hand, or null when it is not on its way. */
    private DrawItem flying(Flight f) {
        Body item = world.bodies.get(f.item()), p = world.player();
        if (item == null || p == null) return null;
        double age = world.tick - f.start(), t = Math.max(0, Math.min(1, (age - FLIGHT_START) / (FLIGHT_END - FLIGHT_START)));
        Motion.Track tr = motion.track(p.id);
        double pz = tr != null ? tr.shownZ : p.z, l = Math.max(1e-9, Math.hypot(p.facing.dx, p.facing.dy));
        double hx = p.x + p.facing.dx / l * 0.2, hy = p.y + p.facing.dy / l * 0.2, hz = pz + 0.45;
        double e = t * t * (3 - 2 * t);
        double x = f.x() + (hx - f.x()) * e, y = f.y() + (hy - f.y()) * e, z = f.z() + (hz - f.z()) * e + 0.15 * Math.sin(Math.PI * t);
        return new DrawItem(DrawItem.Kind.BODY, Bounds3D.ofCentre(x, y, z, item.sx, item.sy, item.sz), item.kind, -1, item.facing,
            SceneBuilder.stateOf(item), world.tick, 0);
    }

    /** The trail of a sword stroke while the blade sweeps, as an effect for render.SwingFx, or null. */
    private DrawItem trail(DrawItem it) {
        if (it.kind() != DrawItem.Kind.BODY || !it.state().startsWith("attack:") || "hound".equals(it.sprite())) return null;
        Body b = world.bodies.get(it.bodyId());
        if (b == null || b.actor == null) return null;
        // the player's stroke is followed tick by tick; a soldier's frame by frame
        double f = b.actor.attackTick >= 0 ? b.actor.attackTick / 2.0 : Integer.parseInt(it.state().split(":")[1]);
        if (f < 2.6 || f > 7.2) return null;
        double height = "captain".equals(it.sprite()) ? 1.25 : "guard".equals(it.sprite()) ? 1.1 : 1.0;
        return new DrawItem(DrawItem.Kind.EFFECT, it.box(), "swing:" + it.sprite(), it.bodyId(), it.facing(), f + "|" + height, world.tick);
    }
}
