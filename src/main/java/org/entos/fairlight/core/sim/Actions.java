package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Axis;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Actor;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Inventory;
import org.entos.fairlight.core.model.Item;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.World;

import java.util.List;

/** The player's actions: pick up, drop, eat, open doors and drink from the well. */
final class Actions {
    private final Simulation sim;
    private final World world;
    private final Rules rules;
    private final List<GameEvent> events;

    Actions(Simulation sim) {
        this.sim = sim;
        this.world = sim.world;
        this.rules = sim.rules;
        this.events = sim.events;
    }

    /** The distance between two boxes in the floor plane. Zero if they overlap or lie edge to edge. */
    static double gapXY(Bounds3D a, Bounds3D b) {
        double dx = Math.max(0, Math.max(a.minX() - b.maxX(), b.minX() - a.maxX()));
        double dy = Math.max(0, Math.max(a.minY() - b.maxY(), b.minY() - a.maxY()));
        return Math.sqrt(dx * dx + dy * dy);
    }

    boolean canCarry(Body b) {
        return b.present() && !b.fixed && b.actor == null && b.door == null
            && (b.layer == Layer.ITEM || b.layer == Layer.SOLID) && b.massKg <= rules.pickupMaxKg + 1e-9;
    }

    private boolean inFront(Body p, Body b) {
        Bounds3D pb = p.bounds(), bb = b.bounds();
        if (pb.intersects(bb, 1e-6)) return true;
        double vx = b.x - p.x, vy = b.y - p.y;
        return vx * p.facing.dx + vy * p.facing.dy >= -0.15;
    }

    private boolean reachable(Body p, Body b) {
        double chest = p.z + p.sz * 0.6;
        return Los.clear(world, p.x, p.y, chest, b.x, b.y, Math.max(b.z + b.sz / 2, Math.min(chest, b.z + b.sz)));
    }

    /**
     * The Use button: the nearest thing within reach decides what happens. True if something happened.
     * If the figure stands against something it can grip, the grip comes before doors and wells,
     * but not before small things that can be picked up.
     */
    boolean use(Body p, boolean pushableAhead) {
        Body best = target(p);
        if (best == null) return false;
        if (best.door == null && !"well".equals(best.kind) || !pushableAhead) {
            if (best.door != null) return door(p, best);
            if ("well".equals(best.kind)) return well(p);
            return pickUp(p, best);
        }
        return false;
    }

    /**
     * What the Use button would act on now: the nearest door, well or thing to pick up within reach in front of the
     * figure, or null. Only looks; changes nothing.
     */
    Body target(Body p) {
        Bounds3D pb = p.bounds();
        Body best = null;
        double bestGap = Double.MAX_VALUE;
        int bestRank = 9;
        for (Body b : world.bodies.values()) {
            if (b == p || !b.alive || b.heldBy >= 0) continue;
            int rank;
            double limit;
            if (b.door != null) {
                if (b.door.open) continue;
                rank = 1;
                limit = 0.35;
                if (b.door.hatch) {
                    if (Math.abs(b.top() - p.z) > 0.3) continue;
                } else if (b.z > p.z + p.sz || b.top() < p.z) continue;
            } else if ("well".equals(b.kind)) {
                rank = 2;
                limit = 0.35;
            } else if (b.actor == null && !b.fixed && (b.layer == Layer.ITEM || b.massKg <= rules.pickupMaxKg + 1e-9)) {
                rank = 0;
                limit = rules.reach;
                if (b.z < p.z - 0.3 || b.z > p.z + rules.reachUp) continue;
            } else continue;
            double gap = gapXY(pb, b.bounds());
            if (gap > limit + 1e-9 || !inFront(p, b)) continue;
            if (rank == 0 && !reachable(p, b)) continue;
            if (gap < bestGap - 1e-9 || (Math.abs(gap - bestGap) <= 1e-9 && rank < bestRank)) {
                best = b;
                bestGap = gap;
                bestRank = rank;
            }
        }
        return best;
    }

    private boolean pickUp(Body p, Body it) {
        Inventory inv = world.inventory;
        if (!canCarry(it)) {
            events.add(new GameEvent.PickupRefused(p.id, "too heavy"));
            return true;
        }
        if (it.item != null && it.item.type == Item.Type.SCROLL) {
            inv.journal.add(it.item.text);
            it.alive = false;
            events.add(new GameEvent.PickedUp(p.id, it.id));
            events.add(new GameEvent.ScrollRead(it.id, it.item.text));
            return true;
        }
        if (it.item != null && it.item.type == Item.Type.SWORD) {
            inv.hasSword = true;
            it.alive = false;
            events.add(new GameEvent.PickedUp(p.id, it.id));
            return true;
        }
        if (inv.carriedKg(world) + it.massKg > rules.carryMaxKg + 1e-9) {
            events.add(new GameEvent.PickupRefused(p.id, "too heavy to carry more"));
            return true;
        }
        int slot = inv.firstFree();
        if (slot < 0) {
            events.add(new GameEvent.PickupRefused(p.id, "no free slots"));
            return true;
        }
        // whatever stands on the thing falls down by itself in the next step
        inv.slots[slot] = it.id;
        it.heldBy = p.id;
        it.vx = it.vy = it.vz = 0;
        it.grounded = false;
        events.add(new GameEvent.PickedUp(p.id, it.id));
        return true;
    }

