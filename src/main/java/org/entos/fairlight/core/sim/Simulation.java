package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Axis;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Actor;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Opening;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.Wall;
import org.entos.fairlight.core.model.World;

import java.util.ArrayList;
import java.util.List;

/** Spelets regler. Ett anrop till step är ett steg om 1/60 sekund. */
public final class Simulation {
    private static final double EPS = Bounds3D.EPS;
    /** Hur långt på var sida om en dörröppning som knuffbara saker inte får ställas. */
    private static final double DOOR_ZONE = 0.75;

    public final World world;
    public final Rules rules;
    public final MoveResolver mover;
    final List<GameEvent> events = new ArrayList<>();
    InputFrame prev = InputFrame.NONE;
    private final Actions actions;
    private final Combat combat;
    private final Ai ai;
    private List<Bounds3D> doorZones;

    public Simulation(World world, Rules rules) {
        this.world = world;
        this.rules = rules;
        this.mover = new MoveResolver(world);
        this.actions = new Actions(this);
        this.combat = new Combat(this);
        this.ai = new Ai(this);
    }

    public Simulation(World world) { this(world, new Rules()); }

    public InputFrame previousInput() { return prev; }

    /** What the player's Use button would act on now, or null. Only looks; changes nothing. */
    public Body useTarget() {
        Body p = world.player();
        if (p == null || !p.alive || p.actor == null || p.actor.health <= 0) return null;
        Body t = actions.target(p);
        if (t != null && (t.door != null || "well".equals(t.kind)) && p.grounded && pushableAhead(p) != null) return null;
        return t;
    }

    public void setPreviousInput(InputFrame in) { prev = in; }

    public StepResult step(InputFrame in) {
        events.clear();
        world.tick++;
        Body p = world.player();
        if (p != null && p.alive) {
            if (p.actor.health > 0 && !world.won) playerIntent(p, in);
            else p.vx = p.vy = 0;
        }
        ai.update();
        if (p != null && p.alive) combat.update(p);
        for (Body b : world.bodies.values()) physics(b);
        Mechanisms.update(world, events);
        for (Body b : world.bodies.values()) {
            if (b.present() && !b.fixed) Membership.update(world, rules, b, events);
        }
        for (Body b : world.bodies.values()) {
            Actor a = b.actor;
            if (a == null) continue;
            if (a.invulnerable > 0) a.invulnerable--;
            if (a.attackCooldown > 0) a.attackCooldown--;
            if (a.stun > 0) a.stun--;
        }
        prev = in;
        return new StepResult(world.tick, List.copyOf(events));
    }

    // ---- spelarens avsikt -------------------------------------------------

    private static final Button[] SLOTS = { Button.SLOT1, Button.SLOT2, Button.SLOT3, Button.SLOT4, Button.SLOT5 };

    private void playerIntent(Body p, InputFrame in) {
        Actor a = p.actor;
        if (a.climbTicks > 0) return;
        if (a.stun > 0) {
            p.vx = p.vy = 0;
            return;
        }
        for (int i = 0; i < SLOTS.length && i < world.inventory.slots.length; i++) {
            if (in.pressed(SLOTS[i], prev)) world.inventory.selected = i;
        }
        if (!in.has(Button.USE)) a.useSpent = false;
        if (in.pressed(Button.USE, prev) && actions.use(p, p.grounded && pushableAhead(p) != null)) a.useSpent = true;
        if (in.pressed(Button.DROP, prev)) actions.drop(p);
        if (in.pressed(Button.EAT, prev)) actions.eat(p);

        Body grip = null;
        if (in.has(Button.USE) && !a.useSpent && p.grounded) grip = pushableAhead(p);
        a.gripId = grip != null ? grip.id : -1;

        int dx = (in.has(Button.RIGHT) ? 1 : 0) - (in.has(Button.LEFT) ? 1 : 0);
        int dy = (in.has(Button.DOWN) ? 1 : 0) - (in.has(Button.UP) ? 1 : 0);
        boolean loaded = isLoaded();
        if (grip != null) {
            Dir8 f = p.facing.cardinal();
            p.facing = f;
            int along = dx * f.dx + dy * f.dy;
            double speed = pushSpeed(grip);
            p.vx = f.dx * along * speed;
            p.vy = f.dy * along * speed;
        } else if (dx != 0 || dy != 0) {
            double speed = in.has(Button.RUN) && !loaded ? rules.runSpeed : rules.walkSpeed;
            double len = Math.sqrt(dx * dx + dy * dy);
            p.vx = dx / len * speed;
            p.vy = dy / len * speed;
            p.facing = Dir8.of(dx, dy, p.facing);
        } else {
            p.vx = 0;
            p.vy = 0;
        }
        if (in.pressed(Button.JUMP, prev) && p.grounded && grip == null) {
            if (!tryClimb(p, loaded)) {
                p.vz = loaded ? rules.jumpSpeedLoaded : rules.jumpSpeed;
                p.grounded = false;
                events.add(new GameEvent.Jumped(p.id));
            }
        }
        if (in.pressed(Button.ATTACK, prev)) combat.startSwing(p);
    }

