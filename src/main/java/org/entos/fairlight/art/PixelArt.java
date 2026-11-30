package org.entos.fairlight.art;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.render.Surface;
import org.entos.fairlight.render.TexelRaster;
import org.entos.fairlight.scene.DepthSorter;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Noise;

import java.util.ArrayList;
import java.util.List;

import static org.entos.fairlight.art.Materials.*;

/**
 * The game's pixel art, drawn by code into the pixel frame. Every thing is built from small boxes with
 * materials, so it follows the world's projection and light. Animation follows the world tick.
 */
public final class PixelArt {
    private static final Surface MORTAR = flat(new int[] { 0x25242b }, 0, 0);
    private static final Surface DARK = flat(new int[] { 0x101014 }, 0, 0);
    private static final Surface EYE = flat(new int[] { 0x1a1010 }, 0, 0);
    private static final Surface EMBER_EYE = emissive(new int[] { 0xff6a20, 0xffb040 }, 0.7);
    private static final Surface DRAGON_EYE = emissive(new int[] { 0xffd040, 0xfff0a0 }, 0.7);

    /**
     * Animation frame of an item, so that pictures of still things can be kept per frame.
     * 0 for things that never change.
     */
    public static int frame(DrawItem it) {
        long t = it.phase();
        long seed = (long) (it.box().centreX() * 7 + it.box().centreY() * 13);
        String s = it.sprite();
        if (it.kind() == DrawItem.Kind.WALL && ("treeline".equals(s) || "burnttrees".equals(s))) {
            return (int) Math.floorMod(t / 30 + seed, 4);
        }
        if (it.kind() != DrawItem.Kind.BODY) return 0;
        return switch (s) {
            case "torch", "walltorch", "brazier", "candle", "forge", "hearth", "lantern" -> (int) Math.floorMod(t / 5 + seed, 8);
            case "tree" -> (int) Math.floorMod(t / 26 + seed, 4);
            case "well", "spring" -> (int) Math.floorMod(t / 9, 8);
            default -> 0;
        };
    }

    /**
     * Draws one item.
     *
     * @param bounds the space's {minX, minY, maxX, maxY, floorZ}, for darker floors along the walls
     */
    public void paint(TexelRaster r, DrawItem it, double[] bounds) {
        Bounds3D b = it.box();
        switch (it.kind()) {
            case FLOOR -> r.box(b.minX(), b.minY(), b.maxZ(), b.maxX(), b.maxY(), b.maxZ(), floor(it.sprite(), bounds), null, null);
            case WALL -> wall(r, it, false, bounds);
            case PLINTH -> wall(r, it, true, bounds);
            case FRAME -> box(r, b, wood(DARKWOOD, 0.5, b.sizeX() > b.sizeY(), 3));
            case BARS -> bars(r, b);
            case DOOR -> door(r, it);
            case HATCH -> hatch(r, b);
            case EFFECT -> effect(r, it);
            case BODY -> body(r, it);
        }
    }

    private static void box(TexelRaster r, Bounds3D b, Surface s) {
        r.box(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ(), s);
    }

