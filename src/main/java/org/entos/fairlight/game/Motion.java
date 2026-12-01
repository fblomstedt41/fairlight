package org.entos.fairlight.game;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.SceneBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the picture remembers of how each figure has moved, so it can move as a body does: the legs follow the
 * distance walked, a step up is climbed over a few ticks instead of in one jump, a figure turns through the
 * directions in between, a blow makes it flinch and redden, a landing bends its knees, and picking up, eating,
 * drinking and opening a door each have their own movement. Only the picture uses this. It is not saved, and
 * nothing in the game depends on it.
 */
public final class Motion {
    /** Ticks each movement lasts. */
    static final int HURT = 14, TINT = 18, PICK = 14, EAT = 36, DRINK = 36, WELL = 40, USE = 12, START = 8;
    private static final int NONE = -1;

    static final class Track {
        double shownZ, lastX, lastY, lastZ, stride, slope, apex;
        Dir8 shown;
        int turnWait, moving, hurt = NONE, land = NONE, landPower, act = NONE, actLength, steps;
        boolean behind, grounded, tintOnly;
        String actName;
    }

    private final Map<Integer, Track> tracks = new HashMap<>();

    Track track(int id) { return tracks.get(id); }

    /** Follows every figure for one tick and reacts to the tick's events. */
    void step(World w, List<GameEvent> events) {
        for (Body b : w.bodies.values()) {
            if (b.actor == null || !SceneBuilder.FIGURES.contains(b.kind)) continue;
            Track t = tracks.get(b.id);
            if (t == null) {
                tracks.put(b.id, t = fresh(b));
                continue;
            }
            follow(t, b);
        }
        for (GameEvent e : events) react(w, e);
    }

    private static Track fresh(Body b) {
        Track t = new Track();
        t.shownZ = t.lastZ = t.apex = b.z;
        t.lastX = b.x;
        t.lastY = b.y;
        t.shown = b.facing;
        t.grounded = b.grounded;
        return t;
    }

    private void follow(Track t, Body b) {
        double dx = b.x - t.lastX, dy = b.y - t.lastY, moved = Math.sqrt(dx * dx + dy * dy);
        if (moved > 0.6 || Math.abs(b.z - t.lastZ) > 1.5 && b.grounded && t.grounded) {
            // carried off by something other than walking (a new space, a load): start afresh
            Track f = fresh(b);
            t.shownZ = f.shownZ;
            t.apex = f.apex;
            t.shown = f.shown;
            t.slope = 0;
            moved = 0;
        }
        boolean walking = b.grounded && moved > 0.003;
        t.moving = walking ? t.moving + 1 : 0;
        if (walking) {
            t.stride += moved;
            // how steeply the ground rises under the walk: stairs up, stairs down or level
            double inst = (b.z - t.lastZ) / moved;
            t.slope = t.slope * 0.8 + Math.max(-1.5, Math.min(1.5, inst)) * 0.2;
        } else if (b.grounded) {
            t.slope *= 0.8;
        }
        // the drawn height eases over a step instead of jumping; in the air and on a climb it follows exactly
        boolean climbing = b.actor.climbTicks > 0;
        if (b.grounded && t.grounded && !climbing && Math.abs(b.z - t.shownZ) <= 0.6) {
            double gap = b.z - t.shownZ;
            t.shownZ += gap * (gap > 0 ? 0.5 : 0.4);
            // never so far below that the foot would sink into the step
            t.shownZ = Math.max(t.shownZ, b.z - 0.12);
            if (Math.abs(b.z - t.shownZ) < 0.002) t.shownZ = b.z;
        } else {
            t.shownZ = b.z;
        }
        t.apex = b.grounded ? b.z : Math.max(t.apex, b.z);
        // turning goes through the directions in between, one eighth every other tick; a stroke turns at once
        if (t.shown != b.facing) {
            if (b.actor.attackTick >= 0 || climbing) {
                t.shown = b.facing;
            } else if (t.turnWait-- <= 0) {
                t.shown = towards(t.shown, b.facing);
                t.turnWait = 1;
            }
        }
        if (t.hurt != NONE && ++t.hurt >= TINT) t.hurt = NONE;
        if (t.land != NONE && ++t.land >= landLength(t.landPower)) t.land = NONE;
        if (t.act != NONE && (++t.act >= t.actLength || walking)) t.act = NONE;
        t.lastX = b.x;
        t.lastY = b.y;
        t.lastZ = b.z;
        t.grounded = b.grounded;
    }

    static int landLength(int power) { return 6 + 4 * power; }

    /** One eighth of a turn from a towards b, the short way round. */
    static Dir8 towards(Dir8 a, Dir8 b) {
        int from = a.ordinal(), to = b.ordinal(), d = Math.floorMod(to - from, 8);
        if (d == 0) return a;
        return Dir8.values()[Math.floorMod(from + (d <= 4 ? 1 : -1), 8)];
    }

