package org.entos.fairlight.art;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.render.Surface;
import org.entos.fairlight.render.TexelRaster;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Noise;

import static org.entos.fairlight.art.Materials.*;

/**
 * Askvinge: a body of round shapes with a neck that always reaches its head, a head with a jaw, a tail of tapering
 * joints, four legs with claws and wings of skin between finger bones. Each of its states has its own pose, and the
 * claw and tail blows are drawn back before they land. The whole dragon is one picture with a depth test, so
 * its parts meet stones and people correctly wherever they reach.
 */
final class DragonArt {
    private DragonArt() { }

    private static final Surface SKIN = scales(SCALE, 0.5), DARK = scales(SCALE, 0.34), UNDER = plates(BELLY, 0.5);
    private static final Surface MEMBRANE = scales(SCALE, 0.36), MEMBRANE_BACK = scales(SCALE, 0.22);
    private static final Surface WING_BONE = scales(SCALE, 0.44);
    private static final Surface BONE_S = flat(BONE, 0.58, 0.3), CLAW = flat(BONE, 0.78, 0.2), HORN = flat(BONE, 0.5, 0.3);
    private static final Surface EYE = emissive(new int[] { 0xffd040, 0xfff0a0 }, 0.7), SHUT = flat(SCALE, 0.12, 0);
    private static final Surface NOSTRIL = flat(new int[] { 0x140808 }, 0, 0);
    private static final Surface THROAT = emissive(new int[] { 0x902008, 0xd04810, 0xff8020, 0xffc050 }, 0.35);
    private static final Surface MOUTH_FIRE = emissive(new int[] { 0xff7020, 0xffb040, 0xffe090 }, 0.6);
    private static final Surface MOUTH = flat(new int[] { 0x2a0a08, 0x481410 }, 0.5, 0.2);
    private static final Surface SWEEP = emissive(new int[] { 0xd0c8c0, 0xf4eee8 }, 0.4);
    private static final Surface STAR = emissive(GOLD, 0.95);
    private static final Surface SMOKE = flat(new int[] { 0x4a4644, 0x5e5a56 }, 0.5, 0.3);

    static final double REACH = 5.2, HEIGHT = 4.6;

    /** The dragon's state as SceneBuilder writes it; missing fields get the look of a dragon standing alert. */
    private record S(String st, int t, double hx, double hy, double hz, double ax, double ay, int limb, int limbT, int turnX, int turnY,
                     int health, int death, long tick) { }

    private static S parse(DrawItem it, double cx, double cy, double cz, double fx, double fy) {
        String[] f = it.state().split("\\|");
        if (f.length < 14) {
            return new S(f.length > 0 && !f[0].isEmpty() ? f[0] : "aim", 30, cx + fx * 2.5, cy + fy * 2.5, cz + 2, cx + fx * 6, cy + fy * 6,
                0, 0, 0, 0, 60, -1, it.phase());
        }
        return new S(f[0], Integer.parseInt(f[1]), Double.parseDouble(f[2]), Double.parseDouble(f[3]), Double.parseDouble(f[4]),
            Double.parseDouble(f[5]), Double.parseDouble(f[6]), Integer.parseInt(f[7]), Integer.parseInt(f[8]), Integer.parseInt(f[9]),
            Integer.parseInt(f[10]), Integer.parseInt(f[11]), Integer.parseInt(f[12]), it.phase());
    }

    static void paint(TexelRaster r, DrawItem it) {
        Bounds3D b = it.box();
        double cx = b.centreX(), cy = b.centreY(), cz = b.minZ();
        double fx = it.facing().ux(), fy = it.facing().uy();
        S s = parse(it, cx, cy, cz, fx, fy);
        // a turning dragon swings round towards the direction it chose halfway through the turn
        if ("turn".equals(s.st) && (s.turnX != 0 || s.turnY != 0)) {
            double a0 = StrictMath.atan2(fy, fx), a1 = StrictMath.atan2(s.turnY, s.turnX), d = a1 - a0;
            while (d > Math.PI) d -= 2 * Math.PI;
            while (d < -Math.PI) d += 2 * Math.PI;
            double q = ease(clamp((s.t - 30) / 30.0));
            fx = StrictMath.cos(a0 + d * q);
            fy = StrictMath.sin(a0 + d * q);
        }
        Rig g = new Rig(r, cx, cy, cz, fx, fy, REACH, HEIGHT);
        try {
            draw(g, s);
        } finally {
            g.close();
        }
    }

