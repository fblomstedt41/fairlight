package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Actor;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.World;

/** Spelarens hugg. Varje hugg träffar ett mål högst en gång. */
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

    /** Träffytan: figurens låda förlängd åt det håll den är vänd. */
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
