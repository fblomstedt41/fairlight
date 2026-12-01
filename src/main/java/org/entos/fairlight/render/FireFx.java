package org.entos.fairlight.render;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.scene.FireGeometry;
import org.entos.fairlight.scene.Noise;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

import static org.entos.fairlight.render.TexelRaster.*;

/**
 * The dragon's breath, drawn after the light. Sparks are drawn into the mouth while it breathes in; then a stream
 * of flames pours from the mouth, billows, rises and rolls forward, sinks towards the ground and breaks on stones,
 * setting the ground alight where it passes; afterwards the ground smoulders and smokes.
 *
 * The flames are soft: each is a round, fading dab of heat (and, as it dies, smoke) added into a buffer over the
 * fire's area, so where flames overlap the fire grows hotter and brighter, and nothing has a hard edge. The heat
 * is then coloured, from dull red through orange and yellow to white, and laid over the picture as light, with
 * the smoke under it. Nothing is kept between frames: every flame is placed from the tick, so the same moment
 * always looks the same.
 */
final class FireFx {
    private FireFx() { }

    private static final int STREAM = 360, LIFE = 22, SITES = 30;
    private static final double SPEED = 0.34, HALF = Math.toRadians(Catalog.Dragon.FIRE_HALF_ANGLE);
    // the colour of heat: embers, flame, the hottest core
    private static final double[] RAMP_AT = { 0.0, 0.3, 0.55, 0.8, 1.1, 1.5, 2.2 };
    private static final int[] RAMP = { 0x701808, 0xb02a10, 0xe85418, 0xff8c28, 0xffc048, 0xffe8a0, 0xfffbe8 };
    private static final int SMOKE = 0x2c2624;
    // exp(-x) for x from 0 to 6 in steps of 1/64, from StrictMath so every machine draws the same
    private static final float[] FALL = new float[6 * 64 + 2];

    static {
        for (int i = 0; i < FALL.length; i++) FALL[i] = (float) StrictMath.exp(-i / 64.0);
    }

    static void apply(int[] color, int[] aux, int w, int h, int ox, int oy, Scene scene) {
        if (scene.airFire != null) air(new Ctx(color, aux, w, h, ox, oy), scene.airFire, scene);
        Scene.Breath b = scene.breath;
        if (b == null) return;
        Ctx c = new Ctx(color, aux, w, h, ox, oy);
        if (b.stage() == 0) inhale(c, b);
        else {
            scorch(c, b);
            Dabs d = new Dabs(c, b.timer(), b.seed(), playerDepth(scene));
            sites(d, b);
            if (b.stage() == 1) stream(d, b);
            d.lay();
        }
    }

    private record Ctx(int[] color, int[] aux, int w, int h, int ox, int oy) { }

    /** How far into the picture the player stands (x + y of her foot), or NaN without her. */
    private static double playerDepth(Scene scene) {
        for (org.entos.fairlight.scene.DrawItem it : scene.items) {
            if (it.kind() == org.entos.fairlight.scene.DrawItem.Kind.BODY && (it.flags() & org.entos.fairlight.scene.DrawItem.PLAYER) != 0) {
                return it.box().centreX() + it.box().centreY();
            }
        }
        return Double.NaN;
    }

    /** Sparks drawn in towards the mouth, faster as the breath goes on. */
    private static void inhale(Ctx c, Scene.Breath b) {
        for (int k = 0; k < 26; k++) {
            int period = 30 - k % 7;
            double p = Math.floorMod(b.timer() + k * 5, period) / (double) period;
            double a = Noise.unit(k, b.timer() / period, b.seed() + 31) * 2 * Math.PI, rr = (1.0 + 0.7 * Noise.unit(k, 3, b.seed())) * (1 - p);
            double x = b.mx() + StrictMath.cos(a) * rr, y = b.my() + StrictMath.sin(a) * rr, z = b.mz() + (Noise.unit(k, 4, b.seed()) - 0.4) * rr;
            spark(c, x, y, z, p > 0.6 ? 0xffd070 : 0xff8a30);
        }
    }

