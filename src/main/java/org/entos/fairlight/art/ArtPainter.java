package org.entos.fairlight.art;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.render.Iso;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.util.ArrayList;
import java.util.List;

/**
 * Spelets bilder, ritade i kod. Allt byggs av små skuggade lådor och några linjer,
 * så att varje sak följer samma projektion och ljus som världen i övrigt.
 * Bilderna är fasta för ett givet steg: animationen följer stegnumret, inte klockan.
 */
public final class ArtPainter extends BoxPainter {
    private static final int SKIN = 0xe0b08a, HAIR = 0x8a4a2a, TUNIC = 0x3f7a5a, HOSE = 0x5a4a3a, STEEL = 0xc8ccd4;
    private static final int ARMOUR = 0x6a7280, ASHGREY = 0x4a4a50, EMBER = 0xff8a30, WOOD = 0x7a5532, IRON = 0x3a3a42;
    private static final int DRAGON = 0x8a2f28, DRAGON_DARK = 0x5e201c, BONE = 0xd8cdb0;

    @Override
    public void background(Graphics2D g, Scene scene, int w, int h) {
        if (!scene.outdoors) {
            g.setColor(DARK);
            g.fillRect(0, 0, w, h);
            return;
        }
        int[] bands = { 0x7f9fb8, 0x8eabc1, 0x9db7c9, 0xacc2d0, 0xbccdd6 };
        for (int i = 0; i < bands.length; i++) {
            g.setColor(new Color(bands[i]));
            g.fillRect(0, h * i / bands.length, w, h / bands.length + 1);
        }
    }

    @Override
    public void paint(Graphics2D g, DrawItem item, boolean dim) {
        double f = dim ? DIM : 1.0;
        Bounds3D b = item.box();
        g.setStroke(ONE);
        switch (item.kind()) {
            case FLOOR -> floorArt(g, b, item.sprite(), f);
            case WALL -> wall(g, b, item.sprite(), f);
            case PLINTH -> plinth(g, b, item.sprite(), f);
            case FRAME -> box(g, b, WOOD, f);
            case BARS -> grille(g, b, f);
            case DOOR -> door(g, item, f);
            case HATCH -> hatch(g, b, f);
            case EFFECT -> effect(g, item);
            case BODY -> thing(g, item, f);
        }
    }

    // ---- hjälp ------------------------------------------------------------

    private void box(Graphics2D g, Bounds3D b, int rgb, double f) { prism(g, b, rgb, f); }