    // ---- the pose --------------------------------------------------------------------

    private static void draw(Rig g, S s) {
        String st = s.st;
        boolean dead = "dead".equals(st), asleep = "sleep".equals(st), rest = "rest".equals(st), stunned = "stunned".equals(st);
        boolean down = asleep || rest || stunned || dead;
        double t = s.t, tick = s.tick;
        double deathP = dead ? (s.death < 0 ? 1 : clamp(1 - s.death / 180.0)) : 0;
        double ash = dead ? clamp(deathP * 1.4) : 0;
        Surface skin = ashen(SKIN, ash, 11), dark = ashen(DARK, ash, 12), under = ashen(UNDER, ash, 13);
        Surface mem = ashen(MEMBRANE, ash, 14), memBack = ashen(MEMBRANE_BACK, ash, 15), bone = ashen(BONE_S, ash * 0.6, 16);

        double breath = asleep ? 0.045 * sin(tick * 0.03) : dead ? 0 : 0.028 * sin(tick * 0.07);
        double inhale = "inhale".equals(st) ? ease(clamp(t / 30)) : "fire".equals(st) ? 1 - 0.5 * clamp(t / 25)
            : "hover".equals(st) ? ease(clamp(t / 50)) : "strafe".equals(st) ? 0.6 : 0;
        // in the air: legs drawn up, wings beating hard, tail stretched straight behind
        double air = air(s);
        // drawing back the claw, the dragon rears a little
        double rear = rear(s);
        double L = asleep ? -0.42 : "crouch".equals(st) ? -0.22 * ease(clamp(t / 20)) : rest ? -0.12 : stunned ? -0.2
            : dead ? -0.6 * ease(clamp(deathP * 2)) : 0;
        boolean charge = "charge".equals(st), turning = "turn".equals(st) && t >= 30;

        // wings first: they lie behind and over the back, and the depth test sorts them out
        double spread = asleep || dead ? 0 : rest ? 0.12 : stunned ? 0.05 : "inhale".equals(st) ? 0.95 : "fire".equals(st) ? 0.7
            : charge ? 0.3 : "crouch".equals(st) ? 0.25 : "turn".equals(st) ? 0.5 : 0.6;
        double flap = asleep || dead || stunned ? 0 : 0.09 * sin(tick * (charge ? 0.3 : 0.09));
        if (dead) spread = 0.7 * ease(clamp(deathP * 2));
        double beat = 0;
        if (isFlying(st)) {
            // the wings fully open, beating down hard: fastest rising, steady hovering, swift in the pass
            spread = 1;
            flap = 0;
            double rate = "takeoff".equals(st) ? 0.42 : "strafe".equals(st) ? 0.3 : "land".equals(st) ? 0.36 : 0.26;
            beat = sin(tick * rate) * (0.55 + 0.3 * air);
        }
        Surface wingBone = ashen(WING_BONE, ash, 17);
        for (int side = -1; side <= 1; side += 2) wing(g, side, spread, flap, beat, L, dead, mem, memBack, wingBone);

        // tail
        tail(g, s, L, asleep, dead, air, skin, dark, bone);

        // torso: chest, hips and a plated belly
        double swell = 1 + 0.12 * inhale;
        g.egg(0.55, 0, 1.08 + L + rear + breath * 0.5, 0.92, (0.76 + breath) * swell, (0.6 + breath) * swell, 0.98, 0.12 + rear, skin);
        g.egg(-0.62, 0, 1.0 + L, 0.92, 0.7, 0.56, skin);
        g.egg(0.0, 0, 0.74 + L, 1.32, 0.58 * swell, 0.32, under);
        // a ridge of spikes along the back
        for (int k = 0; k < 7; k++) {
            double u = 1.05 - k * 0.38, top = 1.5 + L + 0.05 * Math.max(0, 1 - Math.abs(u - 0.4)) + (k < 3 ? 0.06 : 0);
            g.limb(u, 0, top, 0.1, u - 0.14, 0, top + 0.3 + 0.07 * (k % 2), 0.015, bone);
        }
        // glowing throat while it draws breath
        if (inhale > 0 && !"fire".equals(st) && !"strafe".equals(st)) g.egg(1.15, 0, 1.25 + L, 0.32, 0.26 * inhale + 0.05, 0.3, THROAT);

        // legs: front pair and hind pair
        double gait = charge ? tick * 0.55 : turning ? tick * 0.3 : 0;
        boolean walking = charge || turning;
        for (int side = -1; side <= 1; side += 2) {
            for (int back = 0; back <= 1; back++) {
                double u0 = back == 0 ? 0.78 : -0.86, phase = gait + (side < 0 ? 0 : Math.PI) + (back == 0 ? 0 : Math.PI);
                leg(g, s, u0, side, back == 0, walking ? phase : Double.NaN, L, asleep, dead, air, skin, dark);
            }
        }

        // neck and head
        head(g, s, L, inhale, down, asleep, dead, stunned, skin, dark, under, bone);
    }