    /** The stream of flames from the mouth. */
    private static void stream(Dabs d, Scene.Breath b) {
        double base = StrictMath.atan2(b.dy(), b.dx()), len = Catalog.Dragon.FIRE_LENGTH;
        FireGeometry geo = b.geo();
        double floor = b.floorZ(), lift = Math.max(0.1, b.mz() - floor - 0.35);
        double reachNow = Math.min(len, b.timer() * SPEED + 0.3);
        for (int i = 0; i < STREAM; i++) {
            double offset = i * (double) LIFE / STREAM;
            double since = b.timer() - offset;
            if (since < 0) continue;
            long gen = (long) Math.floor(since / LIFE);
            double age = since - gen * LIFE, f = age / LIFE;
            double u = Noise.unit(i, gen, b.seed() + 1), v = Noise.unit(i, gen, b.seed() + 2), q = Noise.unit(i, gen, b.seed() + 3);
            double spread = (u - 0.5) * 2 * HALF * 0.92;
            double ang = base + spread;
            double ca = StrictMath.cos(ang), sa = StrictMath.sin(ang);
            double s = Math.min(len, age * SPEED * (0.85 + 0.3 * v)) + 0.2;
            double hit = geo.firstHit(ca, sa);
            double x, y, z;
            boolean splash = s > hit - 0.05;
            // the flow that makes the fire billow: a smooth field moving with the stream, so neighbouring flames swirl together
            double t = b.timer() / 60.0;
            double swirlA = Noise.smooth2(s * 0.9 - t * 1.6, spread * 3 + 7, b.seed() + 41) - 0.5;
            double swirlU = Noise.smooth2(s * 0.9 - t * 1.6 + 13, spread * 3, b.seed() + 43) - 0.5;
            if (!splash) {
                double side = swirlA * 0.5 * f * Math.min(1, s / 1.5);
                x = b.hx() + ca * s - sa * side;
                y = b.hy() + sa * s + ca * side;
                double k = Math.max(0, 1 - s / 2.6);
                // hot gas rises as it ages, and the front rolls up over itself
                double roll = s > reachNow - 0.9 && b.timer() < LIFE * 3 ? 0.25 * (1 - (reachNow - s) / 0.9) : 0;
                z = floor + 0.35 + lift * k * k + 0.12 * (q - 0.5) * Math.min(1, s / 2) + 0.38 * f * f + swirlU * 0.3 * f + roll;
            } else {
                // broken on a stone: it climbs the face and spreads along it, never past it
                double over = s - hit;
                double px = -sa, py = ca, side = (q - 0.5) * 2 * over * 0.6;
                x = b.hx() + ca * (hit - 0.08) + px * side;
                y = b.hy() + sa * (hit - 0.08) + py * side;
                z = floor + 0.35 + over * 0.55 + 0.2 * f;
                if (z > floor + 1.35) continue;
            }
            double size = Math.min(6.5, 1.3 + f * 4.2 + Math.min(1.6, s * 0.25));
            double heat = 0.55 * Math.pow(1 - f, 1.1) + 0.06, smoke = f > 0.62 ? (f - 0.62) * 1.5 : 0;
            d.add(x, y, z + (smoke > 0 ? (f - 0.62) * 1.2 : 0), size, size, heat, smoke);
        }
        // a bright core along the middle of the stream, as far as it has reached and nothing stops it
        double reach = Math.min(reachNow, geo.firstHit(b.dx(), b.dy()) - 0.05);
        for (double s = 0; s < reach; s += 0.16) {
            double k = Math.max(0, 1 - s / 2.6), z = floor + 0.35 + lift * k * k;
            double wob = 0.06 * (Noise.smooth2(s * 2, b.timer() / 6.0, b.seed() + 5) - 0.5);
            double size = 1.0 + s * 0.35;
            d.add(b.hx() + b.dx() * s - b.dy() * wob, b.hy() + b.dy() * s + b.dx() * wob, z, size, size, s < 0.8 ? 0.9 : 0.6, 0);
        }
    }

    /** Ticks for the fire from the air to fall from the mouth to the ground, and the ground fire's life along the trail. */
    private static final int DROP = 14, TRAIL_LIFE = 220;

