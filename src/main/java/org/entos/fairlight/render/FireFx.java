package org.entos.fairlight.render;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.scene.FireGeometry;
import org.entos.fairlight.scene.Noise;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

import static org.entos.fairlight.render.TexelRaster.*;

/**
 * The dragon's breath, drawn after the light. Sparks are drawn into the mouth while it breathes in; then a stream
 * of flames pours from the mouth, spreads, sinks towards the ground and breaks on stones, setting the ground
 * alight where it passes; afterwards the ground smoulders and smokes. Nothing is kept between frames: every flame
 * is placed from the tick, so the same moment always looks the same.
 */
final class FireFx {
    private FireFx() { }

    private static final int STREAM = 460, LIFE = 22, SITES = 30;
    private static final double SPEED = 0.34, HALF = Math.toRadians(Catalog.Dragon.FIRE_HALF_ANGLE);
    private static final int[] HEAT = { 0xfff6d0, 0xffe08a, 0xffb040, 0xff7a20, 0xe04818, 0xa02810 };
    private static final double[] BAYER = { 0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5 };

    static void apply(int[] color, int[] aux, int w, int h, int ox, int oy, Scene scene) {
        Scene.Breath b = scene.breath;
        if (b == null) return;
        Ctx c = new Ctx(color, aux, w, h, ox, oy);
        if (b.stage() == 0) inhale(c, b);
        else {
            scorch(c, b);
            sites(c, b);
            if (b.stage() == 1) stream(c, b);
        }
    }

    private record Ctx(int[] color, int[] aux, int w, int h, int ox, int oy) { }

    /** Sparks drawn in towards the mouth, faster as the breath goes on. */
    private static void inhale(Ctx c, Scene.Breath b) {
        for (int k = 0; k < 26; k++) {
            int period = 30 - k % 7;
            double p = Math.floorMod(b.timer() + k * 5, period) / (double) period;
            double a = Noise.unit(k, b.timer() / period, b.seed() + 31) * 2 * Math.PI, rr = (1.0 + 0.7 * Noise.unit(k, 3, b.seed())) * (1 - p);
            double x = b.mx() + StrictMath.cos(a) * rr, y = b.my() + StrictMath.sin(a) * rr, z = b.mz() + (Noise.unit(k, 4, b.seed()) - 0.4) * rr;
            disc(c, x, y, z, 0, p > 0.6 ? 0xffd070 : 0xff8a30, 1, true);
        }
    }

    /** The stream of flames from the mouth. */
    private static void stream(Ctx c, Scene.Breath b) {
        double base = StrictMath.atan2(b.dy(), b.dx()), len = Catalog.Dragon.FIRE_LENGTH;
        FireGeometry geo = b.geo();
        double floor = b.floorZ(), lift = Math.max(0.1, b.mz() - floor - 0.35);
        for (int i = 0; i < STREAM; i++) {
            double offset = i * (double) LIFE / STREAM;
            double since = b.timer() - offset;
            if (since < 0) continue;
            long gen = (long) Math.floor(since / LIFE);
            double age = since - gen * LIFE, f = age / LIFE;
            double u = Noise.unit(i, gen, b.seed() + 1), v = Noise.unit(i, gen, b.seed() + 2), q = Noise.unit(i, gen, b.seed() + 3);
            double ang = base + (u - 0.5) * 2 * HALF * 0.92;
            double ca = StrictMath.cos(ang), sa = StrictMath.sin(ang);
            double s = Math.min(len, age * SPEED * (0.85 + 0.3 * v)) + 0.2;
            // where the flame starts, at the mouth, and how far it can go before something stops it
            double hit = geo.firstHit(ca, sa);
            double x, y, z;
            boolean splash = s > hit - 0.05;
            if (!splash) {
                x = b.hx() + ca * s;
                y = b.hy() + sa * s;
                double k = Math.max(0, 1 - s / 2.6);
                z = floor + 0.35 + lift * k * k + 0.12 * (q - 0.5) * Math.min(1, s / 2);
            } else {
                // broken on a stone: it climbs the face and spreads along it, never past it
                double over = s - hit;
                double px = -sa, py = ca, side = (q - 0.5) * 2 * over * 0.6;
                x = b.hx() + ca * (hit - 0.08) + px * side;
                y = b.hy() + sa * (hit - 0.08) + py * side;
                z = floor + 0.35 + over * 0.55;
                if (z > floor + 1.25) continue;
            }
            double size = 1.6 + f * 5 + Math.min(2, s * 0.3);
            int col = HEAT[Math.min(HEAT.length - 1, (int) (f * HEAT.length * 0.98 + (q - 0.5) * 0.8))];
            if (f > 0.86) {
                // the last of it, dark smoke
                disc(c, x, y, z + (f - 0.86) * 2, size + 1, 0x2c2624, 0.5, false);
            } else {
                disc(c, x, y, z, size, col, f < 0.2 ? 1 : 0.9, true);
            }
        }
        // a bright core along the middle of the stream, as far as it has reached and nothing stops it
        double reach = Math.min(Math.min(len, b.timer() * SPEED + 0.3), geo.firstHit(b.dx(), b.dy()) - 0.05);
        for (double s = 0; s < reach; s += 0.12) {
            double k = Math.max(0, 1 - s / 2.6), z = floor + 0.35 + lift * k * k;
            double wob = 0.05 * (Noise.unit((long) (s * 10), b.timer() / 2, b.seed() + 5) - 0.5);
            disc(c, b.hx() + b.dx() * s - b.dy() * wob, b.hy() + b.dy() * s + b.dx() * wob, z, 1.2 + s * 0.45, s < 0.8 ? 0xfff2c0 : 0xffd070,
                1, true);
        }
    }

