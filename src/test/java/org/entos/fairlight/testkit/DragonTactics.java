package org.entos.fairlight.testkit;

import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;

import java.util.ArrayList;
import java.util.List;

/**
 * Testspelarens sätt att slåss mot draken: hugg det sänkta huvudet, kliv åt sidan när
 * draken andas in, och spring ur vägen när den hukar inför en rusning.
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

    /** Slåss tills draken är död eller tiden är ute. Sant om draken dog. */
    public boolean fight(int maxTicks) {
        for (int i = 0; i < maxTicks; i++) {
            if (d.actor.health <= 0) return true;
            if (p().actor.health <= 0) throw new AssertionError("testspelaren dog mot draken, drakens hälsa " + d.actor.health);
            tick();
        }
        return d.actor.health <= 0;
    }

    private void tick() {
        Brain br = d.brain;
        boolean entered = br.state != last;
        last = br.state;
        Space s = h.world.spaces.get(d.spaceId);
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
            case CROUCH -> {
                if (entered || !hasTarget) {
                    // ur drakens bana: tvärs mot den riktning draken vänder sig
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
                // håll lagom avstånd framför draken
                double fx = d.x + d.brain.faceX * 4.2, fy = d.y + d.brain.faceY * 4.2;
                if (Math.hypot(p().x - fx, p().y - fy) > 1.0) step(fx, fy, false);
                else h.step(InputFrame.NONE);
            }
            default -> h.step(InputFrame.NONE);
        }
    }

    private void side(double px, double py, double dist, Space s) {
        double ax = p().x + px * dist, ay = p().y + py * dist, bx = p().x - px * dist, by = p().y - py * dist;
        boolean aOk = inside(ax, ay, s) && !nearBody(ax, ay), bOk = inside(bx, by, s) && !nearBody(bx, by);
        if (aOk || !bOk) { tx = ax; ty = ay; } else { tx = bx; ty = by; }
        hasTarget = true;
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

    /** Går till närmaste fria plats intill huvudet och hugger. */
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