    /**
     * The fire from the air: a stream pouring forward and down from the mouth, billowing out where it meets the
     * ground, and a trail of flames along the line behind it that burns down to embers and smoke. While the dragon
     * hangs in the air before its pass, the line it has chosen glows faintly on the ground.
     */
    private static void air(Ctx c, Scene.AirFire f, Scene scene) {
        Dabs d = new Dabs(c, (int) (scene.tick % 100000), f.seed(), playerDepth(scene));
        double[] bounds = scene.bounds;
        double floor = f.floorZ();
        if (f.stage() == 0) {
            // the warning: the chosen line smoulders faintly, pulsing
            double pulse = 0.5 + 0.5 * Math.sin(scene.tick * 0.25);
            for (double s = 0; s < f.along() + 3.5; s += 0.4) {
                double x = f.x0() + f.ux() * s, y = f.y0() + f.uy() * s;
                if (bounds != null && (x < bounds[0] + 0.3 || x > bounds[2] - 0.3 || y < bounds[1] + 0.3 || y > bounds[3] - 0.3)) continue;
                d.add(x, y, floor + 0.01, 2.2, 1.1, 0.08 + 0.06 * pulse, 0);
            }
            d.lay();
            return;
        }
        // the trail: flames where the fire has passed, hottest just behind it, burning down to embers
        double speed = org.entos.fairlight.core.def.Catalog.Dragon.STRAFE_SPEED / 60.0;
        int k = 0;
        for (double s = 0; s <= f.along() + 1e-9; s += 0.25, k++) {
            double x = f.x0() + f.ux() * s, y = f.y0() + f.uy() * s;
            if (bounds != null && (x < bounds[0] + 0.3 || x > bounds[2] - 0.3 || y < bounds[1] + 0.3 || y > bounds[3] - 0.3)) continue;
            double since = (f.along() - s) / speed + f.age();
            double heat = since < 8 ? since / 8 : Math.max(0, 1 - (since - 8) / TRAIL_LIFE);
            if (heat <= 0.02) continue;
            double side = (Noise.unit(k, 1, f.seed() + 71) - 0.5) * 1.2;
            double px = x - f.uy() * side, py = y + f.ux() * side;
            d.add(px, py, floor + 0.02, 4.6, 2.3, 0.36 * heat, 0);
            for (int j = 0; j < 3; j++) {
                double tall = heat * (0.25 + 0.45 * Noise.smooth1(scene.tick / 9.0 + k * 3 + j * 1.7, f.seed() + 72));
                double lean = 0.08 * (Noise.smooth1(scene.tick / 14.0 + k * 5 + j, f.seed() + 73) - 0.5);
                double jx = px + (j - 1) * 0.2, jy = py - (j - 1) * 0.12;
                for (int n = 0; n < 5; n++) {
                    double q = n / 4.0;
                    d.add(jx + lean * q, jy - lean * q, floor + 0.04 + tall * q, 2.0 - 0.8 * q, 2.3 - 0.9 * q, 0.34 * (1 - 0.5 * q) * heat, 0);
                }
            }
            if (since > 60) {
                // smoke rising from the burnt line
                double age = ((since - 60) % 90) / 90.0;
                d.add(px + age * 0.4, py - age * 0.2, floor + 0.2 + age * 1.4, 1.8 + age * 3, 1.8 + age * 3, 0, 0.28 * (1 - age) * Math.min(1, heat * 3));
            }
        }
        if (f.stage() == 1) {
            // the stream from the mouth down to the ground, billowing as it falls
            double dx = f.gx() - f.mx(), dy = f.gy() - f.my(), dz = floor + 0.2 - f.mz();
            for (int i = 0; i < 150; i++) {
                double offset = i * (double) DROP / 150;
                double since = scene.tick % 100000 - offset;
                long gen = (long) Math.floor(since / DROP);
                double age = (since - gen * DROP) / DROP;
                double u = Noise.unit(i, gen, f.seed() + 81), v = Noise.unit(i, gen, f.seed() + 82), q = Noise.unit(i, gen, f.seed() + 83);
                double t = Math.min(1, age * (0.9 + 0.2 * v));
                double spread = 0.12 + 0.5 * t;
                double side = (u - 0.5) * spread, up = (q - 0.5) * spread * 0.6;
                // a curve: out of the mouth forward, then down onto the ground
                double x = f.mx() + dx * t - f.uy() * side, y = f.my() + dy * t + f.ux() * side;
                double z = f.mz() + dz * t * t + up + 0.12 * t * (1 - t);
                double size = 1.3 + t * 3.6;
                d.add(x, y, z, size, size, 0.38 * (1 - 0.45 * t) + 0.06, t > 0.85 ? (t - 0.85) * 0.8 : 0);
            }
            // where it lands it rolls out over the ground in a burning circle
            for (int i = 0; i < 70; i++) {
                long gen = (long) Math.floor((scene.tick + i * 3) / 18.0);
                double age = ((scene.tick + i * 3) % 18) / 18.0;
                double a = 2 * Math.PI * Noise.unit(i, gen, f.seed() + 91), r = org.entos.fairlight.core.def.Catalog.Dragon.STRAFE_RADIUS
                    * Math.sqrt(Noise.unit(i, gen, f.seed() + 92)) * (0.6 + 0.4 * age);
                double x = f.gx() + StrictMath.cos(a) * r, y = f.gy() + StrictMath.sin(a) * r;
                double size = 1.6 + age * 3.4;
                d.add(x, y, floor + 0.1 + age * 0.7, size, size, 0.5 * (1 - age) + 0.06, age > 0.7 ? (age - 0.7) * 1.2 : 0);
            }
        }
        d.lay();
    }