    private static void leg(Rig g, S s, double u0, int side, boolean front, double phase, double L, boolean asleep, boolean dead,
                            double air, Surface skin, Surface dark) {
        double v0 = side * (front ? 0.6 : 0.58);
        double[] hip = { u0, v0, (front ? 1.02 : 0.98) + L };
        double fu = u0 + (front ? 0.16 : 0.1), fv = side * (front ? 0.72 : 0.7), fw = 0.1, lift = 0;
        if (!Double.isNaN(phase)) {
            fu += 0.38 * sin(phase);
            lift = Math.max(0, 0.32 * cos(phase));
            fw += lift;
        }
        if (asleep || dead) {
            // folded under the body
            fu = u0 + (front ? 0.45 : 0.2);
            fv = side * 0.98;
            fw = 0.09;
        }
        double[] foot = { fu, fv, fw };
        if (air > 0) {
            // drawn up under the body in flight: forepaws folded to the chest, hind legs trailing back
            double[] tucked = front ? new double[] { u0 + 0.38, side * 0.5, 0.62 + L } : new double[] { u0 - 0.7, side * 0.46, 0.66 + L };
            foot = lerp(foot, tucked, air);
        }
        // the claw: the right forepaw is drawn back and up, then rakes forward and down
        boolean claw = front && side < 0 && s.limb == 1;
        if (claw) {
            int lt = s.limbT;
            double[] raised = { u0 + 0.55, -0.92, 1.85 + L }, struck = { 2.4, -0.3, 0.2 };
            if (lt < 42) foot = lerp(foot, raised, ease(clamp(lt / 30.0)));
            else if (lt < 48) foot = lerp(raised, struck, ease((lt - 42) / 6.0));
            else foot = lerp(struck, foot, ease(clamp((lt - 48) / 18.0)));
        }
        double[] knee = { (hip[0] + foot[0]) / 2 + (front ? -0.12 : 0.16), (hip[1] + foot[1]) / 2 + side * 0.12,
            (hip[2] + foot[2]) / 2 + (asleep || dead ? -0.1 : 0.04) + lift * 0.3 };
        g.limb(hip, front ? 0.27 : 0.32, knee, 0.19, skin);
        g.limb(knee, 0.19, foot, 0.13, dark);
        // the foot and three claws
        double[] dir = claw && s.limbT >= 30 && s.limbT < 52 ? new double[] { 0.7, 0.1, -0.7 } : new double[] { 1, 0, 0 };
        g.egg(foot[0] + 0.12, foot[1], foot[2] - 0.02, 0.24, 0.15, 0.09, dark);
        double cl = claw && s.limbT >= 30 && s.limbT < 52 ? 1.6 : 1;
        for (int k = -1; k <= 1; k++) {
            double bu = foot[0] + 0.3, bv = foot[1] + k * 0.08, bw = foot[2] - 0.03;
            g.limb(bu, bv, bw, 0.04, bu + 0.13 * cl * dir[0], bv + 0.02 * k, bw + 0.13 * cl * dir[2] - 0.05, 0.008, CLAW);
        }
        if (claw && s.limbT >= 42 && s.limbT < 50) {
            // three pale rakes in the air behind the claws
            double q = (s.limbT - 42) / 8.0;
            for (int k = -1; k <= 1; k++) {
                double[] from = { u0 + 0.6, -0.95 + k * 0.14, 1.9 + L }, to = { 2.5, -0.3 + k * 0.14, 0.2 };
                double[] a = lerp(from, to, Math.max(0, q - 0.45)), c = lerp(from, to, Math.min(1, q + 0.15));
                g.sheet(new double[][] { a, c, { c[0] - 0.05, c[1] + 0.05, c[2] + 0.08 }, { a[0] - 0.05, a[1] + 0.05, a[2] + 0.08 } }, SWEEP, SWEEP);
            }
        }
    }