    /** Drops the selected thing: in front of the figure if possible, on top of whatever stands there. */
    void drop(Body p) {
        Inventory inv = world.inventory;
        int id = inv.slots[inv.selected];
        if (id < 0) return;
        Body it = world.bodies.get(id);
        Dir8 f = p.facing.cardinal();
        int[][] tries = { { f.dx, f.dy }, { -f.dy, f.dx }, { f.dy, -f.dx }, { -f.dx, -f.dy } };
        for (int[] t : tries) {
            double cx = p.x + t[0] * (p.sx / 2 + it.sx / 2 + 0.02), cy = p.y + t[1] * (p.sy / 2 + it.sy / 2 + 0.02);
            if (place(p, it, cx, cy)) {
                release(p, it);
                return;
            }
            if (it.layer == Layer.ITEM) break;
        }
        if (it.layer == Layer.ITEM) {
            it.x = p.x;
            it.y = p.y;
            it.z = p.z;
            release(p, it);
            return;
        }
        events.add(new GameEvent.DropRefused(p.id));
    }

    /** Puts the thing down at (cx, cy), on the highest thing there within reach. True if it worked. */
    private boolean place(Body p, Body it, double cx, double cy) {
        double chest = p.z + p.sz * 0.6;
        if (!Los.clear(world, p.x, p.y, chest, cx, cy, chest)) return false;
        double startZ = p.z + rules.reachUp;
        Bounds3D box = Bounds3D.ofCentre(cx, cy, startZ, it.sx, it.sy, it.sz);
        it.heldBy = -1;
        boolean ok = false;
        if (sim.mover.free(it, box, p)) {
            MoveResolver.Hit h = sim.mover.sweep(it, box, Axis.Z, -(rules.reachUp + 0.35), p);
            if (h.box != null) {
                double z = startZ + h.allowed;
                Bounds3D rest = Bounds3D.ofCentre(cx, cy, z, it.sx, it.sy, it.sz);
                if (!(it.layer == Layer.SOLID && rest.intersects(p.bounds(), 1e-6))) {
                    it.x = cx;
                    it.y = cy;
                    it.z = z;
                    ok = true;
                }
            }
        }
        if (!ok) it.heldBy = p.id;
        return ok;
    }

    private void release(Body p, Body it) {
        Inventory inv = world.inventory;
        for (int i = 0; i < inv.slots.length; i++) if (inv.slots[i] == it.id) inv.slots[i] = -1;
        it.heldBy = -1;
        it.vx = it.vy = it.vz = 0;
        it.grounded = false;
        it.airPeakZ = it.z;
        it.spaceId = p.spaceId;
        events.add(new GameEvent.Dropped(p.id, it.id));
    }

    /** Eats or drinks the selected thing. */
    void eat(Body p) {
        Inventory inv = world.inventory;
        int id = inv.slots[inv.selected];
        if (id < 0) return;
        Body it = world.bodies.get(id);
        if (it.item == null || it.item.type != Item.Type.FOOD) return;
        Actor a = p.actor;
        if (a.health >= a.maxHealth) return;
        int healed = Math.min(it.item.heal, a.maxHealth - a.health);
        a.health += healed;
        it.alive = false;
        it.heldBy = -1;
        inv.slots[inv.selected] = -1;
        events.add(new GameEvent.Consumed(p.id, it.id, healed));
    }

    private boolean well(Body p) {
        Actor a = p.actor;
        int healed = Math.max(0, Math.min(rules.wellHealsTo, a.maxHealth) - a.health);
        a.health += healed;
        events.add(new GameEvent.WellUsed(p.id, healed));
        return true;
    }

    private boolean door(Body p, Body d) {
        if (d.door.mechanical) {
            events.add(new GameEvent.DoorLocked(d.id));
            return true;
        }
        if (d.door.hatch) {
            // nothing may stand on the hatch, not even partly
            Bounds3D lid = d.bounds();
            for (Body b : world.bodies.values()) {
                Bounds3D bb = b.bounds();
                if (b != d && b.present() && !b.fixed && Math.abs(b.z - lid.maxZ()) < 0.05
                    && bb.overlapsOn(Axis.X, lid, 1e-6) && bb.overlapsOn(Axis.Y, lid, 1e-6)) {
                    events.add(new GameEvent.DoorLocked(d.id));
                    return true;
                }
            }
        }
        if (d.door.boltSide != 0) {
            boolean alongX = d.sx > d.sy;
            double side = alongX ? p.y - d.y : p.x - d.x;
            if (Math.signum(side) != d.door.boltSide) {
                events.add(new GameEvent.DoorLocked(d.id));
                return true;
            }
            d.door.boltSide = 0;
            d.door.open = true;
            events.add(new GameEvent.DoorOpened(d.id, "bolt"));
            return true;
        }
        if (d.door.locked) {
            Inventory inv = world.inventory;
            for (int i = 0; i < inv.slots.length; i++) {
                int id = inv.slots[i];
                if (id < 0) continue;
                Body k = world.bodies.get(id);
                if (k.item != null && k.item.type == Item.Type.KEY && d.name != null && d.name.equals(k.item.opens)) {
                    k.alive = false;
                    k.heldBy = -1;
                    inv.slots[i] = -1;
                    d.door.locked = false;
                    d.door.open = true;
                    events.add(new GameEvent.DoorOpened(d.id, "key"));
                    return true;
                }
            }
            events.add(new GameEvent.DoorLocked(d.id));
            return true;
        }
        d.door.open = true;
        events.add(new GameEvent.DoorOpened(d.id, "hand"));
        return true;
    }
}
