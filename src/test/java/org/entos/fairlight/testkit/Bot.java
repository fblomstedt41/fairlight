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

    /**
     * Går längs den räta linjen till en punkt. Figuren kan bara röra sig i åtta riktningar, så
     * knapparna växlas steg för steg för att hålla den på linjen. Sant om den kom fram inom maxTicks.
     */
    public boolean goTo(double x, double y, int maxTicks, Button... extra) {
        double tol = 0.06;
        double sx = p().x, sy = p().y, tdx = x - sx, tdy = y - sy;
        double lastX = Double.NaN, lastY = Double.NaN;
        for (int i = 0; i < maxTicks; i++) {
            double dx = x - p().x, dy = y - p().y;
            boolean needX = Math.abs(dx) > tol, needY = Math.abs(dy) > tol;
            if (!needX && !needY) return true;
            double fx = Math.abs(tdx) < 1e-9 ? 1 : (p().x - sx) / tdx, fy = Math.abs(tdy) < 1e-9 ? 1 : (p().y - sy) / tdy;
            boolean pressX = needX && (!needY || fx <= fy + 0.01), pressY = needY && (!needX || fy <= fx + 0.01);
            // står figuren still är ett led spärrat: tryck då åt alla håll som behövs
            if (p().x == lastX && p().y == lastY) {
                pressX = needX;
                pressY = needY;
            }
            lastX = p().x;
            lastY = p().y;
            List<Button> b = new ArrayList<>(List.of(extra));
            if (pressX) b.add(dx > 0 ? Button.RIGHT : Button.LEFT);
            if (pressY) b.add(dy > 0 ? Button.DOWN : Button.UP);
            if (run) b.add(Button.RUN);
            h.step(InputFrame.of(b.toArray(new Button[0])));
        }
        return Math.abs(x - p().x) <= tol && Math.abs(y - p().y) <= tol;
    }

    /**
     * Går till en punkt. Är vägen rak och fri går figuren rakt. Annars söks en väg runt hindren
     * på samma höjd. Finns ingen sådan väg, som i en trappa, går figuren rakt ändå.
     */
    public Bot walkTo(double x, double y) {
        if (!clearLine(p().x, p().y, x, y)) {
            for (int attempt = 0; attempt < 3; attempt++) {
                java.util.List<double[]> path = route(x, y);
                if (path == null) break;
                boolean ok = true;
                for (double[] wp : path) {
                    if (!goTo(wp[0], wp[1], 240)) { ok = false; break; }
                }
                if (ok && goTo(x, y, 240)) return this;
            }
        }
        if (!goTo(x, y, 1200)) {
            throw new AssertionError("kom inte fram till " + x + ", " + y + ", står vid " + p().x + ", " + p().y + ", "
                + p().z + " i " + p().spaceId);
        }
        return this;
    }

    /** Går rakt mot en punkt utan att söka väg. Används i trappor, där höjden ändras på vägen. */
    public Bot straightTo(double x, double y) {
        if (!goTo(x, y, 1200)) {
            throw new AssertionError("kom inte rakt fram till " + x + ", " + y + ", står vid " + p().x + ", " + p().y
                + ", " + p().z + " i " + p().spaceId);
        }
        return this;
    }

    private boolean standable(double x, double y) {
        Body b = p();
        org.entos.fairlight.core.geom.Bounds3D box = org.entos.fairlight.core.geom.Bounds3D.ofCentre(x, y, b.z, b.sx, b.sy, b.sz);
        if (!h.sim.mover.free(b, box)) return false;
        return h.sim.mover.sweep(b, box, org.entos.fairlight.core.geom.Axis.Z, -0.3, null).box != null;
    }

    private boolean clearLine(double x0, double y0, double x1, double y1) {
        double d = Math.hypot(x1 - x0, y1 - y0);
        int n = Math.max(1, (int) Math.ceil(d / 0.1));
        for (int i = 1; i <= n; i++) {
            if (!standable(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n)) return false;
        }
        return true;
    }

    /** Kortaste vägen runt hinder på figurens höjd, som en lista hållpunkter. Null om ingen finns. */
    private java.util.List<double[]> route(double gx, double gy) {
        double step = 0.25;
        double ox = Math.min(p().x, gx) - 8, oy = Math.min(p().y, gy) - 8;
        int w = (int) ((Math.abs(p().x - gx) + 16) / step) + 1, hgt = (int) ((Math.abs(p().y - gy) + 16) / step) + 1;
        int sx = (int) Math.round((p().x - ox) / step), sy = (int) Math.round((p().y - oy) / step);
        int tx = (int) Math.round((gx - ox) / step), ty = (int) Math.round((gy - oy) / step);
        int[] prev = new int[w * hgt];
        double[] cost = new double[w * hgt];
        java.util.Arrays.fill(prev, -2);
        java.util.Arrays.fill(cost, Double.MAX_VALUE);
        java.util.PriorityQueue<double[]> open = new java.util.PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        int start = sy * w + sx, goal = ty * w + tx;
        cost[start] = 0;
        prev[start] = -1;
        open.add(new double[] { 0, start });
        java.util.Map<Integer, Boolean> ok = new java.util.HashMap<>();
        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }, { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } };
        boolean found = false;
        while (!open.isEmpty()) {
            double[] top = open.poll();
            int cur = (int) top[1];
            if (cur == goal) { found = true; break; }
            int cx = cur % w, cy = cur / w;
            for (int[] d : dirs) {
                int nx = cx + d[0], ny = cy + d[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= hgt) continue;
                int ni = ny * w + nx;
                double wx = ox + nx * step, wy = oy + ny * step;
                boolean pass = ni == goal || ok.computeIfAbsent(ni, k -> standable(wx, wy));
                if (!pass) continue;
                if (d[0] != 0 && d[1] != 0) {
                    int a = cy * w + nx, b2 = ny * w + cx;
                    double ax = ox + nx * step, ay = oy + cy * step, bx = ox + cx * step, by = oy + ny * step;
                    if (!ok.computeIfAbsent(a, k -> standable(ax, ay)) || !ok.computeIfAbsent(b2, k -> standable(bx, by))) continue;
                }
                double nc = cost[cur] + Math.hypot(d[0], d[1]);
                if (nc < cost[ni]) {
                    cost[ni] = nc;
                    prev[ni] = cur;
                    open.add(new double[] { nc + Math.hypot(tx - nx, ty - ny), ni });
                }
            }
        }
        if (!found) return null;
        java.util.LinkedList<double[]> path = new java.util.LinkedList<>();
        for (int c = prev[goal]; c >= 0 && c != start; c = prev[c]) path.addFirst(new double[] { ox + (c % w) * step, oy + (c / w) * step });
        // behåll bara hörnen
        java.util.List<double[]> out = new java.util.ArrayList<>();
        double[] from = { p().x, p().y };
        for (int i = 0; i < path.size(); i++) {
            double[] next = i + 1 < path.size() ? path.get(i + 1) : new double[] { gx, gy };
            if (!clearLine(from[0], from[1], next[0], next[1])) {
                out.add(path.get(i));
                from = path.get(i);
            }
        }
        return out;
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

    /** Går fram till en sak, vänder sig mot den och trycker Använd. Sant om saken togs. */
    public boolean pickUp(Body it) {
        if (!it.present()) throw new AssertionError("saken finns inte i världen: " + it.kind);
        org.entos.fairlight.core.sim.MoveResolver mover = h.sim.mover;
        Dir8[] faces = { Dir8.W, Dir8.E, Dir8.N, Dir8.S };
        for (double reach : new double[] { 0.3, 0.45, 0.55 }) {
            double[][] spots = {
                { it.x + it.sx / 2 + p().sx / 2 + reach, it.y }, { it.x - it.sx / 2 - p().sx / 2 - reach, it.y },
                { it.x, it.y + it.sy / 2 + p().sy / 2 + reach }, { it.x, it.y - it.sy / 2 - p().sy / 2 - reach } };
            Integer[] order = { 0, 1, 2, 3 };
            java.util.Arrays.sort(order, java.util.Comparator.comparingDouble(i -> Math.hypot(spots[i][0] - p().x, spots[i][1] - p().y)));
            for (int i : order) {
                org.entos.fairlight.core.geom.Bounds3D box = org.entos.fairlight.core.geom.Bounds3D.ofCentre(
                    spots[i][0], spots[i][1], p().z, p().sx, p().sy, p().sz);
                if (!mover.free(p(), box) || !standable(spots[i][0], spots[i][1])) continue;
                try {
                    walkTo(spots[i][0], spots[i][1]);
                } catch (AssertionError e) {
                    continue;
                }
                face(faces[i]);
                // andra saker kan ligga närmare: tryck tills den här är tagen eller inget mer händer
                for (int k = 0; k < 4 && it.present(); k++) {
                    int before = h.events.size();
                    tap(Button.USE);
                    if (h.events.size() == before) break;
                }
                if (!it.present()) return true;
            }
        }
        // sista försök: gå rakt på saken
        goTo(it.x, it.y, 300);
        tap(Button.USE);
        return !it.present();
    }

    public Bot take(Body it) {
        if (!pickUp(it)) {
            throw new AssertionError("kunde inte ta " + it.kind + " vid " + it.x + ", " + it.y + ", " + it.z
                + ", står vid " + p().x + ", " + p().y + ", " + p().z);
        }
        return this;
    }

    /** Äter eller dricker tills hälsan är minst så hög, så länge det finns något att äta. */
    public Bot eatUpTo(int health) {
        Button[] slots = { Button.SLOT1, Button.SLOT2, Button.SLOT3, Button.SLOT4, Button.SLOT5 };
        for (int round = 0; round < 6 && p().actor.health < health; round++) {
            int[] s = h.world.inventory.slots;
            int pick = -1;
            for (int i = 0; i < s.length; i++) {
                if (s[i] < 0) continue;
                Body it = h.world.bodies.get(s[i]);
                if (it.item != null && it.item.type == org.entos.fairlight.core.model.Item.Type.FOOD) { pick = i; break; }
            }
            if (pick < 0) break;
            tap(slots[pick]);
            tap(Button.EAT);
        }
        return this;
    }

    /** Väljer platsen där en buren sak ligger. */
    public Bot select(Body it) {
        Button[] slots = { Button.SLOT1, Button.SLOT2, Button.SLOT3, Button.SLOT4, Button.SLOT5 };
        int[] s = h.world.inventory.slots;
        for (int i = 0; i < s.length; i++) if (s[i] == it.id) return tap(slots[i]);
        throw new AssertionError("bär inte " + it.kind);
    }
}