    /** Places on the ground the stream sets alight, burning on after it and then smoking. */
    private static void sites(Dabs d, Scene.Breath b) {
        double base = StrictMath.atan2(b.dy(), b.dx()), floor = b.floorZ();
        for (int k = 0; k < SITES; k++) {
            // where the stream comes down to the ground, near its middle
            double dist = 2.3 + 4.7 * Noise.unit(k, 1, b.seed() + 11), a = base + (Noise.unit(k, 2, b.seed() + 11) - 0.5) * 2 * HALF * 0.55;
            double x = b.hx() + StrictMath.cos(a) * dist, y = b.hy() + StrictMath.sin(a) * dist;
            if (b.geo().blocked(x, y)) continue;
            double lit = dist / SPEED;
            double heat;
            if (b.stage() == 1) {
                if (b.timer() < lit) continue;
                heat = Math.min(1, (b.timer() - lit) / 8.0);
            } else {
                heat = Math.max(0, 1 - b.timer() / 70.0);
            }
            long t = b.stage() == 1 ? b.timer() : b.timer() + 200;
            if (heat > 0.02) {
                // a bed of embers lying on the ground, and soft tongues of flame licking up from it
                d.add(x, y, floor + 0.01, 3.2, 1.6, 0.28 * heat, 0);
                for (int j = 0; j < 3; j++) {
                    double jx = x + (j - 1) * 0.09, jy = y - (j - 1) * 0.05;
                    double tall = heat * (0.14 + 0.28 * Noise.smooth1(t / 9.0 + k * 3 + j * 1.7, b.seed() + 12));
                    double lean = 0.08 * (Noise.smooth1(t / 14.0 + k * 5 + j, b.seed() + 13) - 0.5);
                    for (int n = 0; n < 4; n++) {
                        double f = n / 3.0;
                        d.add(jx + lean * f, jy - lean * f, floor + tall * f, 1.6 - 0.6 * f, 1.9 - 0.7 * f, 0.36 * (1 - 0.55 * f), 0);
                    }
                }
            }
            if (b.stage() == 2) {
                // smoke rising and drifting from the burnt place
                for (int j = 0; j < 2; j++) {
                    double age = (b.timer() + j * 37 + k * 11) % 80 / 80.0;
                    if (age * 80 > b.timer() + j * 37) continue;
                    double sx = x + age * 0.5, sy = y - age * 0.2, sz = floor + 0.2 + age * 1.3;
                    double size = 1.8 + age * 3;
                    d.add(sx, sy, sz, size, size, 0, 0.32 * (1 - age));
                }
            }
        }
    }

