package org.entos.fairlight.testkit;

import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;

import java.util.ArrayList;
import java.util.List;

/**
 * En testspelare. Den ser spelets läge men påverkar det bara genom knapptryck,
 * precis som en människa vid tangentbordet.
 */
public final class Bot {
    public final Harness h;
    public boolean run;

    public Bot(Harness h) { this.h = h; }

    private Body p() { return h.player(); }

    private InputFrame towards(double x, double y, double tol, Button... extra) {
        List<Button> b = new ArrayList<>(List.of(extra));
        double dx = x - p().x, dy = y - p().y;
        if (dx > tol) b.add(Button.RIGHT);
        if (dx < -tol) b.add(Button.LEFT);
        if (dy > tol) b.add(Button.DOWN);
        if (dy < -tol) b.add(Button.UP);
        if (run) b.add(Button.RUN);
        return InputFrame.of(b.toArray(new Button[0]));
    }

    /** Går rakt mot en punkt. Sant om figuren kom fram inom maxTicks. */
    public boolean goTo(double x, double y, int maxTicks, Button... extra) {
        double tol = 0.06;
        for (int i = 0; i < maxTicks; i++) {
            if (Math.abs(x - p().x) <= tol && Math.abs(y - p().y) <= tol) return true;
            h.step(towards(x, y, tol, extra));
        }
        return Math.abs(x - p().x) <= tol && Math.abs(y - p().y) <= tol;
    }

    public Bot walkTo(double x, double y) {
        if (!goTo(x, y, 1200)) {
            throw new AssertionError("kom inte fram till " + x + ", " + y + ", står vid " + p().x + ", " + p().y + ", "
                + p().z + " i " + p().spaceId);
        }
        return this;
    }

    /** Vänder figuren åt ett håll genom ett kort tryck. */
    public Bot face(Dir8 d) {
        List<Button> b = new ArrayList<>();
        if (d.dx > 0) b.add(Button.RIGHT);
        if (d.dx < 0) b.add(Button.LEFT);
        if (d.dy > 0) b.add(Button.DOWN);
        if (d.dy < 0) b.add(Button.UP);
        h.step(InputFrame.of(b.toArray(new Button[0])));
        h.step(InputFrame.NONE);
        return this;
    }

    public Bot tap(Button... b) {
        h.tap(b);
        return this;
    }

    public Bot wait(int ticks) {
        h.idle(ticks);
        return this;
    }

    /** Vänder sig mot ett mål och hugger tills det är dött. Går efter om det flyttar sig. */
    public Bot fight(Body target, int maxTicks) {
        for (int i = 0; i < maxTicks && target.alive && target.actor.health > 0; i++) {
            if (p().actor.health <= 0) throw new AssertionError("testspelaren dog i strid med " + target.kind);
            double dx = target.x - p().x, dy = target.y - p().y;
            double gapX = Math.abs(dx) - (target.sx + p().sx) / 2, gapY = Math.abs(dy) - (target.sy + p().sy) / 2;
            boolean alignedX = Math.abs(dy) < 0.3 && gapX < 0.6, alignedY = Math.abs(dx) < 0.3 && gapY < 0.6;
            if (alignedX || alignedY) {
                Dir8 want = alignedX ? (dx > 0 ? Dir8.E : Dir8.W) : (dy > 0 ? Dir8.S : Dir8.N);
                if (p().facing != want) {
                    face(want);
                    i++;
                } else {
                    h.step(InputFrame.of(Button.ATTACK));
                    h.step(InputFrame.NONE);
                    i++;
                }
            } else {
                // ställ sig i linje med målet längs det led där avståndet är minst
                if (Math.abs(dx) < Math.abs(dy)) h.step(towards(target.x, p().y + Math.signum(dy) * Math.max(0, gapY - 0.3), 0.05));
                else h.step(towards(p().x + Math.signum(dx) * Math.max(0, gapX - 0.3), target.y, 0.05));
            }
        }
        if (target.alive && target.actor.health > 0) {
            throw new AssertionError("hann inte besegra " + target.kind + ", hälsa kvar " + target.actor.health);
        }
        return this;
    }
}