    boolean isLoaded() { return world.inventory.carriedKg(world) > rules.loadedKg + EPS; }

    boolean pushable(Body b) {
        return b.present() && !b.fixed && b.layer == Layer.SOLID && b.door == null && b.actor == null
            && b.massKg <= rules.pushMaxKg + EPS;
    }

    double pushSpeed(Body b) {
        return b.massKg > rules.pushHeavyFromKg + EPS ? rules.pushSpeedHeavy : rules.pushSpeedLight;
    }

    private Body pushableAhead(Body p) {
        Dir8 f = p.facing.cardinal();
        Axis axis = f.dx != 0 ? Axis.X : Axis.Y;
        int sign = f.dx != 0 ? f.dx : f.dy;
        MoveResolver.Hit h = mover.sweep(p, axis, sign * 0.12);
        return h.body != null && pushable(h.body) ? h.body : null;
    }

    /** Försöker klättra upp på en kant rakt framför figuren. */
    private boolean tryClimb(Body p, boolean loaded) {
        double max = loaded ? rules.climbHeightLoaded : rules.climbHeight;
        Dir8 f = p.facing;
        Axis[] axes = { Axis.X, Axis.Y };
        int[] signs = { f.dx, f.dy };
        for (int i = 0; i < 2; i++) {
            if (signs[i] == 0) continue;
            Axis axis = axes[i];
            MoveResolver.Hit h = mover.sweep(p, axis, signs[i] * 0.2);
            if (h.box == null) continue;
            double rise = h.box.maxZ() - p.z;
            if (rise <= rules.stepHeight + EPS || rise > max + EPS) continue;
            double own = axis == Axis.X ? p.sx : p.sy;
            double forward = h.allowed + signs[i] * (own / 2 + Math.min(own, h.box.size(axis)) / 2);
            Bounds3D lifted = p.bounds().translate(0, 0, rise);
            Bounds3D target = lifted.translate(axis, forward);
            if (!mover.free(p, lifted) || !mover.free(p, target)) continue;
            Actor a = p.actor;
            a.climbTicks = Rules.ticks(rules.climbSeconds);
            a.climbFromZ = p.z;
            a.climbToZ = p.z + rise;
            a.climbToX = p.x + (axis == Axis.X ? forward : 0);
            a.climbToY = p.y + (axis == Axis.Y ? forward : 0);
            p.vx = p.vy = p.vz = 0;
            return true;
        }
        return false;
    }

    private void climbStep(Body b) {
        Actor a = b.actor;
        int total = Rules.ticks(rules.climbSeconds);
        int half = total / 2;
        a.climbTicks--;
        int done = total - a.climbTicks;
        if (done <= half) {
            b.z = a.climbFromZ + (a.climbToZ - a.climbFromZ) * done / half;
        } else {
            b.z = a.climbToZ;
            double left = a.climbTicks;
            b.x += (a.climbToX - b.x) / (left + 1);
            b.y += (a.climbToY - b.y) / (left + 1);
        }
        if (a.climbTicks == 0) {
            b.x = a.climbToX;
            b.y = a.climbToY;
            b.z = a.climbToZ;
            b.grounded = true;
            b.airPeakZ = b.z;
            b.vz = 0;
            events.add(new GameEvent.Climbed(b.id));
        }
    }

    // ---- rörelse ----------------------------------------------------------