    private static void tail(Rig g, S s, double L, boolean asleep, boolean dead, double air, Surface skin, Surface dark, Surface bone) {
        double tick = s.tick;
        double[] p = { -1.32, 0, 1.02 + L };
        // the tail coils away from the viewer, then sweeps round on the side that can be seen
        double angle = Math.PI, side = g.fx - g.fy >= 0 ? -1 : 1;
        // the blow: coiled to one side, then swept across behind
        double coil = 0, sweep = 0;
        if (s.limb == 2) {
            int lt = s.limbT;
            if (lt < 48) coil = ease(clamp(lt / 40.0));
            else if (lt < 58) { coil = 1 - (lt - 48) / 10.0; sweep = ease((lt - 48) / 10.0); }
            else sweep = 1 - ease(clamp((lt - 58) / 20.0));
        }
        int n = 9;
        for (int i = 0; i < n; i++) {
            double r0 = 0.38 * (1 - i / 9.5) + 0.05, r1 = 0.38 * (1 - (i + 1) / 9.5) + 0.05;
            double a = angle + (asleep ? 0.3 * (i + 1) : dead ? 0.06 * i : 0.13 * (1 - 0.6 * air) * sin(tick * 0.05 - i * 0.6));
            a += side * (0.16 * i * coil) - side * (2.2 * sweep - 0.0) * (i + 1) / n;
            // in the air the tail streams out straight behind, rising and falling a little with the wing beats
            double drop = (i < 4 ? -0.12 : -0.025) * (1 - air) + air * 0.025 * sin(tick * 0.3 - i * 0.5);
            if (s.limb == 2 && coil > 0) drop += 0.05 * coil * (i > 4 ? 1 : 0);
            double[] q = { p[0] + 0.34 * cos(a), p[1] + 0.34 * sin(a), air > 0 ? p[2] + drop : Math.max(r1 * 0.85, p[2] + drop) };
            g.limb(p, r0, q, r1, i % 2 == 0 ? skin : dark);
            if (i % 2 == 1 && i < n - 1) {
                double[] top = { q[0], q[1], q[2] + r1 };
                g.limb(top[0], top[1], top[2] - 0.03, 0.05, top[0] - 0.05 * cos(a) * -1, top[1], top[2] + 0.16, 0.01, bone);
            }
            p = q;
            angle = a;
        }
        // the spade at the tip
        g.egg(p[0] + 0.12 * cos(angle), p[1] + 0.12 * sin(angle), p[2], 0.2, 0.13, 0.04, dark);
    }