    /** The ground in the fire's path, darkened where the stream has passed and glowing a little afterwards. */
    private static void scorch(Ctx c, Scene.Breath b) {
        double len = Catalog.Dragon.FIRE_LENGTH, floor = b.floorZ();
        double front = b.stage() == 1 ? Math.min(len, b.timer() * SPEED) : len;
        double fade = b.stage() == 1 ? 1 : Math.max(0, 1 - b.timer() / 150.0);
        if (fade <= 0) return;
        double tan = StrictMath.tan(HALF);
        // the cone's corners on the screen
        double ex = b.hx() + b.dx() * front, ey = b.hy() + b.dy() * front, half = tan * front;
        double[][] pts = { { b.hx(), b.hy() }, { ex - b.dy() * half, ey + b.dx() * half }, { ex + b.dy() * half, ey - b.dx() * half } };
        double minx = 1e9, maxx = -1e9, miny = 1e9, maxy = -1e9;
        for (double[] p : pts) {
            double sx = Projection.sx(p[0], p[1]), sy = Projection.sy(p[0], p[1], floor);
            minx = Math.min(minx, sx); maxx = Math.max(maxx, sx); miny = Math.min(miny, sy); maxy = Math.max(maxy, sy);
        }
        int tx0 = Math.max(0, (int) Math.floor(minx / 2) - c.ox()), tx1 = Math.min(c.w() - 1, (int) Math.ceil(maxx / 2) - c.ox());
        int ty0 = Math.max(0, (int) Math.floor(miny / 2) - c.oy()), ty1 = Math.min(c.h() - 1, (int) Math.ceil(maxy / 2) - c.oy());
        for (int ty = ty0; ty <= ty1; ty++) {
            double ay = 2.0 * (c.oy() + ty) + 1;
            for (int tx = tx0; tx <= tx1; tx++) {
                int i = ty * c.w() + tx, a = c.aux()[i];
                if (a == 0 || (a >> SLOT_SHIFT & 7) != 0 || (a >> FACE_SHIFT & 3) != TOP || (a & EMISSIVE) != 0) continue;
                double z = unpackZ(a);
                if (Math.abs(z - floor) > 0.05) continue;
                double ax = 2.0 * (c.ox() + tx) + 1;
                double x = Projection.worldX(ax, ay, z), y = Projection.worldY(ax, ay, z);
                double dx = x - b.hx(), dy = y - b.hy(), along = dx * b.dx() + dy * b.dy();
                if (along < 0.6 || along > front) continue;
                double across = Math.abs(dx * -b.dy() + dy * b.dx());
                if (across > tan * along * 0.95) continue;
                if (b.geo().blocked(x, y)) continue;
                double n = Noise.unit(c.ox() + tx, c.oy() + ty, b.seed() + 21);
                float k = (float) (1 - 0.42 * fade * (0.8 + 0.2 * n));
                c.color()[i] = LightPass.scale(c.color()[i], k, k * 0.96f, k * 0.94f);
                if (b.stage() == 2 && n < 0.05 * fade) {
                    c.color()[i] = n < 0.025 * fade ? 0xffa040 : 0xd85a1c;
                    c.aux()[i] = a | EMISSIVE;
                }
            }
        }
    }

    /** One pixel of a spark, glowing, hidden behind anything nearer. */
    private static void spark(Ctx c, double x, double y, double z, int col) {
        int tx = (int) Math.floor(Projection.sx(x, y) / 2) - c.ox(), ty = (int) Math.floor(Projection.sy(x, y, z) / 2) - c.oy();
        if (tx < 0 || ty < 0 || tx >= c.w() || ty >= c.h()) return;
        int i = ty * c.w() + tx, a = c.aux()[i];
        if (a != 0 && (a >> SLOT_SHIFT & 7) == 0 && (a >> FACE_SHIFT & 3) != FLAT && unpackZ(a) > z + 0.06) return;
        c.color()[i] = LightPass.mix(c.color()[i], col, 0.9);
        c.aux()[i] = a | EMISSIVE;
    }

    /**
     * Soft dabs of heat and smoke gathered for one frame, then laid over the picture. Each dab fades from its middle
     * as a bell curve (wide sx and high sy, in pixels). A dab is hidden behind anything nearer in the frame.
     */
    private static final class Dabs {
        private final Ctx c;
        private final int timer;
        private final long seed;
        private final double player;
        private double[] v = new double[8 * 64];
        private int n;

        Dabs(Ctx c, int timer, long seed, double player) {
            this.c = c;
            this.timer = timer;
            this.seed = seed;
            this.player = player;
        }