    private void box(Graphics2D g, double x0, double y0, double z0, double x1, double y1, double z1, int rgb, double f) {
        prism(g, new Bounds3D(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1),
            Math.max(z0, z1)), rgb, f);
    }

    private static void line(Graphics2D g, double x0, double y0, double z0, double x1, double y1, double z1) {
        g.drawLine(Iso.px(x0, y0), Iso.py(x0, y0, z0), Iso.px(x1, y1), Iso.py(x1, y1, z1));
    }

    private static void dot(Graphics2D g, double x, double y, double z, int w, int h) {
        g.fillRect(Iso.px(x, y) - w / 2, Iso.py(x, y, z) - h / 2, w, h);
    }

    /** Ett fast tal mellan 0 och n - 1 för en ruta, så att mönster blir lika varje gång. */
    private static int hash(int a, int b, int salt, int n) {
        int h = a * 73856093 ^ b * 19349663 ^ salt * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return Math.floorMod(h, n);
    }

    /** En del av en figur i figurens egna led: u framåt, v åt sidan, w uppåt. */
    private record Part(double u0, double v0, double w0, double u1, double v1, double w1, int rgb) { }

    private void parts(Graphics2D g, DrawItem item, List<Part> parts, double scale, double f) {
        Bounds3D b = item.box();
        double cx = b.centreX(), cy = b.centreY(), z = b.minZ();
        int fx = item.facing().cardinal().dx, fy = item.facing().cardinal().dy;
        List<Bounds3D> boxes = new ArrayList<>();
        for (Part p : parts) {
            double x0 = cx + (p.u0 * fx - p.v0 * fy) * scale, y0 = cy + (p.u0 * fy + p.v0 * fx) * scale;
            double x1 = cx + (p.u1 * fx - p.v1 * fy) * scale, y1 = cy + (p.u1 * fy + p.v1 * fx) * scale;
            boxes.add(new Bounds3D(Math.min(x0, x1), Math.min(y0, y1), z + p.w0 * scale, Math.max(x0, x1), Math.max(y0, y1),
                z + p.w1 * scale));
        }
        Integer[] order = new Integer[parts.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, (i, j) -> {
            Bounds3D p = boxes.get(i), q = boxes.get(j);
            int c = org.entos.fairlight.scene.DepthSorter.compare(p, q);
            if (c != 0) return c;
            return Double.compare(p.centreX() + p.centreY() + p.minZ() * 2, q.centreX() + q.centreY() + q.minZ() * 2);
        });
        for (int i : order) prism(g, boxes.get(i), parts.get(i).rgb, f);
    }

    // ---- golv -------------------------------------------------------------

    private void floorArt(Graphics2D g, Bounds3D b, String material, double f) {
        int base = Palette.base(material);
        g.setColor(Palette.shade(base, f));
        g.fillPolygon(Iso.top(b));
        double z = b.maxZ();
        Color dark = Palette.shade(base, f * 0.84), light = Palette.shade(base, f * 1.14);
        int x0 = (int) Math.floor(b.minX()), x1 = (int) Math.ceil(b.maxX()), y0 = (int) Math.floor(b.minY()), y1 = (int) Math.ceil(b.maxY());
        switch (material) {
            case "plank" -> {
                g.setColor(dark);
                for (double y = Math.ceil(b.minY() * 2) / 2; y <= b.maxY() + 1e-9; y += 0.5) line(g, b.minX(), y, z, b.maxX(), y, z);
                for (int j = (int) Math.floor(b.minY() * 2); j < b.maxY() * 2; j++) {
                    double ya = Math.max(b.minY(), j / 2.0), yb = Math.min(b.maxY(), (j + 1) / 2.0);
                    for (int i = x0 - 2; i <= x1; i++) {
                        double x = i + hash(i / 2, j, 1, 4) * 0.5;
                        if (i % 2 == 0 && x > b.minX() && x < b.maxX() && yb > ya) line(g, x, ya, z, x, yb, z);
                    }
                }
            }
            case "flagstone", "cobble" -> {
                double s = material.equals("cobble") ? 0.5 : 1.0;
                g.setColor(dark);
                for (double y = Math.ceil(b.minY() / s) * s; y <= b.maxY() + 1e-9; y += s) line(g, b.minX(), y, z, b.maxX(), y, z);
                for (int j = (int) Math.floor(b.minY() / s); j < b.maxY() / s; j++) {
                    double ya = Math.max(b.minY(), j * s), yb = Math.min(b.maxY(), (j + 1) * s);
                    double off = Math.floorMod(j, 2) * s / 2;
                    for (double x = Math.floor(b.minX() / s) * s + off; x < b.maxX(); x += s) {
                        if (x > b.minX() && yb > ya) line(g, x, ya, z, x, yb, z);
                    }
                }
            }
            case "chapel" -> {
                for (int i = x0; i < x1; i++) {
                    for (int j = y0; j < y1; j++) {
                        if (Math.floorMod(i + j, 2) != 0) continue;
                        Bounds3D t = new Bounds3D(Math.max(i, b.minX()), Math.max(j, b.minY()), z, Math.min(i + 1, b.maxX()),
                            Math.min(j + 1, b.maxY()), z);
                        if (t.sizeX() <= 0 || t.sizeY() <= 0) continue;
                        g.setColor(light);
                        g.fillPolygon(Iso.top(t));
                    }
                }
            }
            default -> {
                boolean grass = material.equals("grass");
                for (int i = x0; i < x1; i++) {
                    for (int j = y0; j < y1; j++) {
                        for (int k = 0; k < 5; k++) {
                            double x = i + hash(i, j, k, 97) / 97.0, y = j + hash(i, j, k + 31, 89) / 89.0;
                            if (x < b.minX() || x > b.maxX() || y < b.minY() || y > b.maxY()) continue;
                            g.setColor(hash(i, j, k + 7, 2) == 0 ? dark : light);
                            if (grass) dot(g, x, y, z, 1, 3); else dot(g, x, y, z, 2, 1);
                        }
                    }
                }
            }
        }
    }

    // ---- väggar och dörrar ------------------------------------------------

    private void wall(Graphics2D g, Bounds3D b, String material, double f) {
        boolean alongX = b.sizeX() >= b.sizeY();
        switch (material) {
            case "treeline", "burnttrees" -> {
                boolean burnt = material.equals("burnttrees");
                box(g, b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.minZ() + 0.35, burnt ? 0x2e2824 : 0x24452a, f);
                double len = alongX ? b.sizeX() : b.sizeY();
                int n = Math.max(1, (int) Math.round(len / 0.8));
                for (int i = 0; i < n; i++) {
                    double t = (i + 0.5) * len / n;
                    double x = alongX ? b.minX() + t : b.centreX(), y = alongX ? b.centreY() : b.minY() + t;
                    int v = hash((int) (x * 4), (int) (y * 4), 3, 5);
                    double h = b.sizeZ() * (0.8 + v * 0.05);
                    if (burnt) deadTree(g, x, y, b.minZ(), h, f); else fir(g, x, y, b.minZ(), h, 0.36, f, v);
                }
            }
            case "haze" -> box(g, b, 0xa9a59e, f);
            default -> {
                int base = Palette.base(material);
                box(g, b, base, f);
                g.setColor(Palette.shade(base, f * 0.62));
                // stenskift på den sida som vetter mot rummet
                for (double z = b.minZ() + 0.5; z < b.maxZ() - 0.01; z += 0.5) {
                    if (alongX) line(g, b.minX(), b.maxY(), z, b.maxX(), b.maxY(), z);
                    else line(g, b.maxX(), b.minY(), z, b.maxX(), b.maxY(), z);
                }
                int course = 0;
                for (double z = b.minZ(); z < b.maxZ() - 0.01; z += 0.5, course++) {
                    double zt = Math.min(b.maxZ(), z + 0.5);
                    double a0 = alongX ? b.minX() : b.minY(), a1 = alongX ? b.maxX() : b.maxY();
                    for (double a = Math.floor(a0) + (course % 2) * 0.5; a < a1; a += 1.0) {
                        if (a <= a0 + 0.01) continue;
                        if (alongX) line(g, a, b.maxY(), z, a, b.maxY(), zt); else line(g, b.maxX(), a, z, b.maxX(), a, zt);
                    }
                }
            }
        }
    }

    private void plinth(Graphics2D g, Bounds3D b, String material, double f) {
        switch (material) {
            case "treeline" -> box(g, b, 0x2f5a34, f);
            case "burnttrees" -> box(g, b, 0x3a322c, f);
            case "haze" -> box(g, b, 0x99958e, f);
            default -> box(g, b, Palette.base(material), f * 0.8);
        }
    }

    private void fir(Graphics2D g, double x, double y, double z, double h, double r, double f, int v) {
        box(g, x - 0.07, y - 0.07, z, x + 0.07, y + 0.07, z + h * 0.25, 0x4a3524, f);
        int green = v % 2 == 0 ? 0x2f6a3a : 0x285a32;
        for (int k = 0; k < 4; k++) {
            double rr = r * (1 - k * 0.22), z0 = z + h * (0.2 + k * 0.2), z1 = z0 + h * 0.22;
            box(g, x - rr, y - rr, z0, x + rr, y + rr, z1, green, f * (0.9 + k * 0.06));
        }
    }

    private void deadTree(Graphics2D g, double x, double y, double z, double h, double f) {
        box(g, x - 0.08, y - 0.08, z, x + 0.08, y + 0.08, z + h, 0x2a2420, f);
        g.setColor(Palette.shade(0x2a2420, f));
        g.setStroke(TWO);
        line(g, x, y, z + h * 0.6, x + 0.3, y - 0.1, z + h * 0.85);
        line(g, x, y, z + h * 0.45, x - 0.25, y + 0.15, z + h * 0.7);
        g.setStroke(ONE);
    }

    private void grille(Graphics2D g, Bounds3D b, double f) {
        bars(g, b, f);
        g.setColor(Palette.shade(0x2c2c32, f));
        g.setStroke(TWO);
        boolean alongX = b.sizeX() > b.sizeY();
        for (double t : new double[] { 0.3, 0.75 }) {
            double z = b.minZ() + b.sizeZ() * t;
            if (alongX) line(g, b.minX(), b.centreY(), z, b.maxX(), b.centreY(), z);
            else line(g, b.centreX(), b.minY(), z, b.centreX(), b.maxY(), z);
        }
        g.setStroke(ONE);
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

    private void door(Graphics2D g, DrawItem item, double f) {
        Bounds3D b = item.box();
        String state = item.state();
        boolean low = state.startsWith("low");
        String tag = state.contains("|") ? state.substring(state.indexOf('|') + 1) : "plain:";
        String lock = tag.substring(0, tag.indexOf(':')), name = tag.substring(tag.indexOf(':') + 1);
        boolean alongX = b.sizeX() > b.sizeY();
        if ("grille".equals(item.sprite())) {
            if (low) box(g, b, IRON, f); else grille(g, b, f);
        } else {
            box(g, b, WOOD, f);
            g.setColor(Palette.shade(WOOD, f * 0.6));
            double a0 = alongX ? b.minX() : b.minY(), a1 = alongX ? b.maxX() : b.maxY();
            for (double a = a0 + 0.25; a < a1 - 0.01; a += 0.25) {
                if (alongX) line(g, a, b.maxY(), b.minZ(), a, b.maxY(), b.maxZ()); else line(g, b.maxX(), a, b.minZ(), b.maxX(), a, b.maxZ());
            }
            if (!low) {
                g.setColor(Palette.shade(IRON, f));
                g.setStroke(TWO);
                for (double t : new double[] { 0.25, 0.8 }) {
                    double z = b.minZ() + b.sizeZ() * t;
                    if (alongX) line(g, b.minX(), b.maxY(), z, b.maxX(), b.maxY(), z); else line(g, b.maxX(), b.minY(), z, b.maxX(), b.maxY(), z);
                }
                g.setStroke(ONE);
            }
        }
        if (!"plain".equals(lock)) {
            g.setColor(Palette.shade("locked".equals(lock) ? lockColour(name) : 0x9a9a9a, f));
            double z = low ? b.maxZ() : b.minZ() + b.sizeZ() * 0.5;
            double a = alongX ? b.minX() + b.sizeX() * 0.75 : b.minY() + b.sizeY() * 0.75;
            if (alongX) dot(g, a, b.maxY(), z, 5, 6); else dot(g, b.maxX(), a, z, 5, 6);
        }
    }

    private void hatch(Graphics2D g, Bounds3D b, double f) {
        g.setColor(Palette.shade(WOOD, f));
        g.fillPolygon(Iso.top(b));
        g.setColor(Palette.shade(WOOD, f * 0.6));
        g.drawPolygon(Iso.top(b));
        for (double x = b.minX() + 0.25; x < b.maxX(); x += 0.25) line(g, x, b.minY(), b.maxZ(), x, b.maxY(), b.maxZ());
        g.setColor(Palette.shade(IRON, f));
        dot(g, b.centreX(), b.maxY() - 0.3, b.maxZ(), 5, 3);
    }

    private void effect(Graphics2D g, DrawItem item) {
        switch (item.sprite()) {
            case "spark" -> { spark(g, item); return; }
            case "dust" -> { puffs(g, item, 0xddd2bf, 7, 0.15, 0.65, 0.25); return; }
            case "ash" -> { puffs(g, item, 0x4a4644, 10, 0.1, 0.45, 1.1); return; }
            default -> { }
        }
        if (!"fire".equals(item.sprite())) return;
        String[] s = item.state().split(",");
        double hx = Double.parseDouble(s[0]), hy = Double.parseDouble(s[1]), ex = Double.parseDouble(s[2]),
            ey = Double.parseDouble(s[3]), z = Double.parseDouble(s[4]);
        double dx = ex - hx, dy = ey - hy, len = Math.sqrt(dx * dx + dy * dy), nx = -dy / len, ny = dx / len;
        int flick = (int) (item.phase() % 6);
        int[] colours = { 0xd8481c, 0xf08a20, 0xffd860 };
        for (int k = 0; k < 3; k++) {
            double reach = 1.0 - k * 0.22 - (flick % 3) * 0.02, w = Math.tan(Math.toRadians(15)) * len * reach * (1 - k * 0.25);
            double tx = hx + dx * reach, ty = hy + dy * reach;
            Polygon p = Iso.poly(new double[][] { { hx, hy, z }, { tx + nx * w, ty + ny * w, 0.1 }, { tx, ty, 0.1 + (flick % 2) * 0.1 },
                { tx - nx * w, ty - ny * w, 0.1 } });
            g.setColor(new Color(colours[k]));
            g.fillPolygon(p);
        }
    }

    // ---- saker ------------------------------------------------------------

    private void thing(Graphics2D g, DrawItem item, double f) {
        Bounds3D b = item.box();
        double x0 = b.minX(), y0 = b.minY(), z0 = b.minZ(), x1 = b.maxX(), y1 = b.maxY(), z1 = b.maxZ();
        double cx = b.centreX(), cy = b.centreY(), w = b.sizeX(), d = b.sizeY(), h = b.sizeZ();
        int base = Palette.base(item.sprite());
        switch (item.sprite()) {
            case "player" -> human(g, item, f, TUNIC, HOSE, SKIN, HAIR, false);
            case "guard" -> human(g, item, f, ARMOUR, ASHGREY, 0x55595f, 0x7a8290, true);
            case "captain" -> human(g, item, f, 0x7a4a4a, ASHGREY, 0x55595f, 0xb03030, true);
            case "hound" -> hound(g, item, f);
            case "dragon" -> dragon(g, item, f);
            case "dragonhead" -> dragonHead(g, item, f);
            case "barrel", "winetun" -> {
                box(g, b, base, f);
                g.setColor(Palette.shade(IRON, f));
                for (double t : new double[] { 0.25, 0.75 }) {
                    double z = z0 + h * t;
                    line(g, x0, y1, z, x1, y1, z);
                    line(g, x1, y0, z, x1, y1, z);
                }
                g.setColor(Palette.shade(base, f * 0.7));
                dot(g, cx, cy, z1, 6, 3);
            }
            case "crate", "flourcrate" -> {
                box(g, b, base, f);
                g.setColor(Palette.shade(base, f * 0.6));
                line(g, x0, y1, z0, x1, y1, z1);
                line(g, x1, y0, z1, x1, y1, z0);
                if (item.sprite().equals("flourcrate")) {
                    g.setColor(Palette.shade(0xf0ead8, f));
                    g.fillPolygon(Iso.top(new Bounds3D(x0 + 0.15, y0 + 0.15, z1, x1 - 0.15, y1 - 0.15, z1)));
                }
            }
            case "table", "longtable" -> legged(g, b, base, f, 0.1, 0.1);
            case "stool" -> legged(g, b, base, f, 0.08, 0.08);
            case "pew" -> {
                legged(g, new Bounds3D(x0, y0, z0, x1, y1, z0 + h * 0.7), base, f, 0.08, 0.07);
                if (w >= d) box(g, x0, y0, z0 + h * 0.7, x1, y0 + 0.08, z1 + 0.25, base, f);
                else box(g, x0, y0, z0 + h * 0.7, x0 + 0.08, y1, z1 + 0.25, base, f);
            }
            case "stoneblock" -> {
                box(g, b, base, f);
                g.setColor(Palette.shade(base, f * 0.6));
                line(g, x0 + w * 0.3, y1, z1, x0 + w * 0.45, y1, z0 + h * 0.4);
                line(g, x1, y0 + d * 0.6, z1, x1, y0 + d * 0.5, z0 + h * 0.5);
            }
            case "menhir" -> {
                box(g, x0, y0, z0, x1, y1, z0 + h * 0.4, base, f);
                box(g, x0 + w * 0.1, y0 + d * 0.1, z0 + h * 0.4, x1 - w * 0.1, y1 - d * 0.1, z0 + h * 0.75, base, f);
                box(g, x0 + w * 0.22, y0 + d * 0.22, z0 + h * 0.75, x1 - w * 0.22, y1 - d * 0.22, z1, base, f);
            }
            case "anvil" -> {
                box(g, x0 + w * 0.2, y0, z0, x1 - w * 0.2, y1, z0 + h * 0.3, base, f);
                box(g, x0 + w * 0.3, y0 + d * 0.2, z0 + h * 0.3, x1 - w * 0.3, y1 - d * 0.2, z0 + h * 0.7, base, f);
                box(g, x0, y0, z0 + h * 0.7, x1, y1, z1, base, f * 1.2);
            }
            case "altar" -> {
                box(g, b, base, f);
                box(g, x0 - 0.03, y0 - 0.03, z1, x1 + 0.03, y1 + 0.03, z1 + 0.04, 0xe8e2d4, f);
                box(g, cx - 0.04, cy - 0.04, z1 + 0.04, cx + 0.04, cy + 0.04, z1 + 0.5, 0xc8a040, f);
                box(g, cx - 0.16, cy - 0.04, z1 + 0.32, cx + 0.16, cy + 0.04, z1 + 0.4, 0xc8a040, f);
            }
            case "cart" -> {
                box(g, x0, y0 + 0.05, z0, x0 + 0.12, y0 + 0.17, z0 + h * 0.6, IRON, f);
                box(g, x1 - 0.12, y0 + 0.05, z0, x1, y0 + 0.17, z0 + h * 0.6, IRON, f);
                box(g, x0, y0, z0 + h * 0.4, x1, y1, z0 + h * 0.55, base, f);
                box(g, x0, y0, z0 + h * 0.55, x1, y0 + 0.08, z1, base, f);
                box(g, x0, y0, z0 + h * 0.55, x0 + 0.08, y1, z1, base, f);
                box(g, x0, y1 - 0.17, z0, x0 + 0.12, y1 - 0.05, z0 + h * 0.6, IRON, f);
                box(g, x1 - 0.12, y1 - 0.17, z0, x1, y1 - 0.05, z0 + h * 0.6, IRON, f);
            }
            case "bell" -> {
                box(g, x0 + w * 0.05, y0 + d * 0.05, z0, x1 - w * 0.05, y1 - d * 0.05, z0 + h * 0.3, base, f);
                box(g, x0 + w * 0.15, y0 + d * 0.15, z0 + h * 0.3, x1 - w * 0.15, y1 - d * 0.15, z0 + h * 0.7, base, f);
                box(g, x0 + w * 0.3, y0 + d * 0.3, z0 + h * 0.7, x1 - w * 0.3, y1 - d * 0.3, z1, base, f * 1.15);
            }
            case "well", "spring" -> {
                boolean well = item.sprite().equals("well");
                double rim = well ? 0.2 : 0.15;
                int stone = 0x6e6e76;
                box(g, x0, y0, z0, x1, y0 + rim, z1, stone, f);
                box(g, x0, y0, z0, x0 + rim, y1, z1, stone, f);
                g.setColor(Palette.shade(0x3a6a8a, f));
                g.fillPolygon(Iso.top(new Bounds3D(x0 + rim, y0 + rim, z0, x1 - rim, y1 - rim, z0 + h * 0.6)));
                box(g, x1 - rim, y0, z0, x1, y1, z1, stone, f);
                box(g, x0, y1 - rim, z0, x1, y1, z1, stone, f);
            }
            case "forge", "hearth" -> {
                box(g, b, base, f);
                boolean alongX = w >= d;
                g.setColor(Palette.shade(item.phase() / 8 % 2 == 0 ? 0xff9a30 : 0xffc050, f));
                if (item.sprite().equals("forge")) g.fillPolygon(Iso.top(new Bounds3D(x0 + 0.2, y0 + 0.2, z1, x1 - 0.2, y1 - 0.2, z1)));
                else if (alongX) g.fillPolygon(Iso.left(new Bounds3D(x0 + w * 0.25, y0, z0 + 0.05, x1 - w * 0.25, y1, z0 + h * 0.55)));
                else g.fillPolygon(Iso.right(new Bounds3D(x0, y0 + d * 0.25, z0 + 0.05, x1, y1 - d * 0.25, z0 + h * 0.55)));
            }
            case "stump" -> {
                box(g, b, 0x6b5236, f);
                g.setColor(Palette.shade(0xc8a878, f));
                g.fillPolygon(Iso.top(new Bounds3D(x0 + 0.06, y0 + 0.06, z1, x1 - 0.06, y1 - 0.06, z1)));
            }
            case "log" -> {
                box(g, b, base, f);
                g.setColor(Palette.shade(0xc8a878, f));
                g.fillPolygon(Iso.right(new Bounds3D(x0, y0 + 0.06, z0 + 0.08, x1, y1 - 0.06, z1 - 0.08)));
                g.setColor(Palette.shade(base, f * 0.6));
                for (double x = x0 + 0.7; x < x1; x += 1.3) line(g, x, y1, z0 + h * 0.5, x + 0.5, y1, z0 + h * 0.5);
            }
            case "rack" -> {
                box(g, x0, y0, z0, x0 + 0.08, y1, z1, base, f);
                box(g, x1 - 0.08, y0, z0, x1, y1, z1, base, f);
                box(g, x0, y0, z0 + h * 0.7, x1, y1, z0 + h * 0.78, base, f);
                for (double x = x0 + 0.25; x < x1 - 0.2; x += 0.3) box(g, x, cy - 0.03, z0 + 0.05, x + 0.05, cy + 0.03, z1 + 0.2, STEEL, f);
            }
            case "trunk" -> deadTree(g, cx, cy, z0, h, f);
            case "tree" -> fir(g, cx, cy, z0, h, w / 2, f, hash((int) (cx * 4), (int) (cy * 4), 9, 5));
            case "basket" -> {
                box(g, b, base, f);
                g.setColor(Palette.shade(base, f * 0.45));
                g.fillPolygon(Iso.top(new Bounds3D(x0 + 0.08, y0 + 0.08, z1, x1 - 0.08, y1 - 0.08, z1)));
                g.setColor(Palette.shade(base, f * 0.7));
                for (double z = z0 + 0.1; z < z1; z += 0.1) {
                    line(g, x0, y1, z, x1, y1, z);
                    line(g, x1, y0, z, x1, y1, z);
                }
            }
            case "plate" -> {
                g.setColor(Palette.shade(0x55555c, f));
                g.fillPolygon(Iso.top(b));
                g.setColor(Palette.shade(0x8a8a92, f));
                g.drawPolygon(Iso.top(new Bounds3D(x0 + 0.08, y0 + 0.08, z1, x1 - 0.08, y1 - 0.08, z1)));
            }
            case "torch" -> {
                box(g, cx - 0.04, cy - 0.04, z0, cx + 0.04, cy + 0.04, z0 + h * 0.8, WOOD, f);
                int k = (int) (item.phase() / 6 % 3);
                box(g, cx - 0.08, cy - 0.08, z0 + h * 0.8, cx + 0.08, cy + 0.08, z0 + h * (0.95 + k * 0.03), 0xf08a20, 1);
                box(g, cx - 0.04, cy - 0.04, z0 + h * 0.9, cx + 0.04, cy + 0.04, z0 + h * (1.05 + k * 0.04), 0xffd860, 1);
            }
            case "niche" -> {
                box(g, b, 0x90909a, f);
                g.setColor(Palette.shade(0x30303a, f));
                g.fillPolygon(Iso.right(new Bounds3D(x0, y0 + d * 0.2, z0 + h * 0.6, x1, y1 - d * 0.2, z0 + h * 0.95)));
            }
            case "hook" -> {
                box(g, cx - 0.03, cy - 0.03, z0, cx + 0.03, cy + 0.03, z1, IRON, f);
                box(g, cx - 0.03, cy - 0.03, z1 - 0.06, cx + 0.12, cy + 0.03, z1, IRON, f);
            }
            case "step" -> {
                box(g, b, base, f);
                g.setColor(Palette.shade(base, f * 1.25));
                Polygon top = Iso.top(b);
                g.drawLine(top.xpoints[2], top.ypoints[2], top.xpoints[3], top.ypoints[3]);
            }
            case "key" -> {
                int colour = item.state().startsWith("key:") ? lockColour(item.state().substring(4)) : 0xe0c040;
                int px = Iso.px(cx, cy), py = Iso.py(cx, cy, z0);
                g.setColor(Palette.shade(colour, f * 0.6));
                g.fillRect(px - 5, py - 6, 12, 7);
                g.setColor(Palette.shade(colour, f));
                g.fillRect(px - 4, py - 5, 4, 4);
                g.fillRect(px, py - 4, 6, 2);
                g.fillRect(px + 4, py - 2, 2, 2);
                g.setColor(Palette.shade(0xffffff, f));
                g.fillRect(px - 3, py - 4, 1, 1);
            }
            case "scroll" -> {
                box(g, b, 0xe8dcb0, f);
                g.setColor(Palette.shade(0xb03030, f));
                line(g, cx, y0, z1, cx, y1, z1);
            }
            case "bread" -> {
                box(g, x0, y0, z0, x1, y1, z0 + h * 0.6, 0xb8843c, f);
                box(g, x0 + 0.04, y0 + 0.04, z0 + h * 0.6, x1 - 0.04, y1 - 0.04, z1, 0xd8a45c, f);
            }
            case "flask" -> {
                box(g, x0, y0, z0, x1, y1, z0 + h * 0.65, 0x4a8ab0, f);
                box(g, cx - 0.04, cy - 0.04, z0 + h * 0.65, cx + 0.04, cy + 0.04, z1, 0x8ab8d0, f);
                box(g, cx - 0.05, cy - 0.05, z1, cx + 0.05, cy + 0.05, z1 + 0.04, 0x8a5a30, f);
            }
            case "weight" -> {
                box(g, b, 0x4a4a52, f);
                box(g, cx - 0.06, cy - 0.03, z1, cx + 0.06, cy + 0.03, z1 + 0.08, 0x2a2a30, f);
            }
            case "ingot" -> box(g, b, 0x6a6a74, f * 1.1);
            case "sword" -> {
                box(g, cx - 0.03, cy - 0.015, z0, cx + 0.03, cy + 0.015, z0 + h * 0.75, STEEL, f);
                box(g, cx - 0.12, cy - 0.025, z0 + h * 0.75, cx + 0.12, cy + 0.025, z0 + h * 0.8, 0xc8a040, f);
                box(g, cx - 0.025, cy - 0.025, z0 + h * 0.8, cx + 0.025, cy + 0.025, z1, 0x5a3a20, f);
            }
            default -> box(g, b, base, f);
        }
    }

    /** En möbel med skiva och fyra ben. */
    private void legged(Graphics2D g, Bounds3D b, int rgb, double f, double leg, double top) {
        double x0 = b.minX(), y0 = b.minY(), z0 = b.minZ(), x1 = b.maxX(), y1 = b.maxY(), z1 = b.maxZ();
        box(g, x0, y0, z0, x0 + leg, y0 + leg, z1 - top, rgb, f * 0.85);
        box(g, x1 - leg, y0, z0, x1, y0 + leg, z1 - top, rgb, f * 0.85);
        box(g, x0, y1 - leg, z0, x0 + leg, y1, z1 - top, rgb, f * 0.85);
        box(g, x1 - leg, y1 - leg, z0, x1, y1, z1 - top, rgb, f * 0.85);
        box(g, x0, y0, z1 - top, x1, y1, z1, rgb, f);
    }

    // ---- figurer ----------------------------------------------------------

    private void human(Graphics2D g, DrawItem item, double f, int tunic, int legs, int skin, int hair, boolean armed) {
        String st = item.state();
        double s = item.box().sizeZ();
        if (st.equals("hurt")) f *= 1.45;
        List<Part> p = new ArrayList<>();
        if (st.equals("dead")) {
            p.add(new Part(-0.45, -0.14, 0, 0.2, 0.14, 0.14, tunic));
            p.add(new Part(0.2, -0.09, 0, 0.4, 0.09, 0.16, skin));
            parts(g, item, p, s, f);
            return;
        }
        boolean moving = st.equals("walk") || st.equals("run") || st.equals("chase") || st.equals("return") || st.equals("push");
        double speed = st.equals("run") ? 0.45 : 0.3;
        double swing = moving ? 0.09 * Math.sin(item.phase() * speed) : 0;
        boolean attack = st.equals("attack");
        double lift = st.equals("jump") ? 0.08 : 0;
        p.add(new Part(-0.05 + swing, -0.12, lift, 0.06 + swing, -0.02, 0.42, legs));
        p.add(new Part(-0.05 - swing, 0.02, lift, 0.06 - swing, 0.12, 0.42, legs));
        p.add(new Part(-0.09, -0.15, 0.4, 0.09, 0.15, 0.76, tunic));
        p.add(new Part(-0.05 - swing, -0.21, 0.44, 0.05 - swing, -0.15, 0.74, tunic));
        if (attack) p.add(new Part(-0.02, 0.15, 0.6, 0.3, 0.21, 0.7, tunic));
        else p.add(new Part(-0.05 + swing, 0.15, 0.44, 0.05 + swing, 0.21, 0.74, tunic));
        p.add(new Part(-0.08, -0.08, 0.77, 0.08, 0.08, 0.95, skin));
        p.add(new Part(-0.1, -0.1, 0.8, -0.03, 0.1, 1.0, hair));
        p.add(new Part(-0.1, -0.1, 0.94, 0.08, 0.1, 1.0, hair));
        if (attack) p.add(new Part(0.28, 0.17, 0.62, 0.95, 0.2, 0.67, STEEL));
        else if (armed) p.add(new Part(0.06, 0.2, 0.2, 0.1, 0.23, 0.72, STEEL));
        if (st.equals("alert")) p.add(new Part(-0.02, -0.02, 1.08, 0.02, 0.02, 1.2, 0xffd040));
        parts(g, item, p, s, f);
    }

    private void hound(Graphics2D g, DrawItem item, double f) {
        String st = item.state();
        boolean moving = st.equals("chase") || st.equals("return");
        double sw = moving ? 0.08 * Math.sin(item.phase() * 0.5) : 0;
        int fur = 0x3a3534;
        List<Part> p = new ArrayList<>();
        p.add(new Part(-0.28 + sw, -0.13, 0, -0.18 + sw, -0.05, 0.3, fur));
        p.add(new Part(-0.28 - sw, 0.05, 0, -0.18 - sw, 0.13, 0.3, fur));
        p.add(new Part(0.12 - sw, -0.13, 0, 0.22 - sw, -0.05, 0.3, fur));
        p.add(new Part(0.12 + sw, 0.05, 0, 0.22 + sw, 0.13, 0.3, fur));
        p.add(new Part(-0.32, -0.14, 0.28, 0.26, 0.14, 0.6, fur));
        p.add(new Part(0.24, -0.11, 0.42, 0.5, 0.11, 0.72, st.equals("attack") ? 0x4a3a36 : fur));
        p.add(new Part(-0.46, -0.04, 0.5, -0.32, 0.04, 0.72, fur));
        p.add(new Part(0.49, -0.09, 0.56, 0.52, -0.04, 0.63, EMBER));
        p.add(new Part(0.49, 0.04, 0.56, 0.52, 0.09, 0.63, EMBER));
        parts(g, item, p, 2 * item.box().sizeZ(), f);
    }

    private void dragon(Graphics2D g, DrawItem item, double f) {
        String st = item.state();
        boolean dead = st.equals("dead"), asleep = st.equals("sleep");
        int skin = dead ? 0x77736d : DRAGON, dark = dead ? 0x5f5b56 : DRAGON_DARK;
        double squash = dead ? 0.35 : asleep ? 0.8 : 1;
        double charge = st.equals("charge") ? 0.15 * Math.sin(item.phase() * 0.8) : 0;
        List<Part> p = new ArrayList<>();
        // svansen sticker ut bakom lådan
        p.add(new Part(-3.3, -0.12, 0.3 * squash, -2.6, 0.12, 0.5 * squash, dark));
        p.add(new Part(-2.6, -0.25, 0.35 * squash, -1.9, 0.25, 0.7 * squash, skin));
        p.add(new Part(-1.9, -0.4, 0.4 * squash, -1.2, 0.4, 0.95 * squash, skin));
        if (!dead) {
            p.add(new Part(-1.1 + charge, -1.0, 0, -0.6 + charge, -0.55, 0.6, dark));
            p.add(new Part(-1.1 - charge, 0.55, 0, -0.6 - charge, 1.0, 0.6, dark));
            p.add(new Part(0.5 - charge, -1.0, 0, 1.0 - charge, -0.55, 0.6, dark));
            p.add(new Part(0.5 + charge, 0.55, 0, 1.0 + charge, 1.0, 0.6, dark));
        }
        p.add(new Part(-1.3, -0.85, 0.5 * squash, 1.1, 0.85, 1.55 * squash, skin));
        p.add(new Part(-1.0, -0.12, 1.55 * squash, 0.8, 0.12, 1.85 * squash, dark));
        if (!dead) p.add(new Part(1.0, -0.32, 0.9, 1.5, 0.32, 1.6, skin));
        parts(g, item, p, 1, f);
        if (dead || asleep) return;
        // vingar
        Bounds3D b = item.box();
        int fx = item.facing().cardinal().dx, fy = item.facing().cardinal().dy;
        double flap = st.equals("charge") ? 0.6 : 1.8 + 0.25 * Math.sin(item.phase() * 0.12);
        for (int side = -1; side <= 1; side += 2) {
            double[][] pts = { local(b, fx, fy, 0.4, side * 0.85, 1.5), local(b, fx, fy, -0.9, side * (0.85 + flap), 1.5 + flap * 0.55),
                local(b, fx, fy, -1.2, side * 0.85, 1.4) };
            g.setColor(Palette.shade(DRAGON_DARK, f * (side < 0 ? 0.85 : 1.1)));
            g.fillPolygon(Iso.poly(pts));
            g.setColor(Palette.shade(DRAGON_DARK, f * 0.5));
            g.drawPolygon(Iso.poly(pts));
        }
    }

    private static double[] local(Bounds3D b, int fx, int fy, double u, double v, double w) {
        return new double[] { b.centreX() + u * fx - v * fy, b.centreY() + u * fy + v * fx, b.minZ() + w };
    }

    private void dragonHead(Graphics2D g, DrawItem item, double f) {
        long ph = item.phase();
        List<Part> p = new ArrayList<>();
        p.add(new Part(-1.2, -0.25, 0.1, -0.4, 0.25, 0.6, DRAGON));
        p.add(new Part(-0.25, -0.2, 0.02, 0.75, 0.2, 0.18, DRAGON_DARK));
        p.add(new Part(-0.4, -0.32, 0.2, 0.45, 0.32, 0.72, DRAGON));
        p.add(new Part(0.45, -0.22, 0.2, 0.85, 0.22, 0.5, DRAGON));
        p.add(new Part(-0.55, -0.3, 0.72, -0.38, -0.2, 1.05, BONE));
        p.add(new Part(-0.55, 0.2, 0.72, -0.38, 0.3, 1.05, BONE));
        p.add(new Part(0.3, -0.33, 0.5, 0.42, -0.31, 0.62, ph / 10 % 6 == 0 ? DRAGON_DARK : 0xffd040));
        p.add(new Part(0.3, 0.31, 0.5, 0.42, 0.33, 0.62, ph / 10 % 6 == 0 ? DRAGON_DARK : 0xffd040));
        parts(g, item, p, 1, f);
    }

    /** Effektens ålder som tal mellan 0 och 1. */
    private static double age(DrawItem item) {
        double total = Math.max(1, Double.parseDouble(item.state()));
        return Math.min(1, item.phase() / total);
    }

    private void spark(Graphics2D g, DrawItem item) {
        Bounds3D b = item.box();
        double t = age(item);
        int px = Iso.px(b.centreX(), b.centreY()), py = Iso.py(b.centreX(), b.centreY(), b.minZ());
        int inner = (int) Math.round(2 + 6 * t), outer = (int) Math.round(6 + 12 * t);
        g.setColor(new Color(255, t < 0.4 ? 250 : 200, t < 0.4 ? 220 : 80, (int) Math.round(255 * (1 - t))));
        g.setStroke(TWO);
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + (item.phase() % 2) * 0.3;
            g.drawLine(px + (int) Math.round(Math.cos(a) * inner), py + (int) Math.round(Math.sin(a) * inner * 0.7),
                px + (int) Math.round(Math.cos(a) * outer), py + (int) Math.round(Math.sin(a) * outer * 0.7));
        }
        g.setStroke(ONE);
    }

    /** Små moln som växer, stiger och bleknar. */
    private void puffs(Graphics2D g, DrawItem item, int rgb, int count, double r0, double r1, double rise) {
        Bounds3D b = item.box();
        double t = age(item);
        int alpha = (int) Math.round(225 * (1 - t) * (1 - t));
        if (alpha <= 0) return;
        Color c = new Color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha);
        g.setColor(c);
        for (int k = 0; k < count; k++) {
            double a = 2 * Math.PI * k / count + hash(k, 3, 7, 100) / 100.0;
            double r = r0 + (r1 - r0) * t * (0.7 + hash(k, 5, 11, 60) / 100.0);
            double x = b.centreX() + Math.cos(a) * r, y = b.centreY() + Math.sin(a) * r;
            double z = b.minZ() + rise * t * (0.5 + hash(k, 9, 13, 100) / 100.0);
            int size = (int) Math.round(5 + 9 * t);
            g.fillOval(Iso.px(x, y) - size / 2, Iso.py(x, y, z) - size / 2, size, (int) Math.round(size * 0.7));
        }
    }
}
