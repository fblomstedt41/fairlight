package org.entos.fairlight.testkit;

import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.sim.DragonReach;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;

import java.util.ArrayList;
import java.util.List;

/**
 * How the test player fights the dragon: strike the lowered head, step aside when the
 * dragon breathes in, run out of the way when it crouches before a charge, and run straight out
 * of the line when it flies over, away from where it lands.
 */
public final class DragonTactics {
    private final Harness h;
    private final Body d, head;
    private Brain.State last;
    private double tx, ty;
    private boolean hasTarget;

    public DragonTactics(Harness h, Body dragon) {
        this.h = h;
        this.d = dragon;
        this.head = h.world.bodies.get(dragon.brain.headId);
    }

    private Body p() { return h.player(); }

    /** Fights until the dragon is dead or time runs out. True if the dragon died. */
    public boolean fight(int maxTicks) {
        for (int i = 0; i < maxTicks; i++) {
            if (d.actor.health <= 0) return true;
            if (p().actor.health <= 0) throw new AssertionError("the test player died, dragon health " + d.actor.health);
            tick();
        }
        return d.actor.health <= 0;
    }

    private void tick() {
        Brain br = d.brain;
        boolean entered = br.state != last;
        last = br.state;
        Space s = h.world.spaces.get(d.spaceId);
        if (dodgeLimbs(s)) {
            hasTarget = false;
            return;
        }
        switch (br.state) {
            case SLEEP, REST, STUNNED -> strike();
            case INHALE -> {
                if (entered || !hasTarget) {
                    double ax = br.aimX - head.x, ay = br.aimY - head.y, al = Math.max(1e-6, Math.hypot(ax, ay));
                    side(-ay / al, ax / al, 2.4, s);
                }
                runTo();
            }
            case FIRE, CHARGE -> runTo();
            case TAKEOFF -> {
                // stand still while it rises: its line will run through where she stands
                hasTarget = false;
                if (nearBody(p().x, p().y)) step(p().x + (p().x >= d.x ? 1 : -1) * 2, p().y, true);
                else h.step(InputFrame.NONE);
            }
            case HOVER, STRAFE, LAND -> {
                if (entered && br.state == Brain.State.HOVER || !hasTarget) outOfLine(s);
                runTo();
            }
            case CROUCH -> {
                if (entered || !hasTarget) {
                    // out of the dragon's path: across the direction the dragon turns to
                    double dx = p().x - d.x, dy = p().y - d.y;
                    boolean alongX = Math.abs(dx) >= Math.abs(dy);
                    double off = alongX ? p().y - d.y : p().x - d.x;
                    double need = 2.6;
                    double sign = off >= 0 ? 1 : -1;
                    double want = (alongX ? d.y : d.x) + sign * need;
                    double lo = (alongX ? s.minY : s.minX) + 0.8, hi = (alongX ? s.maxY : s.maxX) - 0.8;
                    if (want < lo || want > hi) want = (alongX ? d.y : d.x) - sign * need;
                    tx = alongX ? p().x : want;
                    ty = alongX ? want : p().y;
                    hasTarget = true;
                }
                runTo();
            }
            case AIM, TURN -> {
                hasTarget = false;
                // keep a fair distance in front of the dragon, out of reach of the claw
                double[] at = world(4.6, 0);
                if (!inside(at[0], at[1], s)) at = world(1.0, (sideOf() >= 0 ? 1 : -1) * 3.2);
                if (Math.hypot(p().x - at[0], p().y - at[1]) > 0.3) step(at[0], at[1], false);
                else h.step(InputFrame.NONE);
            }
            default -> h.step(InputFrame.NONE);
        }
    }

    /** Out of the line of the pass, sideways by at least 1.8, on a side with room and away from where it lands. */
    private void outOfLine(Space s) {
        Brain br = d.brain;
        double lx = br.flyX1 - br.flyX0, ly = br.flyY1 - br.flyY0, l = Math.max(1e-6, Math.hypot(lx, ly));
        double nx = -ly / l, ny = lx / l;
        double off = (p().x - br.flyX0) * nx + (p().y - br.flyY0) * ny, sign = off >= 0 ? 1 : -1;
        double need = 2.3 - Math.abs(off);
        double best = Double.MAX_VALUE;
        for (double sg : new double[] { sign, -sign }) {
            double go = sg == sign ? Math.max(0.3, need) : 2.3 + Math.abs(off);
            double x = p().x + nx * sg * go, y = p().y + ny * sg * go;
            boolean landing = Math.abs(x - br.flyX1) < d.sx / 2 + 0.9 && Math.abs(y - br.flyY1) < d.sy / 2 + 0.9;
            if (!inside(x, y, s) || landing) continue;
            double cost = go + (sg == sign ? 0 : 0.5);
            if (cost < best) { best = cost; tx = x; ty = y; }
        }
        if (best == Double.MAX_VALUE) {
            // no room to the sides: run back along the line, away from the landing
            tx = br.flyX0 - lx / l * 1.5;
            ty = br.flyY0 - ly / l * 1.5;
        }
        hasTarget = true;
    }

    private void side(double px, double py, double dist, Space s) {
        double ax = p().x + px * dist, ay = p().y + py * dist, bx = p().x - px * dist, by = p().y - py * dist;
        boolean aOk = inside(ax, ay, s) && !nearBody(ax, ay) && !inReach(ax, ay),
            bOk = inside(bx, by, s) && !nearBody(bx, by) && !inReach(bx, by);
        if (aOk || !bOk) { tx = ax; ty = ay; } else { tx = bx; ty = by; }
        hasTarget = true;
    }