    private void physics(Body b) {
        if (!b.present() || b.fixed) return;
        Actor a = b.actor;
        if (a != null && a.climbTicks > 0) {
            climbStep(b);
            return;
        }
        boolean wasGrounded = b.grounded;
        double x0 = b.x, y0 = b.y;
        boolean actor = b.layer == Layer.ACTOR;
        double vx = b.vx, vy = b.vy;
        if (a != null && a.kbTicks > 0) {
            a.kbTicks--;
            vx = a.kbVx;
            vy = a.kbVy;
        }
        if (vx != 0) moveHorizontal(b, Axis.X, vx * Rules.DT, actor);
        if (vy != 0) moveHorizontal(b, Axis.Y, vy * Rules.DT, actor);

        if (actor && wasGrounded && b.vz <= 0) {
            MoveResolver.Hit snap = mover.sweep(b, Axis.Z, -(rules.stepHeight + 0.02));
            if (snap.box != null) {
                b.z += snap.allowed;
                b.vz = 0;
                ground(b, snap);
                footsteps(b, x0, y0);
                return;
            }
        }
        b.vz -= rules.gravity * Rules.DT;
        double dz = b.vz * Rules.DT;
        MoveResolver.Hit h = mover.move(b, Axis.Z, dz);
        if (h.box != null) {
            if (dz < 0) land(b, h, wasGrounded);
            b.vz = 0;
        } else {
            b.grounded = false;
            b.supportId = -1;
        }
        if (!b.grounded) b.airPeakZ = Math.max(b.airPeakZ, b.z);
    }

    private static double pos(Body b, Axis axis) { return axis == Axis.X ? b.x : b.y; }

    private void moveHorizontal(Body b, Axis axis, double d, boolean actor) {
        double before = pos(b, axis);
        MoveResolver.Hit h = actor ? mover.moveActor(b, axis, d, rules.stepHeight) : mover.move(b, axis, d);
        if (!actor) {
            if (h.box != null) {
                if (axis == Axis.X) b.vx = 0; else b.vy = 0;
            }
            return;
        }
        Actor a = b.actor;
        if (a == null || !a.player) return;
        if (h.box != null && h.body != null && b.grounded && pushable(h.body)) {
            double rest = d - h.allowed;
            double cap = pushSpeed(h.body) * Rules.DT;
            double want = Math.signum(rest) * Math.min(Math.abs(rest), cap);
            if (h.body.massKg + riderMass(h.body) <= rules.pushMaxKg + EPS) {
                double moved = shove(h.body, axis, want);
                if (moved != 0) {
                    mover.move(b, axis, moved);
                    if (a.pushTicks++ % 20 == 0) events.add(new GameEvent.Pushed(b.id, h.body.id, h.body.surface));
                }
            }
        }
        if (a.gripId >= 0) {
            Body g = world.bodies.get(a.gripId);
            double delta = pos(b, axis) - before;
            double toGrip = pos(g, axis) - pos(b, axis);
            if (delta != 0 && Math.signum(delta) != Math.signum(toGrip)
                && g.massKg + riderMass(g) <= rules.pushMaxKg + EPS) {
                double moved = shove(g, axis, delta);
                if (moved != 0 && a.pushTicks++ % 20 == 0) events.add(new GameEvent.Pushed(b.id, g.id, g.surface));
            }
        }
    }

    private double riderMass(Body b) {
        double sum = 0;
        for (Body r : world.bodies.values()) {
            if (r.present() && !r.fixed && r.supportId == b.id) sum += r.massKg;
        }
        return sum;
    }

    /**
     * Flyttar en knuffbar sak längs ett led så långt det går. Saken stannar i sitt utrymme
     * och utanför dörröppningar. Det som står på den följer med. Ger tillbaka faktisk förflyttning.
     */
    double shove(Body b, Axis axis, double d) {
        if (d == 0) return 0;
        Bounds3D bb = b.bounds();
        MoveResolver.Hit h = mover.sweep(b, axis, d);
        double allowed = h.allowed;
        Space s = world.spaces.get(b.spaceId);
        if (s != null) {
            double lo = (axis == Axis.X ? s.minX : s.minY) + Wall.T / 2, hi = (axis == Axis.X ? s.maxX : s.maxY) - Wall.T / 2;
            if (allowed > 0 && bb.max(axis) <= hi + EPS) allowed = Math.min(allowed, Math.max(0, hi - bb.max(axis)));
            if (allowed < 0 && bb.min(axis) >= lo - EPS) allowed = Math.max(allowed, Math.min(0, lo - bb.min(axis)));
        }
        Axis o1 = axis == Axis.X ? Axis.Y : Axis.X;
        for (Bounds3D zone : doorZones()) {
            if (!bb.overlapsOn(o1, zone, EPS) || !bb.overlapsOn(Axis.Z, zone, EPS)) continue;
            if (allowed > 0) {
                double gap = zone.min(axis) - bb.max(axis);
                if (gap >= -EPS && gap < allowed) allowed = Math.max(0, gap);
            } else {
                double gap = zone.max(axis) - bb.min(axis);
                if (gap <= EPS && gap > allowed) allowed = Math.min(0, gap);
            }
        }
        if (allowed == 0) return 0;
        MoveResolver.shift(b, axis, allowed);
        for (Body r : world.bodies.values()) {
            if (r.present() && !r.fixed && r.supportId == b.id) mover.move(r, axis, allowed);
        }
        return allowed;
    }