    private static void wing(Rig g, int side, double spread, double flap, double beat, double L, boolean dead, Surface mem, Surface back,
                             Surface bone) {
        double s = clamp(spread + flap);
        double low = dead ? -0.9 * spread : 0;
        double[] sh = { 0.45, side * 0.6, 1.56 + L };
        double[] wrist = lerp(new double[] { -0.05, side * 0.86, 1.86 + L }, new double[] { 0.15, side * 2.25, 3.0 + L + low }, s);
        double[] f1 = lerp(new double[] { -1.3, side * 0.88, 1.66 + L }, new double[] { -0.8, side * 3.2, 2.15 + L + low }, s);
        double[] f2 = lerp(new double[] { -1.62, side * 0.82, 1.46 + L }, new double[] { -1.75, side * 2.6, 1.42 + L + low }, s);
        double[] f3 = lerp(new double[] { -1.42, side * 0.72, 1.36 + L }, new double[] { -1.7, side * 1.25, 1.2 + L + low * 0.5 }, s);
        if (beat != 0) {
            // a wing beat swings the whole wing about the shoulder: the tips travel furthest, and fold in a little on the upstroke
            wrist[2] += beat * 0.55;
            f1[2] += beat * 1.25;
            f2[2] += beat * 1.0;
            f3[2] += beat * 0.45;
            double fold = Math.max(0, beat) * 0.18;
            f1[1] -= side * fold * 2;
            f2[1] -= side * fold * 1.5;
        }
        double[] root = { -1.05, side * 0.62, 1.42 + L };
        // skin between the bones; its back shows when the wing is seen from behind
        g.sheet(new double[][] { wrist, f1, f2 }, side < 0 ? mem : back, side < 0 ? back : mem);
        g.sheet(new double[][] { wrist, f2, f3 }, side < 0 ? mem : back, side < 0 ? back : mem);
        g.sheet(new double[][] { sh, wrist, f3, root }, side < 0 ? mem : back, side < 0 ? back : mem);
        g.limb(sh, 0.11, wrist, 0.07, bone);
        for (double[] f : new double[][] { f1, f2, f3 }) g.limb(wrist, 0.05, f, 0.015, bone);
        g.limb(wrist[0], wrist[1], wrist[2], 0.04, wrist[0] + 0.14, wrist[1] + side * 0.05, wrist[2] + 0.16, 0.008, CLAW);
    }