    /** The point u ahead of the dragon's middle and v to its left, in world coordinates. */
    private double[] world(double u, double v) {
        int fx = d.brain.faceX, fy = d.brain.faceY;
        return new double[] { d.x + u * fx - v * fy, d.y + u * fy + v * fx };
    }

    private double ahead(double x, double y) { return (x - d.x) * d.brain.faceX + (y - d.y) * d.brain.faceY; }

    private double sideOf() { return -(p().x - d.x) * d.brain.faceY + (p().y - d.y) * d.brain.faceX; }

    /** True if a player standing at x, y would be within reach of the claw or the tail, with a little margin. */
    private boolean inReach(double x, double y) {
        double u = ahead(x, y), v = -(x - d.x) * d.brain.faceY + (y - d.y) * d.brain.faceX, half = p().sx / 2 + 0.15;
        boolean claw = u + half > d.sx / 2 && u - half < d.sx / 2 + 2.0 && Math.abs(v) - half < 1.4;
        boolean tail = u < -1.0 + 0.3 && Math.hypot(x - d.x, y - d.y) <= 3.0 + d.sx / 2 + 0.3;
        return claw || tail;
    }

    /**
     * While the dragon's head is up, its claw sweeps the ground in front and its tail the ground behind. Runs out of
     * reach when standing there, sideways if it can, since that also leaves the line of the fire. True if it moved.
     */
    private boolean dodgeLimbs(Space s) {
        if (!DragonReach.headUp(d.brain) || !inReach(p().x, p().y)) return false;
        double u = ahead(p().x, p().y), v = sideOf(), sign = v >= 0 ? 1 : -1;
        double[][] exits = u > 0
            ? new double[][] { { u, sign * 2.2, 0 }, { u, -sign * 2.2, 0.4 }, { 4.1, v, 0.6 } }
            : new double[][] { { -0.6, sign * 2.5, 0 }, { -0.6, -sign * 2.5, 0.4 }, { u * 5.3 / Math.max(0.5, Math.hypot(u, v)), v * 5.3 / Math.max(0.5, Math.hypot(u, v)), 0.2 } };
        double best = Double.MAX_VALUE, bx = 0, by = 0;
        for (double[] e : exits) {
            double[] at = world(e[0], e[1]);
            if (!inside(at[0], at[1], s) || nearBody(at[0], at[1])) continue;
            double cost = Math.hypot(at[0] - p().x, at[1] - p().y) + e[2];
            if (cost < best) { best = cost; bx = at[0]; by = at[1]; }
        }
        if (best == Double.MAX_VALUE) return false;
        step(bx, by, true);
        return true;
    }

    private boolean inside(double x, double y, Space s) {
        return x > s.minX + 0.8 && x < s.maxX - 0.8 && y > s.minY + 0.8 && y < s.maxY - 0.8;
    }

    private boolean nearBody(double x, double y) {
        return Math.abs(x - d.x) < d.sx / 2 + 0.6 && Math.abs(y - d.y) < d.sy / 2 + 0.6;
    }

    private void runTo() {
        if (!hasTarget || Math.hypot(tx - p().x, ty - p().y) < 0.1) h.step(InputFrame.NONE);
        else step(tx, ty, true);
    }

    private void step(double x, double y, boolean run) {
        List<Button> b = new ArrayList<>();
        double dx = x - p().x, dy = y - p().y, tol = 0.05;
        if (dx > tol) b.add(Button.RIGHT);
        if (dx < -tol) b.add(Button.LEFT);
        if (dy > tol) b.add(Button.DOWN);
        if (dy < -tol) b.add(Button.UP);
        if (run) b.add(Button.RUN);
        h.step(InputFrame.of(b.toArray(new Button[0])));
    }

    /** Walks to the nearest free spot next to the head and strikes. */
    private void strike() {
        hasTarget = false;
        double reach = 0.5 + 0.25 + 0.15;
        double[][] spots = { { head.x, head.y + reach }, { head.x, head.y - reach }, { head.x + reach, head.y }, { head.x - reach, head.y } };
        Dir8[] faces = { Dir8.N, Dir8.S, Dir8.W, Dir8.E };
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < spots.length; i++) {
            if (nearBodyTight(spots[i][0], spots[i][1])) continue;
            double dd = Math.hypot(spots[i][0] - p().x, spots[i][1] - p().y);
            if (dd < bd) { bd = dd; best = i; }
        }
        if (best < 0) { h.step(InputFrame.NONE); return; }
        if (bd > 0.12) { step(spots[best][0], spots[best][1], true); return; }
        if (p().facing != faces[best]) {
            Dir8 f = faces[best];
            List<Button> b = new ArrayList<>();
            if (f.dx > 0) b.add(Button.RIGHT);
            if (f.dx < 0) b.add(Button.LEFT);
            if (f.dy > 0) b.add(Button.DOWN);
            if (f.dy < 0) b.add(Button.UP);
            h.step(InputFrame.of(b.toArray(new Button[0])));
            return;
        }
        h.step(h.world.tick % 2 == 0 ? InputFrame.of(Button.ATTACK) : InputFrame.NONE);
    }

    private boolean nearBodyTight(double x, double y) {
        return Math.abs(x - d.x) < d.sx / 2 + 0.26 && Math.abs(y - d.y) < d.sy / 2 + 0.26;
    }
}