    /** Places on the ground the stream sets alight, burning on after it and then smoking. */
    private static void sites(Ctx c, Scene.Breath b) {
        double base = StrictMath.atan2(b.dy(), b.dx()), floor = b.floorZ();
        for (int k = 0; k < SITES; k++) {
            // where the stream comes down to the ground, near its middle
            double d = 2.3 + 4.7 * Noise.unit(k, 1, b.seed() + 11), a = base + (Noise.unit(k, 2, b.seed() + 11) - 0.5) * 2 * HALF * 0.55;
            double x = b.hx() + StrictMath.cos(a) * d, y = b.hy() + StrictMath.sin(a) * d;
            if (b.geo().blocked(x, y)) continue;
            double lit = d / SPEED;
            double heat;
            if (b.stage() == 1) {
                if (b.timer() < lit) continue;
                heat = Math.min(1, (b.timer() - lit) / 8.0);
            } else {
                heat = Math.max(0, 1 - b.timer() / 70.0);
            }
            long t = b.stage() == 1 ? b.timer() : b.timer() + 200;
            if (heat > 0.02) {
                // a bed of embers, and thin tongues of flame licking up from it
                disc(c, x, y, floor + 0.01, 1.5, 0xd85a1c, 0.8 * heat, true);
                for (int j = 0; j < 2; j++) {
                    double jx = x + (j - 0.5) * 0.06, jy = y - (j - 0.5) * 0.06;
                    double tall = heat * (0.12 + 0.24 * Noise.unit(k * 3 + j, t / 3, b.seed() + 12));
                    double lean = 0.04 * (Noise.unit(k * 3 + j, t / 5, b.seed() + 13) - 0.5);
                    for (double zz = 0; zz < tall; zz += 0.03) {
                        double f = zz / Math.max(0.01, tall);
                        int col = f < 0.3 ? 0xffe090 : f < 0.65 ? 0xff9a30 : 0xd84a18;
                        disc(c, jx + lean * f, jy - lean * f, floor + zz, 0, col, 1, true);
                    }
                }
            }
            if (b.stage() == 2) {
                // smoke rising and drifting from the burnt place
                for (int j = 0; j < 2; j++) {
                    double age = (b.timer() + j * 37 + k * 11) % 80 / 80.0;
                    if (age * 80 > b.timer() + j * 37) continue;
                    double sx = x + age * 0.5, sy = y - age * 0.2, sz = floor + 0.2 + age * 1.3;
                    disc(c, sx, sy, sz, 1.5 + age * 2.5, 0x3a3532, 0.42 * (1 - age), false);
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

    /**
     * A round dab of colour around a world point, radius in pixels, its edge dithered. Hidden behind anything
     * nearer in the frame; flames glow (emissive), smoke does not.
     */
    private static void disc(Ctx c, double x, double y, double z, double radius, int col, double alpha, boolean glow) {
        int cx = (int) Math.floor(Projection.sx(x, y) / 2) - c.ox(), cy = (int) Math.floor(Projection.sy(x, y, z) / 2) - c.oy();
        int r = (int) Math.ceil(radius);
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int tx = cx + dx, ty = cy + dy;
                if (tx < 0 || ty < 0 || tx >= c.w() || ty >= c.h()) continue;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d > radius + 0.5) continue;
                double cover = alpha * Math.min(1, 1.3 - d / (radius + 0.5));
                if (cover * 16 <= BAYER[((c.ox() + tx) & 3) | ((c.oy() + ty) & 3) << 2]) continue;
                int i = ty * c.w() + tx, a = c.aux()[i];
                if (a != 0 && (a >> SLOT_SHIFT & 7) == 0 && (a >> FACE_SHIFT & 3) != FLAT && unpackZ(a) > z + 0.06) continue;
                c.color()[i] = glow ? LightPass.mix(c.color()[i], col, 0.9) : LightPass.mix(c.color()[i], col, Math.min(0.8, alpha + 0.2));
                if (glow) c.aux()[i] = (a == 0 ? 0 : a) | EMISSIVE;
            }
        }
    }
}