    private void react(World w, GameEvent e) {
        if (e instanceof GameEvent.Hit h) {
            Body target = w.bodies.get(h.target()), attacker = w.bodies.get(h.attacker());
            Track t = tracks.get(h.target());
            if (t == null || target == null) return;
            t.hurt = 0;
            t.tintOnly = false;
            t.behind = attacker != null && (attacker.x - target.x) * target.facing.dx + (attacker.y - target.y) * target.facing.dy < -0.05;
        } else if (e instanceof GameEvent.Hurt h) {
            Track t = tracks.get(h.body());
            if (t != null && t.hurt != 0) {
                t.hurt = 0;
                t.behind = false;
                // a fall shows as the landing itself; the hurt only reddens
                t.tintOnly = "fall".equals(h.cause());
            }
        } else if (e instanceof GameEvent.Landed l && l.height() >= 0.2) {
            Track t = tracks.get(l.body());
            if (t == null) return;
            t.land = 0;
            t.landPower = l.height() < 0.6 ? 0 : l.height() < 1.0 ? 1 : 2;
        } else if (e instanceof GameEvent.PickedUp p) {
            act(p.body(), "pick", PICK, 0);
        } else if (e instanceof GameEvent.Dropped d) {
            // setting a thing down is the lower half of picking one up
            act(d.body(), "pick", PICK, 3);
        } else if (e instanceof GameEvent.Consumed c) {
            Body item = w.bodies.get(c.item());
            boolean flask = item != null && "flask".equals(item.kind);
            act(c.body(), flask ? "drink" : "eat", flask ? DRINK : EAT, 0);
        } else if (e instanceof GameEvent.WellUsed u) {
            act(u.body(), "well", WELL, 0);
        } else if (e instanceof GameEvent.DoorOpened || e instanceof GameEvent.DoorLocked) {
            int door = e instanceof GameEvent.DoorOpened o ? o.door() : ((GameEvent.DoorLocked) e).door();
            Body d = w.bodies.get(door), p = w.player();
            if (d != null && p != null && Math.hypot(d.x - p.x, d.y - p.y) < 2.2) act(p.id, "use", USE, 0);
        } else if (e instanceof GameEvent.Footstep f) {
            Track t = tracks.get(f.body());
            if (t != null) t.steps++;
        }
    }

    private void act(int body, String name, int length, int from) {
        Track t = tracks.get(body);
        if (t == null) return;
        t.actName = name;
        t.actLength = length;
        t.act = from;
    }

    /** The red tint of a figure just hurt, 0..15, fading over TINT ticks. */
    int tint(int body) {
        Track t = tracks.get(body);
        return t == null || t.hurt == NONE ? 0 : (int) Math.round(15.0 * (TINT - t.hurt) / TINT);
    }

    /**
     * A figure's drawn item with what is remembered of its movement: its pose and frame, the direction it is
     * turned to so far, its eased height, and its tint.
     */
    DrawItem dress(DrawItem it, World w) {
        Track t = tracks.get(it.bodyId());
        Body b = w.bodies.get(it.bodyId());
        if (t == null || b == null || b.actor == null) return it;
        String pose = pose(t, b, it.state(), w.tick);
        Bounds3D box = it.box();
        double dz = t.shownZ - b.z;
        if (dz != 0) box = box.translate(0, 0, dz);
        int flags = (it.flags() & ~DrawItem.TINT_MASK) | tint(b.id) << DrawItem.TINT_SHIFT;
        return new DrawItem(it.kind(), box, it.sprite(), it.bodyId(), t.shown, pose, it.phase(), flags);
    }

    private String pose(Track t, Body b, String base, long tick) {
        if (b.actor.health <= 0) return base;
        String name = base.substring(0, base.indexOf(':'));
        if (name.equals("climb") || name.equals("attack")) return base;
        boolean human = !"hound".equals(b.kind);
        if (t.hurt != NONE && t.hurt < HURT && !t.tintOnly) return "hurt:" + t.hurt * 4 / HURT + ":" + (t.behind ? 1 : 0);
        if (!b.grounded) {
            if (b.vz > 1.2) return "jump:0";
            if (b.vz < -1.2) return human && t.apex - b.z > 1.0 ? "fall:" + Math.floorMod(tick / 4, 4) : "jump:2";
            return "jump:1";
        }
        if (t.land != NONE) return "land:" + (4 * t.landPower + Math.min(3, t.land * 4 / landLength(t.landPower)));
        if (t.act != NONE && human) return t.actName + ":" + actFrame(t);
        boolean push = name.equals("push");
        if (t.moving == 0) {
            return push ? "push:0" : name.equals("alert") || name.equals("stagger") || name.equals("idle") ? base
                : "idle:" + Math.floorMod(tick / 20, 4);
        }
        // the legs follow the distance walked: a full stride of two steps covers 1.6 (2.4 running)
        boolean run = name.equals("run");
        int frame = (int) Math.floor(t.stride / (run ? 0.3 : 0.2)) & 7;
        if (push) {
            boolean pulling = b.vx * b.facing.dx + b.vy * b.facing.dy < -0.05;
            return pulling ? "pull:" + (1 + frame % 7) : "push:" + (1 + frame % 7);
        }
        String gait = run ? "run" : "walk";
        int mod = t.slope > 0.25 ? 1 : t.slope < -0.25 ? 2 : t.moving < START ? 3 : 0;
        return human && mod != 0 ? gait + ":" + frame + ":" + mod : gait + ":" + frame;
    }

    private static int actFrame(Track t) {
        return switch (t.actName) {
            case "pick" -> Math.min(6, t.act / 2);
            case "eat", "drink", "use" -> Math.min(5, t.act * 6 / t.actLength);
            default -> Math.min(5, t.act * 6 / t.actLength);
        };
    }
}