    private static void box(TexelRaster r, double x0, double y0, double z0, double x1, double y1, double z1, Surface s) {
        r.box(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1), s);
    }

    // ---- walls -------------------------------------------------------------

    private void wall(TexelRaster r, DrawItem it, boolean plinth, double[] bounds) {
        Bounds3D b = it.box();
        boolean alongX = b.sizeX() >= b.sizeY();
        double len = alongX ? b.sizeX() : b.sizeY();
        switch (it.sprite()) {
            case "treeline", "burnttrees" -> {
                boolean burnt = "burnttrees".equals(it.sprite());
                if (plinth) {
                    box(r, b, burnt ? flat(CHAR, 0.4, 0.3) : foliage(5));
                    return;
                }
                box(r, b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.minZ() + 0.3, burnt ? flat(BURNT, 0.35, 0.3) : foliage(6));
                int n = Math.max(1, (int) Math.round(len / 0.7));
                int frame = frame(it);
                for (int i = 0; i < n; i++) {
                    double t = (i + 0.5) * len / n;
                    double x = alongX ? b.minX() + t : b.centreX(), y = alongX ? b.centreY() : b.minY() + t;
                    double h = b.sizeZ() * (0.82 + 0.16 * Noise.unit((long) (x * 8), (long) (y * 8), 3));
                    if (burnt) deadTree(r, x, y, b.minZ(), h);
                    else fir(r, x, y, b.minZ(), h, 0.34, (frame + i) % 4);
                }
            }
            case "haze" -> {
                // the field's edge: low drifts of ash
                double top = b.minZ() + (plinth ? 0.15 : 0.35);
                box(r, b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), top, flat(ASH, 0.45, 0.4));
            }
            default -> {
                // damp and moss grow from the floor of the space, not from the bottom of each piece
                Surface stone = ashlar(bounds != null ? bounds[4] : b.minZ());
                box(r, b, stone);
                if ("parapet".equals(it.sprite()) && !plinth) {
                    // merlons along the top
                    int n = (int) Math.floor(len / 0.5);
                    for (int i = 0; i < n; i += 2) {
                        double a = (alongX ? b.minX() : b.minY()) + i * 0.5, c = Math.min(a + 0.5, alongX ? b.maxX() : b.maxY());
                        if (alongX) box(r, a, b.minY(), b.maxZ(), c, b.maxY(), b.maxZ() + 0.3, stone);
                        else box(r, b.minX(), a, b.maxZ(), b.maxX(), c, b.maxZ() + 0.3, stone);
                    }
                }
            }
        }
    }

    private static void bars(TexelRaster r, Bounds3D b) {
        Surface iron = metal(IRON, 0.45, 0.5);
        boolean alongX = b.sizeX() > b.sizeY();
        double len = alongX ? b.sizeX() : b.sizeY();
        int n = Math.max(2, (int) Math.round(len / 0.18));
        for (int i = 0; i <= n; i++) {
            double t = len * i / n;
            double x = alongX ? b.minX() + t : b.centreX(), y = alongX ? b.centreY() : b.minY() + t;
            r.line(x, y, b.minZ(), x, y, b.maxZ(), iron, alongX ? TexelRaster.YF : TexelRaster.XF);
        }
        for (double f : new double[] { 0.25, 0.75 }) {
            double z = b.minZ() + b.sizeZ() * f;
            if (alongX) r.line(b.minX(), b.centreY(), z, b.maxX(), b.centreY(), z, iron, TexelRaster.YF);
            else r.line(b.centreX(), b.minY(), z, b.centreX(), b.maxY(), z, iron, TexelRaster.XF);
        }
    }

    static int lockColour(String door) {
        return switch (door) {
            case "chapel" -> 0x4a7ad0;
            case "tower" -> 0x4ab06a;
            case "fieldgate" -> 0xd04a4a;
            case "armoury" -> 0xa05ad0;
            default -> 0xe0c040;
        };
    }

    private void door(TexelRaster r, DrawItem it) {
        Bounds3D b = it.box();
        String st = it.state();
        boolean low = st.startsWith("low");
        String tag = st.contains("|") ? st.substring(st.indexOf('|') + 1) : "plain:";
        String lock = tag.substring(0, Math.max(0, tag.indexOf(':'))), name = tag.substring(tag.indexOf(':') + 1);
        boolean alongX = b.sizeX() > b.sizeY();
        if ("grille".equals(it.sprite())) {
            if (low) box(r, b, metal(IRON, 0.4, b.sizeZ()));
            else bars(r, b);
        } else {
            box(r, b, wood(DARKWOOD, 0.55, !alongX, 9));
            if (!low) {
                Surface iron = metal(IRON, 0.35, 0.1);
                for (double f : new double[] { 0.22, 0.78 }) {
                    double z = b.minZ() + b.sizeZ() * f;
                    if (alongX) box(r, b.minX(), b.maxY() - 0.01, z, b.maxX(), b.maxY(), z + 0.06, iron);
                    else box(r, b.maxX() - 0.01, b.minY(), z, b.maxX(), b.maxY(), z + 0.06, iron);
                }
            }
        }
        if (!lock.isEmpty() && !"plain".equals(lock)) {
            int col = "locked".equals(lock) ? lockColour(name) : 0x9a9a9a;
            Surface plate = flat(new int[] { mul(col, 0.55), col, mul(col, 1.3) }, 0.55, 0.3);
            double z = low ? b.maxZ() - 0.04 : b.minZ() + b.sizeZ() * 0.48;
            double a = (alongX ? b.minX() + b.sizeX() * 0.72 : b.minY() + b.sizeY() * 0.72);
            if (alongX) box(r, a, b.maxY() - 0.01, z, a + 0.12, b.maxY() + 0.01, z + 0.12, plate);
            else box(r, b.maxX() - 0.01, a, z, b.maxX() + 0.01, a + 0.12, z + 0.12, plate);
        }
    }

    private static void hatch(TexelRaster r, Bounds3D b) {
        r.box(b.minX(), b.minY(), b.maxZ(), b.maxX(), b.maxY(), b.maxZ(), wood(DARKWOOD, 0.55, false, 13), null, null);
        Surface iron = metal(IRON, 0.5, 0.05);
        box(r, b.centreX() - 0.1, b.maxY() - 0.35, b.maxZ(), b.centreX() + 0.1, b.maxY() - 0.3, b.maxZ() + 0.03, iron);
    }

    static int mul(int rgb, double f) {
        int rr = (int) Math.min(255, (rgb >> 16 & 255) * f), g = (int) Math.min(255, (rgb >> 8 & 255) * f), bb = (int) Math.min(255, (rgb & 255) * f);
        return rr << 16 | g << 8 | bb;
    }

    // ---- trees -------------------------------------------------------------

    private static void fir(TexelRaster r, double x, double y, double z, double h, double rad, int sway) {
        Surface bark = bark(BARK);
        box(r, x - 0.06, y - 0.06, z, x + 0.06, y + 0.06, z + h * 0.3, bark);
        double[] lean = { 0, 0.02, 0.03, 0.015 };
        for (int k = 0; k < 4; k++) {
            double rr = rad * (1 - k * 0.21), z0 = z + h * (0.18 + k * 0.19), z1 = z0 + h * 0.24;
            double dx = lean[sway] * (k + 1);
            box(r, x - rr + dx, y - rr - dx * 0.5, z0, x + rr + dx, y + rr - dx * 0.5, z1, foliage(7 + k));
        }
    }

    private static void deadTree(TexelRaster r, double x, double y, double z, double h) {
        Surface c = bark(CHAR);
        box(r, x - 0.08, y - 0.08, z, x + 0.08, y + 0.08, z + h, c);
        box(r, x, y - 0.03, z + h * 0.6, x + 0.3, y + 0.03, z + h * 0.66, c);
        box(r, x - 0.25, y - 0.03, z + h * 0.45, x, y + 0.03, z + h * 0.5, c);
        r.dot(x + 0.05, y + 0.08, z + h * 0.3, emissive(COAL, 0.75), TexelRaster.YF, 1);
    }

    // ---- effects -----------------------------------------------------------

    private void effect(TexelRaster r, DrawItem it) {
        Bounds3D b = it.box();
        switch (it.sprite()) {
            case "fire" -> {
                String[] s = it.state().split(",");
                double hx = Double.parseDouble(s[0]), hy = Double.parseDouble(s[1]), ex = Double.parseDouble(s[2]),
                    ey = Double.parseDouble(s[3]), z = Double.parseDouble(s[4]);
                double dx = ex - hx, dy = ey - hy, len = Math.hypot(dx, dy), nx = -dy / len, ny = dx / len;
                int flick = (int) (it.phase() % 6);
                double[] reach = { 1.0, 0.8, 0.58 };
                double[] level = { 0.35, 0.65, 0.95 };
                for (int k = 0; k < 3; k++) {
                    double rr = reach[k] - (flick % 3) * 0.02, wdt = StrictMath.tan(Math.toRadians(15)) * len * rr * (1 - k * 0.25);
                    double tx = hx + dx * rr, ty = hy + dy * rr;
                    r.poly(new double[][] { { hx, hy, z }, { tx + nx * wdt, ty + ny * wdt, 0.12 }, { tx, ty, 0.12 + (flick % 2) * 0.1 },
                        { tx - nx * wdt, ty - ny * wdt, 0.12 } }, emissive(FLAME, level[k]), TexelRaster.TOP);
                }
            }
            case "spark" -> {
                double age = Math.min(1, it.phase() / Math.max(1.0, Double.parseDouble(it.state())));
                double rad = 0.05 + 0.25 * age;
                Surface hot = emissive(FLAME, 1 - age * 0.6);
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3 + (it.phase() % 2) * 0.3;
                    r.dot(b.centreX() + StrictMath.cos(a) * rad, b.centreY() + StrictMath.sin(a) * rad, b.minZ() + 0.05 * k % 2,
                        hot, TexelRaster.FLAT, 1);
                }
            }
            case "dust", "ash" -> {
                boolean ash = "ash".equals(it.sprite());
                double age = Math.min(1, it.phase() / Math.max(1.0, Double.parseDouble(it.state())));
                int n = (int) Math.round((ash ? 10 : 7) * (1 - age * 0.7));
                Surface s = flat(ash ? ASH : DIRT, ash ? 0.2 : 0.85, 0.2);
                for (int k = 0; k < n; k++) {
                    double a = 2 * Math.PI * k / n + Noise.unit(k, 3, 7);
                    double rad = 0.15 + 0.5 * age * (0.7 + 0.3 * Noise.unit(k, 5, 11));
                    double z = b.minZ() + (ash ? 1.1 : 0.25) * age * (0.5 + 0.5 * Noise.unit(k, 9, 13));
                    r.dot(b.centreX() + StrictMath.cos(a) * rad, b.centreY() + StrictMath.sin(a) * rad, z, s, TexelRaster.FLAT, 1);
                }
            }
            default -> { }
        }
    }

    // ---- figures: parts in the figure's own frame ---------------------------

    /** A part of a figure: u forward, v to the side, w up, relative to the figure's foot. */
    private record Part(double u0, double v0, double w0, double u1, double v1, double w1, Surface s) { }

    private static void figure(TexelRaster r, DrawItem it, List<Part> parts) {
        Bounds3D b = it.box();
        double cx = b.centreX(), cy = b.centreY(), z = b.minZ();
        int fx = it.facing().cardinal().dx, fy = it.facing().cardinal().dy;
        List<Bounds3D> boxes = new ArrayList<>();
        for (Part p : parts) {
            double x0 = cx + p.u0 * fx - p.v0 * fy, y0 = cy + p.u0 * fy + p.v0 * fx;
            double x1 = cx + p.u1 * fx - p.v1 * fy, y1 = cy + p.u1 * fy + p.v1 * fx;
            boxes.add(new Bounds3D(Math.min(x0, x1), Math.min(y0, y1), z + p.w0, Math.max(x0, x1), Math.max(y0, y1), z + p.w1));
        }
        // painter's order among the parts, by the same rule as the scene
        Integer[] order = new Integer[parts.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        for (int i = 1; i < order.length; i++) {
            for (int j = i; j > 0; j--) {
                Bounds3D a = boxes.get(order[j - 1]), c = boxes.get(order[j]);
                int cmp = DepthSorter.compare(a, c);
                if (cmp > 0 || (cmp == 0 && key(a) > key(c) + 1e-9)) {
                    Integer t = order[j - 1];
                    order[j - 1] = order[j];
                    order[j] = t;
                } else break;
            }
        }
        r.local = true;
        r.localX = cx;
        r.localY = cy;
        r.localZ = z;
        for (int i : order) {
            Bounds3D q = boxes.get(i);
            r.box(q.minX(), q.minY(), q.minZ(), q.maxX(), q.maxY(), q.maxZ(), parts.get(i).s);
        }
        r.local = false;
    }

    private static double key(Bounds3D b) { return b.centreX() + b.centreY() + b.minZ() * 2; }

    /** A world point in the figure's frame, for single-pixel details such as eyes. */
    private static double[] at(DrawItem it, double u, double v, double w) {
        Bounds3D b = it.box();
        int fx = it.facing().cardinal().dx, fy = it.facing().cardinal().dy;
        return new double[] { b.centreX() + u * fx - v * fy, b.centreY() + u * fy + v * fx, b.minZ() + w };
    }

    private static final double[] SWING = { 0, 0.07, 0.1, 0.07, 0, -0.07, -0.1, -0.07 };

    private static int walkFrame(DrawItem it, double speed) { return (int) Math.floorMod((long) (it.phase() / speed), 8); }

    private void human(TexelRaster r, DrawItem it, Surface tunic, Surface legs, Surface boots, Surface skin, Surface hair,
                       boolean armoured, Surface helm, Surface plume) {
        String st = it.state();
        double H = it.box().sizeZ();
        List<Part> p = new ArrayList<>();
        if ("dead".equals(st)) {
            p.add(new Part(-0.45, -0.14, 0, 0.25, 0.14, 0.13, tunic));
            p.add(new Part(0.25, -0.09, 0, 0.42, 0.09, 0.15, armoured ? helm : skin));
            figure(r, it, p);
            return;
        }
        boolean moving = st.equals("walk") || st.equals("run") || st.equals("chase") || st.equals("return") || st.equals("push");
        double sw = moving ? SWING[walkFrame(it, st.equals("run") || st.equals("chase") ? 4 : 6)] * (st.equals("run") ? 1.3 : 1) : 0;
        boolean attack = st.equals("attack");
        boolean push = st.equals("push");
        double lift = st.equals("jump") ? 0.06 : 0;
        boolean hurt = st.equals("hurt");
        Surface body = hurt ? cloth(CLOTH_RED, 0.75) : tunic;
        // legs and boots
        p.add(new Part(-0.05 + sw, -0.115, lift, 0.07 + sw, -0.025, 0.10 * H, boots));
        p.add(new Part(-0.05 - sw, 0.025, lift, 0.07 - sw, 0.115, 0.10 * H, boots));
        p.add(new Part(-0.045 + sw * 0.8, -0.11, 0.10 * H, 0.055 + sw * 0.8, -0.03, 0.43 * H, legs));
        p.add(new Part(-0.045 - sw * 0.8, 0.03, 0.10 * H, 0.055 - sw * 0.8, 0.11, 0.43 * H, legs));
        // body
        p.add(new Part(-0.10, -0.145, 0.40 * H, 0.10, 0.145, 0.55 * H, body));
        p.add(new Part(-0.09, -0.135, 0.55 * H, 0.09, 0.135, 0.77 * H, body));
        p.add(new Part(-0.095, -0.14, 0.50 * H, 0.095, 0.14, 0.545 * H, wood(LEATHER, 0.45, true, 3)));
        // arms
        double armA = attack ? 0.18 : push ? 0.14 : -sw;
        double armB = push ? 0.14 : sw;
        p.add(new Part(-0.045 + armA * 0.5, -0.205, 0.50 * H, 0.045 + armA, -0.145, 0.76 * H, body));
        p.add(new Part(-0.045 + armB * 0.5, 0.145, 0.50 * H, 0.045 + armB, 0.205, 0.76 * H, body));
        p.add(new Part(-0.03 + armA, -0.2, 0.45 * H, 0.04 + armA, -0.15, 0.51 * H, armoured ? helm : skin));
        p.add(new Part(-0.03 + armB, 0.15, 0.45 * H, 0.04 + armB, 0.2, 0.51 * H, armoured ? helm : skin));
        if (attack) p.add(new Part(0.10, -0.19, 0.55 * H, 0.62, -0.16, 0.60 * H, metal(STEEL, 0.6, 0.05)));
        else if (armoured) p.add(new Part(0.04, 0.21, 0.18 * H, 0.08, 0.24, 0.72 * H, metal(STEEL, 0.55, 0.7)));
        // head
        if (armoured) {
            p.add(new Part(-0.09, -0.09, 0.77 * H, 0.09, 0.09, 1.0 * H, helm));
            if (plume != null) p.add(new Part(-0.10, -0.02, 1.0 * H, 0.04, 0.02, 1.12 * H, plume));
        } else {
            p.add(new Part(-0.03, -0.04, 0.76 * H, 0.03, 0.04, 0.79 * H, skin));
            p.add(new Part(-0.075, -0.075, 0.79 * H, 0.075, 0.075, 0.95 * H, skin));
            p.add(new Part(-0.095, -0.085, 0.91 * H, 0.08, 0.085, 0.99 * H, hair));
            p.add(new Part(-0.095, -0.085, 0.80 * H, -0.04, 0.085, 0.93 * H, hair));
            p.add(new Part(-0.16, -0.03, 0.70 * H, -0.095, 0.03, 0.90 * H, hair));
        }
        figure(r, it, p);
        // eyes: one pixel each on the face, when it faces the viewer
        int fx = it.facing().cardinal().dx, fy = it.facing().cardinal().dy;
        if (fx > 0 || fy > 0) {
            Surface eye = armoured ? EMBER_EYE : EYE;
            double ew = armoured ? 0.9 * H : 0.87 * H;
            for (double v : new double[] { -0.04, 0.04 }) {
                double[] e = at(it, armoured ? 0.092 : 0.078, v, ew);
                r.dot(e[0], e[1], e[2], eye, fx > 0 ? TexelRaster.XF : TexelRaster.YF, 1);
            }
        }
        if ("alert".equals(st)) {
            double[] e = at(it, 0, 0, H + 0.18);
            r.dot(e[0], e[1], e[2], emissive(GOLD, 0.9), TexelRaster.FLAT, 2);
        }
    }

    private void hound(TexelRaster r, DrawItem it) {
        String st = it.state();
        boolean moving = st.equals("chase") || st.equals("return");
        double sw = moving ? SWING[walkFrame(it, 3)] : 0;
        Surface fur = strands(FUR, 0.5, 19), dark = strands(FUR, 0.3, 20);
        List<Part> p = new ArrayList<>();
        double s = 1.0;
        p.add(new Part(-0.28 + sw, -0.13, 0, -0.18 + sw, -0.05, 0.3 * s, dark));
        p.add(new Part(-0.28 - sw, 0.05, 0, -0.18 - sw, 0.13, 0.3 * s, dark));
        p.add(new Part(0.12 - sw, -0.13, 0, 0.22 - sw, -0.05, 0.3 * s, dark));
        p.add(new Part(0.12 + sw, 0.05, 0, 0.22 + sw, 0.13, 0.3 * s, dark));
        p.add(new Part(-0.32, -0.14, 0.27, 0.26, 0.14, 0.58, fur));
        p.add(new Part(0.22, -0.11, 0.40, 0.48, 0.11, 0.68, fur));
        p.add(new Part(0.46, -0.07, 0.42, 0.56, 0.07, 0.55, dark));
        p.add(new Part(0.24, -0.1, 0.66, 0.32, -0.05, 0.76, dark));
        p.add(new Part(0.24, 0.05, 0.66, 0.32, 0.1, 0.76, dark));
        p.add(new Part(-0.46, -0.04, 0.48, -0.32, 0.04, 0.66, dark));
        figure(r, it, p);
        int fx = it.facing().cardinal().dx, fy = it.facing().cardinal().dy;
        if (fx > 0 || fy > 0) {
            for (double v : new double[] { -0.06, 0.06 }) {
                double[] e = at(it, 0.485, v, 0.6);
                r.dot(e[0], e[1], e[2], EMBER_EYE, fx > 0 ? TexelRaster.XF : TexelRaster.YF, 1);
            }
        }
    }

    private void dragon(TexelRaster r, DrawItem it) {
        String st = it.state();
        boolean dead = st.equals("dead"), asleep = st.equals("sleep");
        Surface skin = dead ? flat(ASH, 0.4, 0.4) : scales(SCALE, 0.5);
        Surface dark = dead ? flat(ASH, 0.25, 0.3) : scales(SCALE, 0.3);
        Surface spine = dead ? flat(ASH, 0.55, 0.3) : flat(BONE, 0.55, 0.3);
        double squash = dead ? 0.35 : asleep ? 0.8 : 1;
        double run = st.equals("charge") ? SWING[walkFrame(it, 2)] * 1.6 : 0;
        List<Part> p = new ArrayList<>();
        p.add(new Part(-3.3, -0.12, 0.3 * squash, -2.6, 0.12, 0.5 * squash, dark));
        p.add(new Part(-2.6, -0.25, 0.35 * squash, -1.9, 0.25, 0.7 * squash, skin));
        p.add(new Part(-1.9, -0.4, 0.4 * squash, -1.2, 0.4, 0.95 * squash, skin));
        if (!dead) {
            p.add(new Part(-1.1 + run, -1.0, 0, -0.55 + run, -0.55, 0.6, dark));
            p.add(new Part(-1.1 - run, 0.55, 0, -0.55 - run, 1.0, 0.6, dark));
            p.add(new Part(0.45 - run, -1.0, 0, 1.0 - run, -0.55, 0.6, dark));
            p.add(new Part(0.45 + run, 0.55, 0, 1.0 + run, 1.0, 0.6, dark));
        }
        p.add(new Part(-1.3, -0.85, 0.5 * squash, 1.1, 0.85, 1.55 * squash, skin));
        for (int k = 0; k < 5; k++) {
            double u = -1.1 + k * 0.45;
            p.add(new Part(u, -0.08, 1.55 * squash, u + 0.2, 0.08, (1.75 + 0.06 * (k % 2)) * squash, spine));
        }
        if (!dead) p.add(new Part(1.0, -0.32, 0.9, 1.5, 0.32, 1.6, skin));
        figure(r, it, p);
        if (dead || asleep) return;
        Bounds3D b = it.box();
        int fx = it.facing().cardinal().dx, fy = it.facing().cardinal().dy;
        double flap = st.equals("charge") ? 0.6 : 1.8 + 0.3 * StrictMath.sin(it.phase() * 0.12);
        for (int side = -1; side <= 1; side += 2) {
            double[][] wing = { local(b, fx, fy, 0.4, side * 0.85, 1.5), local(b, fx, fy, -0.9, side * (0.85 + flap), 1.5 + flap * 0.55),
                local(b, fx, fy, -1.2, side * 0.85, 1.4) };
            r.poly(wing, scales(SCALE, side < 0 ? 0.22 : 0.35), TexelRaster.TOP);
            double[] a = wing[0], c = wing[1];
            r.line(a[0], a[1], a[2], c[0], c[1], c[2], flat(BONE, 0.4, 0.2), TexelRaster.TOP);
        }
    }

    private static double[] local(Bounds3D b, int fx, int fy, double u, double v, double w) {
        return new double[] { b.centreX() + u * fx - v * fy, b.centreY() + u * fy + v * fx, b.minZ() + w };
    }

    private void dragonHead(TexelRaster r, DrawItem it) {
        Surface skin = scales(SCALE, 0.55), dark = scales(SCALE, 0.32), horn = flat(BONE, 0.6, 0.3);
        List<Part> p = new ArrayList<>();
        p.add(new Part(-1.2, -0.25, 0.1, -0.4, 0.25, 0.6, skin));
        p.add(new Part(-0.25, -0.2, 0.02, 0.75, 0.2, 0.18, dark));
        p.add(new Part(-0.4, -0.32, 0.2, 0.45, 0.32, 0.72, skin));
        p.add(new Part(0.45, -0.22, 0.2, 0.85, 0.22, 0.5, skin));
        p.add(new Part(-0.55, -0.3, 0.72, -0.38, -0.2, 1.05, horn));
        p.add(new Part(-0.55, 0.2, 0.72, -0.38, 0.3, 1.05, horn));
        for (int k = 0; k < 3; k++) p.add(new Part(0.5 + k * 0.1, -0.18, 0.15, 0.55 + k * 0.1, 0.18, 0.2, horn));
        figure(r, it, p);
        boolean blink = it.phase() / 10 % 9 == 0;
        int fx = it.facing().cardinal().dx, fy = it.facing().cardinal().dy;
        for (double v : new double[] { -0.33, 0.33 }) {
            double[] e = at(it, 0.36, v, 0.56);
            if (!blink) r.dot(e[0], e[1], e[2], DRAGON_EYE, fx > 0 || fy > 0 ? TexelRaster.XF : TexelRaster.YF, 2);
        }
    }

    // ---- things ------------------------------------------------------------

    private void body(TexelRaster r, DrawItem it) {
        Bounds3D b = it.box();
        double x0 = b.minX(), y0 = b.minY(), z0 = b.minZ(), x1 = b.maxX(), y1 = b.maxY(), z1 = b.maxZ();
        double cx = b.centreX(), cy = b.centreY(), w = b.sizeX(), d = b.sizeY(), h = b.sizeZ();
        boolean ax = w >= d;
        int frame = frame(it);
        long seed = (long) (cx * 13 + cy * 7);
        switch (it.sprite()) {
            case "player" -> human(r, it, cloth(CLOTH_GREEN, 0.55), wood(LEATHER, 0.4, false, 5), wood(LEATHER, 0.25, false, 6),
                flat(SKIN, 0.6, 0.1), strands(HAIR, 0.55, 3), false, null, null);
            case "guard" -> human(r, it, plates(ARMOUR, 0.5), plates(ARMOUR, 0.42), plates(ARMOUR, 0.3), flat(SKIN, 0.5, 0.1), null, true,
                plates(ARMOUR, 0.58), null);
            case "captain" -> human(r, it, cloth(CLOTH_RED, 0.55), plates(ARMOUR, 0.42), plates(ARMOUR, 0.3), flat(SKIN, 0.5, 0.1), null,
                true, plates(ARMOUR, 0.6), cloth(CLOTH_RED, 0.7));
            case "hound" -> hound(r, it);
            case "dragon" -> dragon(r, it);
            case "dragonhead" -> dragonHead(r, it);
            case "barrel", "winetun" -> {
                boolean wine = "winetun".equals(it.sprite());
                Surface staves = (face, u, v, ww, tx, ty) -> {
                    double a = face == TexelRaster.XF ? v : u;
                    double s = (wine ? 0.38 : 0.5) + 0.12 * (Noise.smooth2(a * 2, ww * 14, 5) - 0.5);
                    if (frac(a / 0.12) < 0.12) s -= 0.2;
                    if (face == TexelRaster.TOP) {
                        double rr = Math.hypot(u - cx, v - cy);
                        s = rr > Math.min(w, d) * 0.42 ? 0.25 : 0.5 + 0.1 * Noise.unit(tx, ty, 7);
                    }
                    return ramp(wine ? DARKWOOD : PLANK, clamp(s), tx, ty);
                };
                box(r, b, staves);
                Surface iron = metal(IRON, 0.45, 0.05);
                for (double f : new double[] { 0.15, 0.82 }) {
                    double z = z0 + h * f;
                    r.box(x0, y0, z, x1, y1, z + 0.05, null, iron, iron);
                }
            }
            case "crate", "flourcrate" -> {
                Surface planks = wood(0.48, true, seed);
                box(r, b, planks);
                Surface edge = wood(DARKWOOD, 0.45, true, seed + 1);
                r.box(x0, y0, z1 - 0.06, x1, y1, z1, null, edge, edge);
                r.box(x0, y0, z0, x1, y1, z0 + 0.06, null, edge, edge);
                r.line(x1, y0, z0, x1, y1, z1, edge, TexelRaster.XF);
                r.line(x0, y1, z0, x1, y1, z1, edge, TexelRaster.YF);
                if ("flourcrate".equals(it.sprite())) {
                    r.box(x0 + 0.08, y0 + 0.08, z1, x1 - 0.08, y1 - 0.08, z1, flat(CLOTH_WHITE, 0.85, 0.25), null, null);
                }
            }
            case "table", "longtable" -> legged(r, b, wood(0.55, ax, seed), wood(0.4, ax, seed + 1), 0.09, 0.08);
            case "stool" -> legged(r, b, wood(0.6, true, seed), wood(0.42, true, seed + 2), 0.07, 0.07);
            case "pew" -> {
                legged(r, new Bounds3D(x0, y0, z0, x1, y1, z0 + h * 0.75), wood(0.5, ax, seed), wood(0.38, ax, seed), 0.07, 0.07);
                if (ax) box(r, x0, y0, z0 + h * 0.75, x1, y0 + 0.07, z1 + 0.25, wood(0.45, true, seed + 3));
                else box(r, x0, y0, z0 + h * 0.75, x0 + 0.07, y1, z1 + 0.25, wood(0.45, false, seed + 3));
            }
            case "stoneblock" -> box(r, b, ashlar(z0 - 1));
            case "menhir" -> {
                Surface st = ashlar(z0);
                box(r, x0, y0, z0, x1, y1, z0 + h * 0.45, st);
                box(r, x0 + w * 0.1, y0 + d * 0.1, z0 + h * 0.45, x1 - w * 0.1, y1 - d * 0.1, z0 + h * 0.8, st);
                box(r, x0 + w * 0.22, y0 + d * 0.22, z0 + h * 0.8, x1 - w * 0.22, y1 - d * 0.22, z1, st);
            }
            case "anvil" -> {
                Surface iron = metal(IRON, 0.5, 0.1);
                box(r, x0 + w * 0.2, y0, z0, x1 - w * 0.2, y1, z0 + h * 0.3, wood(DARKWOOD, 0.4, false, seed));
                box(r, x0 + w * 0.3, y0 + d * 0.2, z0 + h * 0.3, x1 - w * 0.3, y1 - d * 0.2, z0 + h * 0.7, iron);
                box(r, x0, y0, z0 + h * 0.7, x1, y1, z1, metal(IRON, 0.6, h * 0.3));
            }
            case "altar" -> {
                box(r, b, ashlar(z0));
                box(r, x0 - 0.03, y0 - 0.03, z1, x1 + 0.03, y1 + 0.03, z1 + 0.04, cloth(CLOTH_WHITE, 0.75));
                box(r, cx - 0.04, cy - 0.04, z1 + 0.04, cx + 0.04, cy + 0.04, z1 + 0.5, metal(GOLD, 0.6, 0.46));
                box(r, cx - 0.16, cy - 0.04, z1 + 0.32, cx + 0.16, cy + 0.04, z1 + 0.4, metal(GOLD, 0.6, 0.08));
            }
            case "cart" -> {
                Surface wheel = wood(DARKWOOD, 0.4, true, seed), bed = wood(0.5, ax, seed + 1);
                box(r, x0, y0 + 0.05, z0, x0 + 0.14, y0 + 0.17, z0 + h * 0.6, wheel);
                box(r, x1 - 0.14, y0 + 0.05, z0, x1, y0 + 0.17, z0 + h * 0.6, wheel);
                box(r, x0, y0, z0 + h * 0.4, x1, y1, z0 + h * 0.55, bed);
                box(r, x0, y0, z0 + h * 0.55, x1, y0 + 0.08, z1, bed);
                box(r, x0, y0, z0 + h * 0.55, x0 + 0.08, y1, z1, bed);
                box(r, x0, y1 - 0.17, z0, x0 + 0.14, y1 - 0.05, z0 + h * 0.6, wheel);
                box(r, x1 - 0.14, y1 - 0.17, z0, x1, y1 - 0.05, z0 + h * 0.6, wheel);
                box(r, x0, y1 - 0.08, z0 + h * 0.55, x1, y1, z1, bed);
            }
            case "bell" -> {
                Surface br = metal(BRONZE, 0.55, h);
                box(r, x0 + w * 0.05, y0 + d * 0.05, z0, x1 - w * 0.05, y1 - d * 0.05, z0 + h * 0.3, br);
                box(r, x0 + w * 0.15, y0 + d * 0.15, z0 + h * 0.3, x1 - w * 0.15, y1 - d * 0.15, z0 + h * 0.75, br);
                box(r, x0 + w * 0.32, y0 + d * 0.32, z0 + h * 0.75, x1 - w * 0.32, y1 - d * 0.32, z1, br);
            }
            case "well", "spring" -> {
                boolean well = "well".equals(it.sprite());
                double rim = well ? 0.2 : 0.16;
                Surface st = well ? ashlar(z0) : flat(STONE, 0.5, 0.4);
                r.box(x0 + rim, y0 + rim, z0 + h * (well ? 0.55 : 0.6), x1 - rim, y1 - rim, z0 + h * (well ? 0.55 : 0.6),
                    water(frame), null, null);
                box(r, x0, y0, z0, x1, y0 + rim, z1, st);
                box(r, x0, y0, z0, x0 + rim, y1, z1, st);
                box(r, x1 - rim, y0, z0, x1, y1, z1, st);
                box(r, x0, y1 - rim, z0, x1, y1, z1, st);
                if (well) {
                    Surface post = wood(DARKWOOD, 0.45, false, seed);
                    box(r, x0 + 0.05, cy - 0.05, z1, x0 + 0.15, cy + 0.05, z1 + 0.9, post);
                    box(r, x1 - 0.15, cy - 0.05, z1, x1 - 0.05, cy + 0.05, z1 + 0.9, post);
                    box(r, x0 + 0.05, cy - 0.04, z1 + 0.82, x1 - 0.05, cy + 0.04, z1 + 0.9, post);
                    box(r, cx - 0.08, cy - 0.08, z1 + 0.3, cx + 0.08, cy + 0.08, z1 + 0.5, wood(0.5, true, seed + 4));
                }
            }
            case "forge" -> {
                box(r, b, ashlar(z0));
                r.box(x0 + 0.15, y0 + 0.15, z1, x1 - 0.15, y1 - 0.15, z1 + 0.04, coals(frame), coals(frame), coals(frame));
                flames(r, cx, cy, z1 + 0.02, 0.2, 0.28, frame);
            }
            case "hearth" -> {
                box(r, b, ashlar(z0));
                // the fire opening on the side facing the room
                if (ax) {
                    r.box(x0 + w * 0.25, y1 - 0.02, z0 + 0.05, x1 - w * 0.25, y1, z0 + h * 0.55, null, null, coals(frame));
                    flames(r, cx, y1 - 0.1, z0 + 0.05, w * 0.18, h * 0.4, frame);
                } else {
                    r.box(x1 - 0.02, y0 + d * 0.25, z0 + 0.05, x1, y1 - d * 0.25, z0 + h * 0.55, null, coals(frame), null);
                    flames(r, x1 - 0.1, cy, z0 + 0.05, d * 0.18, h * 0.4, frame);
                }
            }
            case "stump" -> {
                r.box(x0, y0, z0, x1, y1, z1, (face, u, v, ww, tx, ty) -> {
                    double rr = Math.hypot(u - cx, v - cy);
                    return ramp(PLANK, clamp(0.55 + 0.25 * StrictMath.sin(rr * 60)), tx, ty);
                }, bark(BARK), bark(BARK));
            }
            case "log" -> r.box(x0, y0, z0, x1, y1, z1, bark(BARK), (face, u, v, ww, tx, ty) -> {
                double rr = Math.hypot(v - cy, ww - (z0 + z1) / 2);
                return ramp(PLANK, clamp(0.6 + 0.25 * StrictMath.sin(rr * 70)), tx, ty);
            }, bark(BARK));
            case "rack" -> {
                Surface wd = wood(DARKWOOD, 0.5, ax, seed);
                box(r, x0, y0, z0, ax ? x0 + 0.08 : x1, ax ? y1 : y0 + 0.08, z1, wd);
                box(r, ax ? x1 - 0.08 : x0, ax ? y0 : y1 - 0.08, z0, x1, y1, z1, wd);
                box(r, x0, y0, z0 + h * 0.7, x1, y1, z0 + h * 0.78, wd);
                Surface steel = metal(STEEL, 0.55, h);
                for (double t = 0.25; t < (ax ? w : d) - 0.2; t += 0.3) {
                    if (ax) box(r, x0 + t, cy - 0.02, z0 + 0.05, x0 + t + 0.05, cy + 0.02, z1 + 0.2, steel);
                    else box(r, cx - 0.02, y0 + t, z0 + 0.05, cx + 0.02, y0 + t + 0.05, z1 + 0.2, steel);
                }
            }
            case "trunk" -> deadTree(r, cx, cy, z0, h);
            case "tree" -> fir(r, cx, cy, z0, h, w / 2, frame % 4);
            case "basket" -> box(r, b, (face, u, v, ww, tx, ty) -> {
                if (face == TexelRaster.TOP) {
                    boolean inner = Math.abs(u - cx) < w / 2 - 0.08 && Math.abs(v - cy) < d / 2 - 0.08;
                    return ramp(STRAW, inner ? 0.15 : 0.6, tx, ty);
                }
                double a = face == TexelRaster.XF ? v : u;
                boolean weave = ((long) Math.floor(a * 16) + (long) Math.floor(ww * 16)) % 2 == 0;
                return ramp(STRAW, weave ? 0.65 : 0.4, tx, ty);
            });
            case "plate" -> {
                r.box(x0, y0, z1, x1, y1, z1, metal(IRON, 0.4, 0.05), null, null);
                r.box(x0 + 0.1, y0 + 0.1, z1, x1 - 0.1, y1 - 0.1, z1 + 0.01, metal(IRON, 0.55, 0.05), null, null);
            }
            case "step" -> r.box(x0, y0, z0, x1, y1, z1, flagstone(null), ashlar(z0 - 1), ashlar(z0 - 1));
            case "torch" -> {
                box(r, cx - 0.04, cy - 0.04, z0, cx + 0.04, cy + 0.04, z0 + h * 0.82, wood(DARKWOOD, 0.5, false, seed));
                box(r, cx - 0.07, cy - 0.07, z0 + h * 0.78, cx + 0.07, cy + 0.07, z0 + h * 0.86, metal(IRON, 0.45, 0.08));
                flames(r, cx, cy, z0 + h * 0.86, 0.07, 0.24, frame);
            }
            case "walltorch" -> {
                box(r, cx - 0.03, cy - 0.03, z0, cx + 0.03, cy + 0.03, z0 + h * 0.55, wood(DARKWOOD, 0.5, false, seed));
                box(r, cx - 0.06, cy - 0.06, z0 + h * 0.5, cx + 0.06, cy + 0.06, z0 + h * 0.6, metal(IRON, 0.45, 0.05));
                flames(r, cx, cy, z0 + h * 0.6, 0.06, 0.2, frame);
            }
            case "brazier" -> {
                Surface iron = metal(IRON, 0.42, h);
                for (double[] l : new double[][] { { x0 + 0.08, y0 + 0.08 }, { x1 - 0.12, y0 + 0.08 }, { x0 + 0.08, y1 - 0.12 }, { x1 - 0.12, y1 - 0.12 } }) {
                    box(r, l[0], l[1], z0, l[0] + 0.04, l[1] + 0.04, z0 + h * 0.6, iron);
                }
                box(r, x0, y0, z0 + h * 0.6, x1, y1, z1, iron);
                r.box(x0 + 0.06, y0 + 0.06, z1, x1 - 0.06, y1 - 0.06, z1 + 0.02, coals(frame), null, null);
                flames(r, cx, cy, z1, 0.16, 0.35, frame);
            }
            case "candle" -> {
                box(r, cx - 0.04, cy - 0.04, z0, cx + 0.04, cy + 0.04, z0 + h * 0.7, flat(CLOTH_WHITE, 0.8, 0.2));
                flames(r, cx, cy, z0 + h * 0.7, 0.025, 0.08, frame);
            }
            case "lantern" -> {
                Surface iron = metal(IRON, 0.45, h);
                box(r, x0, y0, z1 - 0.05, x1, y1, z1, iron);
                box(r, x0, y0, z0, x1, y1, z0 + 0.05, iron);
                box(r, x0 + 0.05, y0 + 0.05, z0 + 0.05, x1 - 0.05, y1 - 0.05, z1 - 0.05, emissive(FLAME, 0.75 + 0.05 * (frame % 3)));
                box(r, cx - 0.015, cy - 0.015, z1, cx + 0.015, cy + 0.015, z1 + 0.15, iron);
            }
            case "niche" -> {
                box(r, b, ashlar(z0));
                if (ax) r.box(x0 + w * 0.2, y1 - 0.01, z0 + h * 0.62, x1 - w * 0.2, y1, z0 + h * 0.95, null, null, DARK);
                else r.box(x1 - 0.01, y0 + d * 0.2, z0 + h * 0.62, x1, y1 - d * 0.2, z0 + h * 0.95, null, DARK, null);
            }
            case "hook" -> {
                Surface iron = metal(IRON, 0.5, h);
                box(r, cx - 0.025, cy - 0.025, z0, cx + 0.025, cy + 0.025, z1, iron);
                box(r, cx - 0.025, cy - 0.025, z1 - 0.06, cx + 0.12, cy + 0.025, z1, iron);
            }
            case "key" -> {
                int col = it.state().startsWith("key:") ? lockColour(it.state().substring(4)) : 0xe0c040;
                Surface gold = metal(GOLD, 0.65, 0.05);
                box(r, x0, cy - 0.03, z0, x1, cy + 0.03, z0 + 0.05, gold);
                box(r, x0, y0, z0, x0 + 0.07, y1, z0 + 0.06, gold);
                r.dot(x0 + 0.035, cy, z0 + 0.07, flat(new int[] { col }, 0, 0), TexelRaster.TOP, 1);
            }
            case "scroll" -> {
                box(r, x0, cy - 0.05, z0, x1, cy + 0.05, z0 + 0.09, flat(PAPER, 0.7, 0.3));
                box(r, cx - 0.02, cy - 0.055, z0, cx + 0.02, cy + 0.055, z0 + 0.095, flat(new int[] { 0x8a1e1e, 0xb02a2a }, 0.5, 0.3));
            }
            case "bread" -> {
                box(r, x0, y0, z0, x1, y1, z0 + h * 0.6, flat(BREAD, 0.45, 0.3));
                box(r, x0 + 0.04, y0 + 0.04, z0 + h * 0.6, x1 - 0.04, y1 - 0.04, z1, (face, u, v, ww, tx, ty) ->
                    ramp(BREAD, frac((u + v) * 9) < 0.15 ? 0.35 : 0.8, tx, ty));
            }
            case "flask" -> {
                box(r, x0, y0, z0, x1, y1, z0 + h * 0.62, (face, u, v, ww, tx, ty) -> {
                    double a = face == TexelRaster.XF ? v : u;
                    return ramp(GLASS, frac((a - (face == TexelRaster.XF ? y0 : x0)) / Math.max(0.01, w)) < 0.25 ? 0.95 : 0.45, tx, ty);
                });
                box(r, cx - 0.04, cy - 0.04, z0 + h * 0.62, cx + 0.04, cy + 0.04, z1, flat(GLASS, 0.6, 0.2));
                box(r, cx - 0.045, cy - 0.045, z1, cx + 0.045, cy + 0.045, z1 + 0.04, wood(0.5, true, 3));
            }
            case "weight" -> {
                box(r, b, metal(IRON, 0.42, h));
                box(r, cx - 0.06, cy - 0.025, z1, cx + 0.06, cy + 0.025, z1 + 0.08, metal(IRON, 0.3, 0.08));
            }
            case "ingot" -> box(r, b, metal(IRON, 0.62, h));
            case "sword" -> {
                box(r, cx - 0.025, cy - 0.012, z0, cx + 0.025, cy + 0.012, z0 + h * 0.74, metal(STEEL, 0.6, h * 0.74));
                box(r, cx - 0.11, cy - 0.025, z0 + h * 0.74, cx + 0.11, cy + 0.025, z0 + h * 0.8, metal(GOLD, 0.6, 0.06));
                box(r, cx - 0.022, cy - 0.022, z0 + h * 0.8, cx + 0.022, cy + 0.022, z1, wood(LEATHER, 0.4, false, 3));
            }
            default -> box(r, b, flat(STONE, 0.5, 0.3));
        }
    }

    /** A flame: three stacked boxes that narrow and sway with the frame. Emissive. */
    private static void flames(TexelRaster r, double x, double y, double z, double rad, double h, int frame) {
        double[] dx = { 0, 0.012, 0.02, 0.008, -0.01, -0.018, -0.006, 0.004 };
        double[] tall = { 1.0, 1.08, 0.94, 1.12, 1.0, 0.9, 1.06, 0.97 };
        double hh = h * tall[frame % 8];
        for (int k = 0; k < 3; k++) {
            double rr = rad * (1 - k * 0.3), z0 = z + hh * k * 0.3, z1 = z0 + hh * 0.42;
            double o = dx[(frame + k) % 8] * (k + 1);
            r.box(x - rr + o, y - rr - o, z0, x + rr + o, y + rr - o, z1, flame(hh, frame));
        }
    }

    /** A table-like thing: a top and four legs. */
    private static void legged(TexelRaster r, Bounds3D b, Surface top, Surface legs, double leg, double thick) {
        double x0 = b.minX(), y0 = b.minY(), z0 = b.minZ(), x1 = b.maxX(), y1 = b.maxY(), z1 = b.maxZ();
        box(r, x0, y0, z0, x0 + leg, y0 + leg, z1 - thick, legs);
        box(r, x1 - leg, y0, z0, x1, y0 + leg, z1 - thick, legs);
        box(r, x0, y1 - leg, z0, x0 + leg, y1, z1 - thick, legs);
        box(r, x1 - leg, y1 - leg, z0, x1, y1, z1 - thick, legs);
        box(r, x0, y0, z1 - thick, x1, y1, z1, top);
    }
}
