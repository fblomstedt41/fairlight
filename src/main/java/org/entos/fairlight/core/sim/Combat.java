package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Actor;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.World;

/** The player's sword blows. Each blow hits a target at most once. */
final class Combat {
    private final Simulation sim;
    private final World world;
    private final Rules rules;

    Combat(Simulation sim) {
        this.sim = sim;
        this.world = sim.world;
        this.rules = sim.rules;
    }

    void startSwing(Body p) {
        Actor a = p.actor;
        if (!world.inventory.hasSword || a.attackCooldown > 0 || a.attackTick >= 0 || a.climbTicks > 0
            || a.gripId >= 0) return;
        a.attackTick = 0;
        a.attackCooldown = Rules.ticks(rules.attackSeconds);
        a.hitThisSwing.clear();
        sim.events.add(new GameEvent.Swing(p.id));
    }

    void update(Body p) {
        Actor a = p.actor;
        if (a.attackTick < 0) return;
        if (a.attackTick == Rules.ticks(rules.attackHitAt)) strike(p);
        a.attackTick++;
        if (a.attackTick >= Rules.ticks(0.3)) a.attackTick = -1;
    }

    /** The hit area: the figure's box stretched in the direction it faces. */
    Bounds3D hitBox(Body p) {
        Dir8 f = p.facing;
        double r = f.dx != 0 && f.dy != 0 ? rules.attackReach / Math.sqrt(2) : rules.attackReach;
        Bounds3D b = p.bounds();
        return new Bounds3D(b.minX() + Math.min(0, f.dx * r), b.minY() + Math.min(0, f.dy * r), b.minZ(),
            b.maxX() + Math.max(0, f.dx * r), b.maxY() + Math.max(0, f.dy * r), b.maxZ());
    }

    private void strike(Body p) {
        Bounds3D hb = hitBox(p);
        Actor a = p.actor;
        int before = a.hitThisSwing.size();
        for (Body t : world.bodies.values()) {
            if (t == p || !t.present() || a.hitThisSwing.contains(t.id)) continue;
            if (!hb.intersects(t.bounds(), 1e-6)) continue;
            if ("dragonhead".equals(t.kind)) {
                a.hitThisSwing.add(t.id);
                sim.aiStrikeHead(p, t);
            } else if (t.actor != null && !t.actor.player) {
                a.hitThisSwing.add(t.id);
                if ("dragon".equals(t.kind)) {
                    sim.events.add(new GameEvent.Blocked(p.id, t.id));
                    continue;
                }
                if (!Los.clear(world, p.x, p.y, p.z + p.sz * 0.6, t.x, t.y, t.z + t.sz * 0.5)) continue;
                hitEnemy(p, t, rules.attackDamage);
            }
        }
        if (a.hitThisSwing.size() == before && !a.hitThisSwing.contains(STRUCK)) struckThing(p, hb);
    }

    /** Marks a swing that has already struck a thing, so it is heard once. */
    private static final int STRUCK = -2;

    /**
     * A swing that met no creature may still strike something solid: wood, stone or iron. Only an event for sound
     * and sparks; nothing in the world changes.
     */
    private void struckThing(Body p, Bounds3D hb) {
        Body best = null;
        double bestD = Double.MAX_VALUE;
        for (Body t : world.bodies.values()) {
            if (t == p || !t.present() || t.actor != null || "dragonhead".equals(t.kind)) continue;
            boolean solid = t.layer == org.entos.fairlight.core.model.Layer.SOLID || (t.door != null && t.solidNow());
            if (!solid || !hb.intersects(t.bounds(), 1e-6)) continue;
            double d = Math.hypot(t.x - p.x, t.y - p.y);
            if (d < bestD) { bestD = d; best = t; }
        }
        if (best != null) {
            p.actor.hitThisSwing.add(STRUCK);
            sim.events.add(new GameEvent.Struck(p.id, best.id, materialOf(best)));
            return;
        }
        for (org.entos.fairlight.core.model.Piece piece : world.statics()) {
            if (piece.part() == org.entos.fairlight.core.model.Piece.Part.FLOOR || !hb.intersects(piece.box(), 1e-6)) continue;
            p.actor.hitThisSwing.add(STRUCK);
            sim.events.add(new GameEvent.Struck(p.id, -1, piece.part() == org.entos.fairlight.core.model.Piece.Part.BARS ? "metal" : "stone"));
            return;
        }
    }

    /** What a thing is made of, as the sword hears it. */
    public static String materialOf(Body t) {
        if (t.door != null) return t.door.grille ? "metal" : "wood";
        return switch (t.kind) {
            case "crate", "barrel", "flourcrate", "table", "longtable", "pew", "stool", "cart", "rack", "log", "stump", "basket", "winetun" -> "wood";
            case "anvil", "weight", "ingot", "bell", "brazier", "hook", "lantern" -> "metal";
            default -> "stone";
        };
    }

    void hitEnemy(Body p, Body t, int damage) {
        Actor ta = t.actor;
        int d = Math.min(damage, ta.health);
        ta.health -= d;
        sim.events.add(new GameEvent.Hit(p.id, t.id, d, t.kind));
        ta.stun = Rules.ticks(0.25);
        sim.knockBack(t, p.x, p.y, 0.4);
        if (t.brain != null && (t.brain.state == Brain.State.IDLE || t.brain.state == Brain.State.RETURN)) {
            t.brain.state = Brain.State.CHASE;
            t.brain.lostFor = 0;
        }
        if (ta.health == 0) sim.die(t);
    }
}