    private static void head(Rig g, S s, double L, double inhale, boolean down, boolean asleep, boolean dead, boolean stunned,
                             Surface skin, Surface dark, Surface under, Surface bone) {
        String st = s.st;
        double tick = s.tick;
        // where the rules put the head, its middle a little above the ground or two units up
        double hx = s.hx, hy = s.hy, hz = s.hz + 0.42 + (dead ? -0.12 : 0);
        double dx = g.fx, dy = g.fy;
        if ("aim".equals(st) || "inhale".equals(st) || "fire".equals(st)) {
            double ax = s.ax - hx, ay = s.ay - hy, al = Math.sqrt(ax * ax + ay * ay);
            if (al > 1e-6) {
                ax /= al;
                ay /= al;
                // the head turns towards the aim, at most about sixty degrees from the body
                double dot = ax * g.fx + ay * g.fy;
                double k = dot < 0.5 ? (dot + 1) / 1.5 * 0.6 : 1;
                dx = g.fx + (ax - g.fx) * k;
                dy = g.fy + (ay - g.fy) * k;
            }
        }
        double pitch = down ? -0.12 : "inhale".equals(st) ? 0.32 * inhale : "fire".equals(st) ? -0.24 : s.limb == 1 ? 0.1 : 0;
        if ("fire".equals(st)) pitch += 0.04 * sin(tick * 0.9);
        // in the air it looks down at its line, and breathes its fire steeply down onto it
        if ("hover".equals(st)) pitch = -0.22;
        if ("strafe".equals(st)) pitch = -0.5 + 0.04 * sin(tick * 0.9);
        if ("takeoff".equals(st) || "land".equals(st)) pitch = -0.1;
        double cp = cos(pitch), sp = sin(pitch);
        Rig h = g.frame(hx, hy, hz, dx, dy);
        double open = "fire".equals(st) || "strafe".equals(st) ? 1 : "inhale".equals(st) || "hover".equals(st) ? 0.35 * inhale
            : "rest".equals(st) ? 0.18 + 0.1 * sin(tick * 0.25) : stunned ? 0.3 : 0;
        // the neck: a curve of joints from the shoulders to the back of the head
        double[] base = g.at(1.18, 0, 1.38 + L + rear(s)), joint = hp(h, cp, sp, -0.34, 0, -0.02);
        double[] c1 = { base[0] + g.fx * 0.75, base[1] + g.fy * 0.75, base[2] + (down ? 0.15 : 0.55) };
        double[] c2 = { joint[0] - h.fx * 0.6, joint[1] - h.fy * 0.6, joint[2] + (down ? 0.25 : 0.1) };
        double[] prev = base;
        int n = 7;
        for (int i = 1; i <= n; i++) {
            double q = i / (double) n;
            double[] p = bezier(base, c1, c2, joint, q);
            double r0 = 0.45 - 0.17 * (i - 1) / n, r1 = 0.45 - 0.17 * i / n;
            g.limbAt(prev, r0, p, r1, skin);
            // spikes along the top of the neck
            if (i % 2 == 0) g.limbAt(new double[] { p[0], p[1], p[2] + r1 - 0.05 }, 0.05, new double[] { p[0] - h.fx * 0.1, p[1] - h.fy * 0.1,
                p[2] + r1 + 0.18 }, 0.01, bone);
            prev = p;
        }
        // throat plates under the neck
        double[] mid = bezier(base, c1, c2, joint, 0.5);
        g.ballAt(new double[] { mid[0], mid[1], mid[2] - 0.12 }, 0.3, under);

        // the skull, brows and snout
        g.ballAt(hp(h, cp, sp, 0, 0, 0), 0.4, skin);
        r(h, cp, sp, -0.02, 0, 0.02, 0.46, 0.39, 0.34, skin);
        for (int k = -1; k <= 1; k += 2) r(h, cp, sp, 0.16, k * 0.22, 0.2, 0.21, 0.09, 0.08, dark);
        g.limbAt(hp(h, cp, sp, 0.24, 0, -0.01), 0.29, hp(h, cp, sp, 0.9, 0, -0.07), 0.17, skin);
        // the lower jaw hinges open; inside, the mouth glows when it breathes fire
        double jo = open * 0.4;
        double[] jaw0 = hp(h, cp, sp, 0.04, 0, -0.2), jaw1 = hp(h, cp, sp, 0.8, 0, -0.23 - jo);
        if (open > 0.05) g.ballAt(hp(h, cp, sp, 0.42, 0, -0.14 - jo * 0.4), 0.16, "fire".equals(st) || "strafe".equals(st) ? MOUTH_FIRE : inhale > 0 ? THROAT : MOUTH);
        g.limbAt(jaw0, 0.23, jaw1, 0.12, under);
        if (open > 0.15) {
            for (int k = -1; k <= 1; k += 2) {
                for (int j = 0; j < 2; j++) {
                    double u = 0.5 + j * 0.16;
                    g.limbAt(hp(h, cp, sp, u, k * 0.08, -0.12), 0.03, hp(h, cp, sp, u + 0.02, k * 0.08, -0.22), 0.006, CLAW);
                }
            }
        }
        // horns
        for (int k = -1; k <= 1; k += 2) {
            g.limbAt(hp(h, cp, sp, -0.16, k * 0.2, 0.18), 0.1, hp(h, cp, sp, -0.78, k * 0.36, 0.52), 0.022, HORN);
            g.limbAt(hp(h, cp, sp, -0.1, k * 0.28, 0.02), 0.06, hp(h, cp, sp, -0.52, k * 0.48, 0.06), 0.012, HORN);
        }
        // nostrils, and eyes that close in sleep and blink now and then
        for (int k = -1; k <= 1; k += 2) {
            double[] n0 = hp(h, cp, sp, 0.98, k * 0.08, 0.03);
            g.r.dot(n0[0], n0[1], n0[2], NOSTRIL, TexelRaster.XF, 1);
        }
        boolean blink = Math.floorMod((long) tick, 190) < 8;
        for (int k = -1; k <= 1; k += 2) {
            double[] e = hp(h, cp, sp, 0.34, k * 0.31, 0.14);
            boolean shut = asleep || dead || blink;
            g.r.dot(e[0], e[1], e[2], shut ? SHUT : EYE, TexelRaster.XF, 2);
        }
        // smoke from the nostrils while it sleeps or rests
        if (asleep || "rest".equals(st)) {
            for (int k = 0; k < 4; k++) {
                long gen = Math.floorDiv((long) tick + k * 23, 90);
                double age = Math.floorMod((long) tick + k * 23, 90) / 90.0;
                double[] n0 = hp(h, cp, sp, 0.9 + age * 0.3, (Noise.unit(k, gen, 3) - 0.5) * 0.3, 0.05 + age * 0.9);
                if (age < 0.85) g.r.dot(n0[0], n0[1], n0[2], SMOKE, TexelRaster.FLAT, age < 0.4 ? 2 : 3);
            }
        }
        // stars circling a stunned head
        if (stunned) {
            for (int k = 0; k < 4; k++) {
                double a = tick * 0.12 + k * Math.PI / 2;
                double[] c = { hx + 0.42 * cos(a), hy + 0.42 * sin(a), hz + 0.55 + 0.05 * sin(a * 2) };
                g.r.dot(c[0], c[1], c[2], STAR, TexelRaster.FLAT, 2);
            }
        }
    }