    private List<Bounds3D> doorZones() {
        if (doorZones == null) {
            doorZones = new ArrayList<>();
            for (Wall w : world.walls) {
                for (Opening o : w.openings) {
                    if (o.kind != Opening.Kind.DOOR && o.kind != Opening.Kind.DOORWAY) continue;
                    doorZones.add(w.alongX
                        ? new Bounds3D(o.from, w.at - DOOR_ZONE, o.z0, o.to, w.at + DOOR_ZONE, o.z1)
                        : new Bounds3D(w.at - DOOR_ZONE, o.from, o.z0, w.at + DOOR_ZONE, o.to, o.z1));
                }
            }
        }
        return doorZones;
    }

    private void ground(Body b, MoveResolver.Hit h) {
        b.grounded = true;
        b.supportId = h.body != null ? h.body.id : -1;
        if (h.body != null) b.surface = h.body.kind;
        else if (h.piece != null && h.piece.space() != null) b.surface = h.piece.space().floor;
        else b.surface = "stone";
        b.airPeakZ = b.z;
    }

    private void land(Body b, MoveResolver.Hit h, boolean wasGrounded) {
        double fall = b.airPeakZ - b.z;
        ground(b, h);
        if (b.actor == null) {
            b.vx = 0;
            b.vy = 0;
        }
        if (!wasGrounded && fall > 0.05) {
            events.add(new GameEvent.Landed(b.id, fall, b.surface));
            if (b.actor != null && fall > rules.fallSafe + EPS) {
                int dmg = fall >= rules.fallFatal ? b.actor.health
                    : (int) Math.ceil((fall - rules.fallSafe) * rules.fallDamagePerUnit - 1e-9);
                hurt(b, dmg, "fall");
            }
        }
    }

    private void footsteps(Body b, double x0, double y0) {
        if (b.actor == null) return;
        double d = Math.sqrt((b.x - x0) * (b.x - x0) + (b.y - y0) * (b.y - y0));
        if (d < EPS) return;
        b.actor.stepDistance += d;
        if (b.actor.stepDistance >= 0.8) {
            b.actor.stepDistance = 0;
            events.add(new GameEvent.Footstep(b.id, b.surface));
        }
    }

    void aiStrikeHead(Body attacker, Body head) { ai.strikeHead(attacker, head); }

    // ---- skada ------------------------------------------------------------

    /** Drar hälsa från en figur. Ger tillbaka den skada som faktiskt togs. */
    int hurt(Body b, int damage, String cause) {
        Actor a = b.actor;
        if (a == null || damage <= 0 || a.health <= 0) return 0;
        if (a.invulnerable > 0 && !"fall".equals(cause)) return 0;
        int d = Math.min(damage, a.health);
        a.health -= d;
        events.add(new GameEvent.Hurt(b.id, d, cause));
        if (a.player) a.invulnerable = Rules.ticks(rules.invulnerableSeconds);
        if (a.health == 0) die(b);
        return d;
    }

    /** Ger en figur en knuff bort från en punkt. */
    void knockBack(Body b, double fromX, double fromY, double distance) {
        double dx = b.x - fromX, dy = b.y - fromY, len = Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-9) { dx = 0; dy = 1; len = 1; }
        int ticks = 6;
        b.actor.kbTicks = ticks;
        b.actor.kbVx = dx / len * distance / (ticks * Rules.DT);
        b.actor.kbVy = dy / len * distance / (ticks * Rules.DT);
    }

    void die(Body b) {
        events.add(new GameEvent.Died(b.id, b.kind));
        if (b.actor.player) {
            b.vx = b.vy = 0;
            events.add(new GameEvent.PlayerDied());
            return;
        }
        b.alive = false;
        // det fienden bar faller till marken
        for (Body it : world.bodies.values()) {
            if (it.alive && it.heldBy == b.id) {
                it.heldBy = -1;
                it.x = b.x;
                it.y = b.y;
                it.z = b.z;
                it.vx = it.vy = it.vz = 0;
                it.grounded = false;
                it.airPeakZ = it.z;
                it.spaceId = b.spaceId;
            }
        }
        if (b.name != null && b.name.equals(world.winBody)) {
            world.won = true;
            events.add(new GameEvent.Won());
        }
    }
}