        void add(double x, double y, double z, double sx, double sy, double heat, double smoke) {
            if (heat <= 0 && smoke <= 0) return;
            if ((n + 1) * 8 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
            int k = n++ * 8;
            v[k] = Projection.sx(x, y) / 2 - c.ox();
            v[k + 1] = Projection.sy(x, y, z) / 2 - c.oy();
            v[k + 2] = z;
            v[k + 3] = Math.max(0.6, sx);
            v[k + 4] = Math.max(0.6, sy);
            v[k + 5] = heat;
            v[k + 6] = smoke;
            v[k + 7] = x + y;
        }

        void lay() {
            if (n == 0) return;
            // the area the dabs cover
            double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
            for (int k = 0; k < n * 8; k += 8) {
                x0 = Math.min(x0, v[k] - 2.4 * v[k + 3]);
                x1 = Math.max(x1, v[k] + 2.4 * v[k + 3]);
                y0 = Math.min(y0, v[k + 1] - 2.4 * v[k + 4]);
                y1 = Math.max(y1, v[k + 1] + 2.4 * v[k + 4]);
            }
            int bx0 = Math.max(0, (int) Math.floor(x0)), by0 = Math.max(0, (int) Math.floor(y0));
            int bx1 = Math.min(c.w() - 1, (int) Math.ceil(x1)), by1 = Math.min(c.h() - 1, (int) Math.ceil(y1));
            if (bx1 < bx0 || by1 < by0) return;
            int bw = bx1 - bx0 + 1, bh = by1 - by0 + 1;
            float[] heat = new float[bw * bh], smoke = new float[bw * bh];
            for (int k = 0; k < n * 8; k += 8) {
                double cx = v[k], cy = v[k + 1], z = v[k + 2], sx = v[k + 3], sy = v[k + 4];
                float hh = (float) v[k + 5], ss = (float) v[k + 6];
                // a flame farther into the picture than the player is hidden by her, whatever its height
                boolean behindPlayer = v[k + 7] < player - 0.15;
                double ix = 1 / (2 * sx * sx), iy = 1 / (2 * sy * sy);
                int tx0 = Math.max(bx0, (int) Math.floor(cx - 2.4 * sx)), tx1 = Math.min(bx1, (int) Math.ceil(cx + 2.4 * sx));
                int ty0 = Math.max(by0, (int) Math.floor(cy - 2.4 * sy)), ty1 = Math.min(by1, (int) Math.ceil(cy + 2.4 * sy));
                for (int ty = ty0; ty <= ty1; ty++) {
                    double dy = ty + 0.5 - cy, ey = dy * dy * iy;
                    if (ey > 6) continue;
                    for (int tx = tx0; tx <= tx1; tx++) {
                        double dx = tx + 0.5 - cx, e = dx * dx * ix + ey;
                        if (e > 6) continue;
                        int i = ty * c.w() + tx, a = c.aux()[i];
                        if (a != 0 && (a >> SLOT_SHIFT & 7) == 0 && (a >> FACE_SHIFT & 3) != FLAT && unpackZ(a) > z + 0.06) continue;
                        if (behindPlayer && (a & PLAYER) != 0) continue;
                        float wgt = FALL[(int) (e * 64)];
                        int j = (ty - by0) * bw + tx - bx0;
                        heat[j] += hh * wgt;
                        smoke[j] += ss * wgt;
                    }
                }
            }
            for (int ty = by0; ty <= by1; ty++) {
                for (int tx = bx0; tx <= bx1; tx++) {
                    int j = (ty - by0) * bw + tx - bx0, i = ty * c.w() + tx;
                    float hh = heat[j], ss = smoke[j];
                    if (hh < 0.03f && ss < 0.02f) continue;
                    // turbulence rolling through the fire: tongues and billows instead of smooth blobs
                    double gx = (c.ox() + tx) * 0.16, gy = (c.oy() + ty) * 0.21;
                    double churn = Noise.smooth2(gx - timer * 0.21, gy + timer * 0.13, seed + 61) * 0.65
                        + Noise.smooth2(gx * 2.3 + timer * 0.17, gy * 2.3 + timer * 0.29, seed + 63) * 0.35;
                    hh *= (float) (0.55 + 0.9 * churn);
                    ss *= (float) (0.6 + 0.8 * churn);
                    if (ss > 0.02f) c.color()[i] = LightPass.mix(c.color()[i], SMOKE, Math.min(0.75, ss * 0.9));
                    if (hh < 0.06f) continue;
                    // the flame lies over the picture as light: thin at the edges, solid and bright where it is hot
                    double cover = smooth((hh - 0.06) / 0.5);
                    c.color()[i] = LightPass.mix(c.color()[i], ramp(hh), 0.95 * cover);
                    if (hh > 0.42f) c.aux()[i] |= EMISSIVE;
                }
            }
        }
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** The colour of an amount of heat, blended between the stops of the ramp. */
    static int ramp(double heat) {
        if (heat <= RAMP_AT[0]) return RAMP[0];
        for (int k = 1; k < RAMP_AT.length; k++) {
            if (heat <= RAMP_AT[k]) return LightPass.mix(RAMP[k - 1], RAMP[k], (heat - RAMP_AT[k - 1]) / (RAMP_AT[k] - RAMP_AT[k - 1]));
        }
        return RAMP[RAMP.length - 1];
    }
}
