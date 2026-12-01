package org.entos.fairlight.art;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.render.Solid;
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
            case "embers" -> (int) Math.floorMod(t / 7 + seed, 8);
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
        if (st.startsWith("opening:")) {
            double p = Double.parseDouble(st.substring(8, st.indexOf('|')));
            double e = p * p * (3 - 2 * p);
            boolean alongX = b.sizeX() > b.sizeY();
            if ("grille".equals(it.sprite())) {
                // the grille rises into the wall above
                bars(r, new Bounds3D(b.minX(), b.minY(), b.minZ() + b.sizeZ() * e * 0.97, b.maxX(), b.maxY(), b.maxZ()));
            } else {
                // the door swings on its hinge into the room beyond
                double len = alongX ? b.sizeX() : b.sizeY(), thick = alongX ? b.sizeY() : b.sizeX(), a = e * 1.45;
                double base = alongX ? 0 : Math.PI / 2, ang = alongX ? base - a : base + a;
                double c = StrictMath.cos(ang), sn = StrictMath.sin(ang);
                double hx = b.minX() + (alongX ? 0 : thick / 2), hy = b.minY() + (alongX ? thick / 2 : 0);
                r.solid(Solid.OBox.of(hx + c * len / 2, hy + sn * len / 2, b.minZ() + b.sizeZ() / 2, len / 2, thick / 2, b.sizeZ() / 2, c, sn),
                    wood(DARKWOOD, 0.55, !alongX, 9));
            }
            return;
        }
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
        r.solid(new Solid.Cylinder(x, y, z, x, y, z + h * 0.32, 0.065), bark);
        double[] lean = { 0, 0.02, 0.03, 0.015 };
        // tiers of needles, round at the bottom and drawn to a point, swaying a little more towards the top
        for (int k = 0; k < 4; k++) {
            double rr = rad * (1.05 - k * 0.22), z0 = z + h * (0.22 + k * 0.19), z1 = z0 + h * 0.3;
            double dx = lean[sway] * (k + 1);
            r.solid(new Solid.RoundCone(x + dx * 0.5, y - dx * 0.25, z0 + rr * 0.35, rr * 0.92, x + dx, y - dx * 0.5, z1, 0.02), foliage(7 + k));
        }
    }

    private static void deadTree(TexelRaster r, double x, double y, double z, double h) {
        Surface bark = bark(CHAR);
        // ash has settled on the tops of the dead wood
        Surface c = (face, u, v, w, tx, ty) -> face == TexelRaster.TOP ? Materials.ramp(ASH, 0.42, tx, ty) : bark.shade(face, u, v, w, tx, ty);
        box(r, x - 0.08, y - 0.08, z, x + 0.08, y + 0.08, z + h, c);
        box(r, x, y - 0.03, z + h * 0.6, x + 0.3, y + 0.03, z + h * 0.66, c);
        box(r, x - 0.25, y - 0.03, z + h * 0.45, x, y + 0.03, z + h * 0.5, c);
        r.dot(x + 0.05, y + 0.08, z + h * 0.3, emissive(COAL, 0.75), TexelRaster.YF, 1);
    }

    // ---- effects -----------------------------------------------------------

    private void effect(TexelRaster r, DrawItem it) {
        Bounds3D b = it.box();
        String kind = it.sprite(), arg = "";
        int colon = kind.indexOf(':');
        if (colon > 0) {
            arg = kind.substring(colon + 1);
            kind = kind.substring(0, colon);
        }
        // the sword's trail is drawn after the light, by render.SwingFx
        if (kind.equals("swing")) return;
        double life = Math.max(1.0, it.state().isEmpty() ? 1 : Double.parseDouble(it.state())), age = Math.min(1, it.phase() / life);
        double cx = b.centreX(), cy = b.centreY(), z0 = b.minZ();
        switch (kind) {
            case "puff" -> {
                // a little cloud kicked up by a running foot or knocked out by a blow
                int[] ramp = "ash".equals(arg) ? ASH : "dirt".equals(arg) ? DIRT : BONE;
                Surface c = flat(ramp, "dirt".equals(arg) ? 0.8 : 0.5, 0.2);
                int n = (int) Math.round(6 * (1 - age * 0.8));
                for (int k = 0; k < n; k++) {
                    double a = 2 * Math.PI * k / 6 + Noise.unit(k, 21, 3);
                    double rad = 0.05 + 0.22 * age * (0.6 + 0.4 * Noise.unit(k, 23, 5));
                    r.dot(cx + StrictMath.cos(a) * rad, cy + StrictMath.sin(a) * rad, z0 + 0.25 * age * Noise.unit(k, 25, 7), c, TexelRaster.FLAT, 1);
                }
                return;
            }
            case "chips", "grit" -> {
                // splinters of wood or crumbs of stone thrown out from the blow, falling in arcs
                boolean wood = "chips".equals(kind);
                Surface c = flat(wood ? PLANK : STONE, wood ? 0.75 : 0.6, 0.2);
                int n = wood ? 7 : 6;
                for (int k = 0; k < n; k++) {
                    double a = 2 * Math.PI * Noise.unit(k, 31, 3), sp = (wood ? 0.5 : 0.7) * (0.5 + 0.5 * Noise.unit(k, 33, 5));
                    double up = 0.9 + 0.8 * Noise.unit(k, 35, 7), t = age * 0.6;
                    double z = z0 + up * t - 2.6 * t * t;
                    if (z < z0 - 0.6) continue;
                    r.dot(cx + StrictMath.cos(a) * sp * t * 2, cy + StrictMath.sin(a) * sp * t * 2, z, c, TexelRaster.FLAT, 1);
                }
                return;
            }
            case "ring" -> {
                // dust pushed out along the ground by a landing, wider for a harder fall
                int power = arg.isEmpty() ? 1 : Integer.parseInt(arg);
                int n = (int) Math.round((10 + 6 * power) * (1 - age * 0.75));
                Surface c = flat(BONE, 0.45, 0.25);
                for (int k = 0; k < n; k++) {
                    double a = 2 * Math.PI * k / (10 + 6 * power) + 0.3 * Noise.unit(k, 41, 3);
                    double rad = 0.18 + (0.35 + 0.25 * power) * Math.sqrt(age) * (0.8 + 0.2 * Noise.unit(k, 43, 5));
                    r.dot(cx + StrictMath.cos(a) * rad, cy + StrictMath.sin(a) * rad, z0 + 0.04 + 0.12 * age * Noise.unit(k, 45, 7), c, TexelRaster.FLAT, 1);
                }
                return;
            }
            case "print" -> {
                // a footprint pressed into the ash: a dark sole and heel, fading as the ash settles
                if (age > 0.75 && Noise.unit((int) it.phase() / 30, 51, 3) < (age - 0.75) * 4) return;
                Dir8 d = Dir8.valueOf(arg);
                double l = Math.hypot(d.dx, d.dy), ux = d.dx / l, uy = d.dy / l;
                Surface c = flat(CHAR, 0.3, 0.1);
                for (double t : new double[] { -0.05, 0.0, 0.06 }) r.dot(cx + ux * t, cy + uy * t, z0 + 0.002, c, TexelRaster.TOP, 1);
                return;
            }
            default -> { }
        }
        switch (it.sprite()) {
            case "spark" -> {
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

    // ---- things ------------------------------------------------------------

    private void body(TexelRaster r, DrawItem it) {
        bodyShape(r, it);
        if ((it.flags() & DrawItem.LOOSE) != 0) glint(r, it);
    }

    private static final Surface GLINT = emissive(new int[] { 0xfff8e0, 0xffffff }, 0.8);

    /** Now and then a loose thing catches the light: a small star on its top. */
    private static void glint(TexelRaster r, DrawItem it) {
        Bounds3D b = it.box();
        long seed = (long) (b.centreX() * 31 + b.centreY() * 17);
        long t = Math.floorMod(it.phase() + seed * 13, 170);
        if (t >= 10) return;
        int size = t < 3 || t > 7 ? 1 : 2;
        double x = b.centreX() + 0.05, y = b.centreY() - 0.05, z = b.maxZ() + 0.03;
        r.dot(x, y, z, GLINT, TexelRaster.FLAT, 1);
        for (int k = 1; k <= size; k++) {
            double d = k * 0.035;
            r.dot(x + d, y - d, z, GLINT, TexelRaster.FLAT, 1);
            r.dot(x - d, y + d, z, GLINT, TexelRaster.FLAT, 1);
            r.dot(x, y, z + k * 0.03, GLINT, TexelRaster.FLAT, 1);
            r.dot(x, y, z - k * 0.03, GLINT, TexelRaster.FLAT, 1);
        }
    }

    private void bodyShape(TexelRaster r, DrawItem it) {
        Bounds3D b = it.box();
        double x0 = b.minX(), y0 = b.minY(), z0 = b.minZ(), x1 = b.maxX(), y1 = b.maxY(), z1 = b.maxZ();
        double cx = b.centreX(), cy = b.centreY(), w = b.sizeX(), d = b.sizeY(), h = b.sizeZ();
        boolean ax = w >= d;
        int frame = frame(it);
        long seed = (long) (cx * 13 + cy * 7);
        switch (it.sprite()) {
            case "player", "guard", "captain", "hound" -> Figures.paint(r, it);
            case "dragon" -> DragonArt.paint(r, it);
            case "dragonhead" -> { } // drawn with the dragon, at the end of its neck
            case "barrel", "winetun" -> {
                boolean wine = "winetun".equals(it.sprite());
                Surface staves = (face, u, v, ww, tx, ty) -> {
                    double a = face == TexelRaster.XF ? v : u;
                    double s = (wine ? 0.38 : 0.5) + 0.12 * (Noise.smooth2(a * 2, ww * 14, 5) - 0.5);
                    if (frac(a / 0.12) < 0.12) s -= 0.2;
                    if (face == TexelRaster.TOP) {
                        double rr = len(u - cx, v - cy);
                        s = rr > Math.min(w, d) * 0.42 ? 0.25 : 0.5 + 0.1 * Noise.unit(tx, ty, 7);
                    }
                    return ramp(wine ? DARKWOOD : PLANK, clamp(s), tx, ty);
                };
                // a bellied barrel of staves with two iron hoops
                double re = Math.min(w, d) * 0.43, rm = Math.min(w, d) * 0.5;
                Surface wood = (face, u, v, ww, tx, ty) -> {
                    double dx = u - cx, dy = v - cy, rr = len(dx, dy);
                    if (face == TexelRaster.TOP && ww > z1 - 0.01) {
                        double s = rr > re * 0.86 ? 0.25 : 0.5 + 0.08 * StrictMath.sin(rr * 90) + 0.06 * Noise.unit(tx, ty, 7);
                        return ramp(wine ? DARKWOOD : PLANK, clamp(s), tx, ty);
                    }
                    double a = StrictMath.atan2(dy, dx) / (2 * Math.PI) * 14;
                    double s = (wine ? 0.4 : 0.52) + 0.12 * (Noise.smooth2(a, ww * 14, 5) - 0.5);
                    if (frac(a) < 0.1) s -= 0.2;
                    return ramp(wine ? DARKWOOD : PLANK, clamp(s), tx, ty);
                };
                solids(r, b, 0.1, () -> {
                    r.solid(new Solid.Cylinder(cx, cy, z0, cx, cy, z1, re), wood);
                    r.solid(Solid.Ellipsoid.of(cx, cy, z0 + h / 2, rm, rm, h * 0.47, 1, 0), wood);
                    Surface iron = metal(IRON, 0.45, 0.05);
                    for (double f : new double[] { 0.16, 0.84 }) {
                        double zz = z0 + h * f, k = (zz - (z0 + h / 2)) / (h * 0.47), rh = rm * Math.sqrt(Math.max(0, 1 - k * k));
                        r.solid(new Solid.Cylinder(cx, cy, zz - 0.025, cx, cy, zz + 0.025, Math.max(re, rh) + 0.012), iron);
                    }
                });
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
                // rough-hewn: three blocks, each turned a little, smaller towards the top
                Surface st = ashlar(z0);
                double[][] tiers = { { 0, 0.45, 1.0, 0.06 }, { 0.45, 0.8, 0.8, -0.1 }, { 0.8, 1.0, 0.56, 0.14 } };
                solids(r, b, 0.2, () -> {
                    for (double[] t : tiers) {
                        double c = StrictMath.cos(t[3]), sn = StrictMath.sin(t[3]);
                        r.solid(Solid.OBox.of(cx, cy, z0 + h * (t[0] + t[1]) / 2, w * t[2] / 2, d * t[2] / 2, h * (t[1] - t[0]) / 2, c, sn), st);
                    }
                });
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
                Surface bed = wood(0.5, ax, seed + 1);
                double wr = h * 0.32;
                // round wheels with spokes, on the axles across the cart
                Surface wheel = (face, u, v, ww, tx, ty) -> {
                    double a = StrictMath.atan2(ww - (z0 + wr), ax ? u : v), rr = len(ww - (z0 + wr), (ax ? u : v) - Math.round((ax ? u : v) * 4) / 4.0);
                    boolean spoke = frac(a / (2 * Math.PI) * 8) < 0.16;
                    return ramp(DARKWOOD, spoke ? 0.55 : 0.3, tx, ty);
                };
                solids(r, b, 0.2, () -> {
                    box(r, x0, y0, z0 + h * 0.4, x1, y1, z0 + h * 0.55, bed);
                    box(r, x0, y0, z0 + h * 0.55, ax ? x1 : x0 + 0.08, ax ? y0 + 0.08 : y1, z1, bed);
                    box(r, ax ? x0 : x1 - 0.08, ax ? y1 - 0.08 : y0, z0 + h * 0.55, x1, y1, z1, bed);
                    for (double f : new double[] { 0.2, 0.8 }) {
                        double along = ax ? x0 + w * f : y0 + d * f;
                        for (int side = 0; side < 2; side++) {
                            double across = ax ? (side == 0 ? y0 + 0.02 : y1 - 0.02) : (side == 0 ? x0 + 0.02 : x1 - 0.02);
                            double t = side == 0 ? 0.07 : -0.07;
                            if (ax) r.solid(new Solid.Cylinder(along, across, z0 + wr, along, across + t, z0 + wr, wr), wheel);
                            else r.solid(new Solid.Cylinder(across, along, z0 + wr, across + t, along, z0 + wr, wr), wheel);
                        }
                    }
                });
            }
            case "bell" -> {
                // a bell flaring to its lip, with a crown on top
                Surface br = metal(BRONZE, 0.55, h);
                solids(r, b, 0.1, () -> {
                    r.solid(new Solid.Cylinder(cx, cy, z0, cx, cy, z0 + h * 0.08, w * 0.46), br);
                    r.solid(new Solid.RoundCone(cx, cy, z0 + h * 0.18, w * 0.4, cx, cy, z0 + h * 0.72, w * 0.25), br);
                    r.solid(Solid.Ellipsoid.of(cx, cy, z0 + h * 0.74, w * 0.26, w * 0.26, h * 0.12, 1, 0), br);
                    r.solid(new Solid.Cylinder(cx, cy, z0 + h * 0.8, cx, cy, z1, w * 0.08), br);
                });
            }
            case "well", "spring" -> {
                // a round stone ring with water inside
                boolean well = "well".equals(it.sprite());
                double ro = Math.min(w, d) / 2, ri = ro - (well ? 0.17 : 0.14);
                Surface st = well ? ashlar(z0) : flat(STONE, 0.5, 0.4), wat = water(frame);
                Surface ring = (face, u, v, ww, tx, ty) -> face == TexelRaster.TOP && ww > z1 - 0.01 && len(u - cx, v - cy) < ri
                    ? wat.shade(face, u, v, ww, tx, ty) : st.shade(face, u, v, ww, tx, ty);
                solids(r, b, 0.3, () -> {
                    r.solid(new Solid.Cylinder(cx, cy, z0, cx, cy, z1, ro), ring);
                    if (well) {
                        Surface post = wood(DARKWOOD, 0.45, false, seed);
                        double pa = ax ? 1 : 0, pb = ax ? 0 : 1;
                        r.solid(new Solid.Cylinder(cx - pa * (ro - 0.06), cy - pb * (ro - 0.06), z1, cx - pa * (ro - 0.06), cy - pb * (ro - 0.06),
                            z1 + 0.9, 0.05), post);
                        r.solid(new Solid.Cylinder(cx + pa * (ro - 0.06), cy + pb * (ro - 0.06), z1, cx + pa * (ro - 0.06), cy + pb * (ro - 0.06),
                            z1 + 0.9, 0.05), post);
                        r.solid(new Solid.Cylinder(cx - pa * (ro - 0.02), cy - pb * (ro - 0.02), z1 + 0.84, cx + pa * (ro - 0.02),
                            cy + pb * (ro - 0.02), z1 + 0.84, 0.04), post);
                        r.solid(new Solid.Cylinder(cx, cy, z1 + 0.3, cx, cy, z1 + 0.48, 0.08), wood(0.5, true, seed + 4));
                        r.solid(new Solid.Cylinder(cx, cy, z1 + 0.48, cx, cy, z1 + 0.84, 0.008), flat(BARK, 0.3, 0.1));
                    }
                });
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
                // a cut trunk with rings on top and roots reaching out
                Surface bk = bark(BARK);
                Surface cut = (face, u, v, ww, tx, ty) -> face == TexelRaster.TOP && ww > z1 - 0.01
                    ? ramp(PLANK, clamp(0.55 + 0.25 * StrictMath.sin(len(u - cx, v - cy) * 60)), tx, ty) : bk.shade(face, u, v, ww, tx, ty);
                double rad = Math.min(w, d) * 0.42;
                solids(r, b, 0.3, () -> {
                    r.solid(new Solid.Cylinder(cx, cy, z0, cx, cy, z1, rad), cut);
                    for (int k = 0; k < 4; k++) {
                        double a = k * Math.PI / 2 + 0.5 + seed % 3 * 0.3;
                        r.solid(new Solid.RoundCone(cx + StrictMath.cos(a) * rad * 0.7, cy + StrictMath.sin(a) * rad * 0.7, z0 + 0.08, 0.07,
                            cx + StrictMath.cos(a) * rad * 1.5, cy + StrictMath.sin(a) * rad * 1.5, z0, 0.02), bk);
                    }
                });
            }
            case "log" -> {
                // a fallen trunk lying along its length, with rings at its ends
                Surface bk = bark(BARK);
                double rad = Math.min(ax ? d : w, h) / 2, zc = z0 + rad;
                Surface log = (face, u, v, ww, tx, ty) -> {
                    double along = ax ? u : v, end0 = ax ? x0 : y0, end1 = ax ? x1 : y1;
                    if (along < end0 + 0.01 || along > end1 - 0.01) {
                        return ramp(PLANK, clamp(0.6 + 0.25 * StrictMath.sin(len((ax ? v - cy : u - cx), ww - zc) * 70)), tx, ty);
                    }
                    return bk.shade(face, u, v, ww, tx, ty);
                };
                if (ax) r.solid(new Solid.Cylinder(x0, cy, zc, x1, cy, zc, rad), log);
                else r.solid(new Solid.Cylinder(cx, y0, zc, cx, y1, zc, rad), log);
            }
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
            case "basket" -> {
                // a round woven basket, dark inside
                double rad = Math.min(w, d) / 2;
                r.solid(new Solid.Cylinder(cx, cy, z0, cx, cy, z1, rad), (face, u, v, ww, tx, ty) -> {
                    double dx = u - cx, dy = v - cy;
                    if (face == TexelRaster.TOP && ww > z1 - 0.01) return ramp(STRAW, len(dx, dy) < rad - 0.07 ? 0.12 : 0.62, tx, ty);
                    double a = StrictMath.atan2(dy, dx) / (2 * Math.PI) * 26;
                    boolean weave = ((long) Math.floor(a) + (long) Math.floor(ww * 16)) % 2 == 0;
                    return ramp(STRAW, weave ? 0.66 : 0.4, tx, ty);
                });
            }
            case "embers" -> {
                // a ring of ash round a bed of glowing coals
                r.solid(org.entos.fairlight.render.Solid.Ellipsoid.of(cx, cy, z0, w * 0.55, d * 0.5, 0.025, 0.8, 0.6), flat(ASH, 0.3, 0.4));
                r.solid(org.entos.fairlight.render.Solid.Ellipsoid.of(cx, cy, z0 + 0.008, w * 0.36, d * 0.3, 0.03, 0.6, 0.8), coals(frame));
            }
            case "plate" -> {
                r.box(x0, y0, z1, x1, y1, z1, metal(IRON, 0.4, 0.05), null, null);
                r.box(x0 + 0.1, y0 + 0.1, z1, x1 - 0.1, y1 - 0.1, z1 + 0.01, metal(IRON, 0.55, 0.05), null, null);
            }
            case "step" -> r.box(x0, y0, z0, x1, y1, z1, flagstone(null), ashlar(z0 - 1), ashlar(z0 - 1));
            case "torch" -> {
                r.solid(new Solid.Cylinder(cx, cy, z0, cx, cy, z0 + h * 0.82, 0.04), wood(DARKWOOD, 0.5, false, seed));
                r.solid(new Solid.RoundCone(cx, cy, z0 + h * 0.78, 0.035, cx, cy, z0 + h * 0.86, 0.075), metal(IRON, 0.45, 0.08));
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
                r.solid(new Solid.Cylinder(cx, cy, z0, cx, cy, z0 + h * 0.7, 0.04), flat(CLOTH_WHITE, 0.8, 0.2));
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
                // a rolled scroll tied with a red ribbon
                r.solid(new Solid.Cylinder(x0, cy, z0 + 0.045, x1, cy, z0 + 0.045, 0.045), flat(PAPER, 0.7, 0.3));
                r.solid(new Solid.Cylinder(cx - 0.02, cy, z0 + 0.045, cx + 0.02, cy, z0 + 0.045, 0.05),
                    flat(new int[] { 0x8a1e1e, 0xb02a2a }, 0.5, 0.3));
            }
            case "bread" -> {
                // a round loaf with scored crust
                r.solid(Solid.Ellipsoid.of(cx, cy, z0 + h * 0.4, w * 0.5, d * 0.46, h * 0.62, 0.8, 0.6), (face, u, v, ww, tx, ty) ->
                    ramp(BREAD, ww > z0 + h * 0.7 && frac((u + v) * 9) < 0.15 ? 0.35 : ww > z0 + h * 0.45 ? 0.78 : 0.5, tx, ty));
            }
            case "flask" -> {
                // a round glass flask with a neck and a cork, a highlight on its shoulder
                Surface glass = (face, u, v, ww, tx, ty) -> ramp(GLASS, face == TexelRaster.TOP ? 0.92 : 0.5 + 0.1 * Noise.unit(tx, ty, 5), tx, ty);
                solids(r, b, 0.05, () -> {
                    r.solid(Solid.Ellipsoid.of(cx, cy, z0 + h * 0.33, w * 0.5, d * 0.5, h * 0.34, 1, 0), glass);
                    r.solid(new Solid.Cylinder(cx, cy, z0 + h * 0.55, cx, cy, z1, 0.035), glass);
                    r.solid(new Solid.Cylinder(cx, cy, z1, cx, cy, z1 + 0.04, 0.04), wood(0.5, true, 3));
                });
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
        // three teardrops of flame, red outside and white-hot inside, licking and swaying with the frame
        double[] dx = { 0, 0.012, 0.02, 0.008, -0.01, -0.018, -0.006, 0.004 };
        double[] tall = { 1.0, 1.08, 0.94, 1.12, 1.0, 0.9, 1.06, 0.97 };
        double hh = h * tall[frame % 8] * 1.15;
        double[] width = { 1.15, 0.78, 0.46 }, height = { 1.0, 0.78, 0.5 }, level = { 0.3, 0.62, 0.95 };
        for (int k = 0; k < 3; k++) {
            double rb = rad * width[k], o = dx[(frame + k * 3) % 8] * (k + 2);
            r.solid(new org.entos.fairlight.render.Solid.RoundCone(x, y, z + rb * 0.7, rb, x + o, y - o, z + hh * height[k], rad * 0.06),
                emissive(FLAME, level[k]));
        }
    }

    /** Draws round parts of one thing so they meet by depth, whatever order they come in. */
    private static void solids(TexelRaster r, Bounds3D b, double margin, Runnable parts) {
        double x0 = b.minX() - margin + r.offX, x1 = b.maxX() + margin + r.offX, y0 = b.minY() - margin + r.offY, y1 = b.maxY() + margin + r.offY;
        int tx0 = (int) Math.floor(org.entos.fairlight.scene.Projection.sx(x0, y1) / 2) - r.ox - 2;
        int tx1 = (int) Math.ceil(org.entos.fairlight.scene.Projection.sx(x1, y0) / 2) - r.ox + 2;
        int ty0 = (int) Math.floor(org.entos.fairlight.scene.Projection.sy(x0, y0, b.maxZ() + margin + 1) / 2) - r.oy - 2;
        int ty1 = (int) Math.ceil(org.entos.fairlight.scene.Projection.sy(x1, y1, b.minZ() - margin) / 2) - r.oy + 2;
        r.beginFigure(tx0, ty0, tx1, ty1);
        try {
            parts.run();
        } finally {
            r.endFigure();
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

    /** Length of a 2D vector; Math.hypot is much slower and the extra care it takes is not needed here. */
    private static double len(double a, double b) { return Math.sqrt(a * a + b * b); }
}