    static boolean isFlying(String st) { return "takeoff".equals(st) || "hover".equals(st) || "strafe".equals(st) || "land".equals(st); }

    /** How far the legs are drawn up for flight, 0 standing to 1 in the air: drawn up as it rises, let down as it lands. */
    private static double air(S s) {
        return switch (s.st) {
            case "takeoff" -> ease(clamp(s.t / 40.0));
            case "land" -> 1 - ease(clamp(s.t / 35.0));
            case "hover", "strafe" -> 1;
            default -> 0;
        };
    }

    /** How far the chest rises while the claw is drawn back. */
    private static double rear(S s) {
        if (s.limb != 1) return 0;
        return s.limbT < 42 ? 0.2 * ease(clamp(s.limbT / 30.0)) : 0.2 * (1 - clamp((s.limbT - 42) / 10.0));
    }

    /** A point in the head's frame, tilted by its pitch. */
    private static double[] hp(Rig h, double cp, double sp, double u, double v, double w) {
        return h.at(u * cp - w * sp, v, u * sp + w * cp);
    }

    /** An ellipsoid in the head's frame. */
    private static void r(Rig h, double cp, double sp, double u, double v, double w, double ru, double rv, double rw, Surface s) {
        double[] c = hp(h, cp, sp, u, v, w);
        double[] a1 = { h.fx * cp, h.fy * cp, sp }, a2 = { -h.fy, h.fx, 0 }, a3 = { -h.fx * sp, -h.fy * sp, cp };
        h.r.solid(new org.entos.fairlight.render.Solid.Ellipsoid(c[0], c[1], c[2], a1, a2, a3, ru, rv, rw), s);
    }

    // ---- helpers ---------------------------------------------------------------------

    /** A material turned to ash by k (0..1), with embers glowing in it while it burns out. */
    private static Surface ashen(Surface s, double k, long seed) {
        if (k <= 0) return s;
        double glow = Math.sin(Math.PI * Math.min(1, k)) * 0.1;
        return (face, u, v, w, tx, ty) -> {
            int c = s.shade(face, u, v, w, tx, ty);
            double n = Noise.unit(tx, ty, seed);
            if (n < glow) return (n < glow * 0.5 ? 0xffb040 : 0xe05818) | Surface.EMISSIVE;
            int a = 0x5a5550, rgb = c & 0xffffff;
            int rr = (int) ((rgb >> 16 & 255) * (1 - k) + (a >> 16 & 255) * k), gg = (int) ((rgb >> 8 & 255) * (1 - k) + (a >> 8 & 255) * k),
                bb = (int) ((rgb & 255) * (1 - k) + (a & 255) * k);
            return (c & ~0xffffff) | rr << 16 | gg << 8 | bb;
        };
    }

    private static double[] bezier(double[] a, double[] b, double[] c, double[] d, double t) {
        double u = 1 - t, k0 = u * u * u, k1 = 3 * u * u * t, k2 = 3 * u * t * t, k3 = t * t * t;
        return new double[] { a[0] * k0 + b[0] * k1 + c[0] * k2 + d[0] * k3, a[1] * k0 + b[1] * k1 + c[1] * k2 + d[1] * k3,
            a[2] * k0 + b[2] * k1 + c[2] * k2 + d[2] * k3 };
    }

    private static double[] lerp(double[] a, double[] b, double t) {
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t };
    }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    private static double ease(double t) { return t * t * (3 - 2 * t); }

    private static double sin(double a) { return StrictMath.sin(a); }

    private static double cos(double a) { return StrictMath.cos(a); }
}
