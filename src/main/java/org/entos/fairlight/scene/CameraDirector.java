package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;

/**
 * Bestämmer kamerans läge och zoom utifrån vad som måste synas: utrymmet figuren står i,
 * figuren själv och stora varelser i närheten. Kameran glider mjukt mot målet.
 */
public final class CameraDirector {
    public static final double MIN_ZOOM = 0.5;
    /** En varelse räknas som stor om den är minst så här många rutor åt något håll. */
    public static final double LARGE = 2.0;
    private static final double PAD = 14;
    private static final double TAU_POS = 0.15, TAU_ZOOM = 0.3;
    private static final int HOLD_TICKS = 120;

    public final Camera camera = new Camera();
    private boolean first = true;
    private int largeHold;
    private double heldZoom = 1;

    /** Målet för kameran just nu: {cx, cy, zoom}. */
    public double[] target(World w) {
        Body p = w.player();
        if (p == null || p.spaceId == null) return new double[] { camera.cx, camera.cy, camera.zoom };
        Space s = w.spaces.get(p.spaceId);
        double visible = s.kind.outdoors ? Math.min(s.height, 2.5) : s.height;
        double[] r = Projection.screenRect(new Bounds3D(s.minX, s.minY, s.floorZ, s.maxX, s.maxY, s.floorZ + visible));
        r[0] -= PAD; r[1] -= PAD; r[2] += PAD; r[3] += PAD;
        // a creature flying above the space is part of what must be seen, wings and all
        for (Body b : w.bodies.values()) {
            if (!b.present() || b.brain == null || !s.id.equals(b.spaceId) || Math.max(b.sx, b.sy) < LARGE) continue;
            if (!org.entos.fairlight.core.sim.DragonReach.flying(b.brain)) continue;
            Bounds3D bb = b.bounds();
            double[] up = Projection.screenRect(new Bounds3D(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ() + 2.2));
            r[1] = Math.min(r[1], up[1] - PAD);
        }
        double zoom = s.kind.zoom;
        if (!s.kind.follows) zoom = Math.min(zoom, fit(r));

        // stora varelser: zooma ut så att både figuren och hela varelsen syns
        double large = Double.MAX_VALUE;
        double[] both = null;
        boolean awakeLarge = false;
        for (Body b : w.bodies.values()) {
            if (!b.present() || b.brain == null || !s.id.equals(b.spaceId)) continue;
            if (Math.max(b.sx, b.sy) < LARGE) continue;
            boolean awake = b.brain.state != Brain.State.SLEEP && b.brain.state != Brain.State.DEAD;
            double dist = Math.hypot(b.x - p.x, b.y - p.y);
            if (!awake && dist > 10) continue;
            double[] u = Projection.screenRect(union(p.bounds(), b.bounds()).growXY(1.5));
            double fit = fit(u);
            if (fit < large) {
                large = fit;
                both = u;
            }
            awakeLarge |= awake;
        }
        if (large < Double.MAX_VALUE) {
            // en vaken varelse ska synas med hela sitt utrymme, så långt zoomen räcker
            heldZoom = Math.min(zoom, awakeLarge ? Math.min(large, fit(r)) : large);
            largeHold = HOLD_TICKS;
        }
        if (largeHold > 0) zoom = Math.min(zoom, heldZoom);
        zoom = Math.max(MIN_ZOOM, zoom);

        double vw = Projection.VIEW_W / zoom, vh = Projection.VIEW_H / zoom;
        double px = Projection.sx(p.x, p.y), py = Projection.sy(p.x, p.y, p.z + p.sz / 2);
        if (both != null) {
            px = (both[0] + both[2]) / 2;
            py = (both[1] + both[3]) / 2;
        }
        double cx = r[2] - r[0] <= vw ? (r[0] + r[2]) / 2 : clamp(px, r[0] + vw / 2, r[2] - vw / 2);
        double cy = r[3] - r[1] <= vh ? (r[1] + r[3]) / 2 : clamp(py, r[1] + vh / 2, r[3] - vh / 2);
        return new double[] { cx, cy, zoom };
    }

    private int shakeTicks, shakeTotal;
    private double shakeAmp;
    private long shakeClock;

    /** Skakar bilden en stund, till exempel när draken slår i en sten. */
    public void shake(int ticks, double amplitude) {
        if (ticks * amplitude >= shakeTicks * shakeAmp) {
            shakeTicks = ticks;
            shakeTotal = ticks;
            shakeAmp = amplitude;
        }
    }

    /** Ett steg om dt sekunder mot målet. */
    public void step(World w, double dt) {
        shakeClock++;
        if (shakeTicks > 0) {
            double fade = shakeTicks / (double) shakeTotal;
            camera.ox = StrictMath.sin(shakeClock * 1.9) * shakeAmp * fade;
            camera.oy = StrictMath.cos(shakeClock * 2.7) * shakeAmp * fade * 0.6;
            shakeTicks--;
        } else {
            camera.ox = 0;
            camera.oy = 0;
        }
        double[] t = target(w);
        if (largeHold > 0) largeHold--;
        if (first) {
            set(t);
            first = false;
            return;
        }
        double kp = 1 - Math.exp(-dt / TAU_POS), kz = 1 - Math.exp(-dt / TAU_ZOOM);
        camera.cx += (t[0] - camera.cx) * kp;
        camera.cy += (t[1] - camera.cy) * kp;
        camera.zoom = Math.exp(Math.log(camera.zoom) + (Math.log(t[2]) - Math.log(camera.zoom)) * kz);
        if (Math.abs(t[0] - camera.cx) < 0.25) camera.cx = t[0];
        if (Math.abs(t[1] - camera.cy) < 0.25) camera.cy = t[1];
        if (Math.abs(t[2] - camera.zoom) < 0.002) camera.zoom = t[2];
    }

    /** Ställer kameran direkt på målet, utan glidning. */
    public void snap(World w) {
        set(target(w));
        first = false;
    }

    private void set(double[] t) {
        camera.cx = t[0];
        camera.cy = t[1];
        camera.zoom = t[2];
    }

    private static double fit(double[] r) {
        return Math.min(Projection.VIEW_W / (r[2] - r[0]), Projection.VIEW_H / (r[3] - r[1]));
    }

    private static Bounds3D union(Bounds3D a, Bounds3D b) {
        return new Bounds3D(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
            Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
