package org.entos.fairlight.render;

import org.entos.fairlight.scene.Projection;

/**
 * Draws boxes and shapes straight into a pixel frame. Each pixel ("texel") is 2 x 2 art pixels on a grid
 * anchored to the world. A pixel is filled when its centre lies on a face, and its colour comes from the
 * face's material at that exact world point. Next to the colour, an aux word per pixel records the height,
 * the face orientation and what part of the picture it belongs to, for lighting and shadows.
 */
public final class TexelRaster {
    public static final int TOP = 0, XF = 1, YF = 2, FLAT = 3;
    public static final int Z_MASK = 1023, FACE_SHIFT = 10, SLOT_SHIFT = 12, SLOT_MASK = 7 << SLOT_SHIFT;
    public static final int EMISSIVE = 1 << 15, PLAYER = 1 << 16, CLASS_SHIFT = 17, CLASS_MASK = 7 << CLASS_SHIFT;
    public static final int SHADOW_SHIFT = 21, SHADOW_MASK = 15 << SHADOW_SHIFT, FIRE_SHADOW = 1 << 25;
    /** Bits 26..31: index into the normal table, 0 when the pixel is shaded by its face alone. */
    public static final int NORMAL_SHIFT = 26;
    public static final int SKY_SLOT = 7;
    public static final int GRASS = 1, WATER = 2, FOLIAGE = 3, METAL = 4, EMBER = 5;

    /** Surface directions for normal indices 1..63, in world coordinates; index 0 is unused. */
    public static final float[] NX = new float[64], NY = new float[64], NZ = new float[64];
    // an octahedral map of the half of all directions that face the viewer, on an 8 x 8 grid
    private static final double[] E1 = { 1 / Math.sqrt(2), -1 / Math.sqrt(2), 0 }, E2 = { 1 / Math.sqrt(18), 1 / Math.sqrt(18), -4 / Math.sqrt(18) },
        V = { 2 / 3.0, 2 / 3.0, 1 / 3.0 };
    private static final double[] DITHER = { -0.375, 0.125, 0.375, -0.125 };

    static {
        for (int j = 0; j < 8; j++) {
            for (int i = 0; i < 8; i++) {
                double qx = (i + 0.5) / 4 - 1, qy = (j + 0.5) / 4 - 1;
                double px = (qx + qy) / 2, py = (qx - qy) / 2, c = Math.max(0, 1 - Math.abs(px) - Math.abs(py));
                double x = px * E1[0] + py * E2[0] + c * V[0], y = px * E1[1] + py * E2[1] + c * V[1], z = px * E1[2] + py * E2[2] + c * V[2];
                double l = Math.sqrt(x * x + y * y + z * z);
                NX[i + 8 * j] = (float) (x / l);
                NY[i + 8 * j] = (float) (y / l);
                NZ[i + 8 * j] = (float) (z / l);
            }
        }
    }

    /** The table index nearest a direction, dithered on the pixel grid so neighbouring cells blend. */
    public static int normalIndex(double nx, double ny, double nz, int tx, int ty) {
        double a = nx * E1[0] + ny * E1[1], b = nx * E2[0] + ny * E2[1] + nz * E2[2];
        double c = Math.max(0, nx * V[0] + ny * V[1] + nz * V[2]), s = Math.abs(a) + Math.abs(b) + c;
        if (s < 1e-9) return 1;
        double px = a / s, py = b / s;
        double fx = (px + py + 1) * 4 + DITHER[(tx & 1) | (ty & 1) << 1], fy = (px - py + 1) * 4 + DITHER[(ty & 1) | (tx & 1) << 1];
        int i = Math.max(0, Math.min(7, (int) Math.floor(fx))), j = Math.max(0, Math.min(7, (int) Math.floor(fy)));
        int idx = i + 8 * j;
        return idx == 0 ? 1 : idx;
    }

    public static int normal(int aux) { return aux >>> NORMAL_SHIFT; }

    public int[] color, aux;
    public int stride, w, h;
    /** World texel coordinate of the buffer's (0, 0). */
    public int ox, oy;
    /** When set, pixels are written only where the mask is non-zero (glimpses through an opening). */
    public byte[] mask;
    public int slot;
    /** Extra aux bits written with every pixel (PLAYER). */
    public int extra;
    /** World offset added to all geometry; used to place moving figures on whole pixels. */
    public double offX, offY;
    /** When local, materials get coordinates relative to this origin instead of world coordinates. */
    public boolean local;
    public double localX, localY, localZ;
    /** With local: material coordinates turn with a figure; u along (fx, fy), v to its left, w up. */
    public boolean turned;
    public double fx = 1, fy;
    /** Subtracted from the pixel coordinates materials get for dithering, so a figure's pattern moves with it. */
    public int ditherX, ditherY;
    /** Which figure each pixel belongs to (0 for none), written when set. */
    public int[] owner;
    public int ownerId;
    /** When set: skip pixels where the frame already holds a nearer solid surface of the same slot. */
    public boolean depthTest;
    // a z buffer for one figure, so its round parts cut into each other correctly; null when not drawing a figure
    private float[] zbuf = new float[0];
    private boolean figure;
    private int zx0, zy0, zw, zh;

    public TexelRaster(int[] color, int[] aux, int stride, int w, int h, int ox, int oy) {
        this.color = color;
        this.aux = aux;
        this.stride = stride;
        this.w = w;
        this.h = h;
        this.ox = ox;
        this.oy = oy;
    }

    public static int packZ(double z) {
        int v = (int) Math.round(z * 32) + 512;
        return v < 1 ? 1 : Math.min(v, Z_MASK);
    }

    public static double unpackZ(int aux) { return ((aux & Z_MASK) - 512) / 32.0; }

    public static int face(int aux) { return aux >> FACE_SHIFT & 3; }

    public static int slot(int aux) { return aux >> SLOT_SHIFT & 7; }

    private void write(int i, Surface s, int face, double x, double y, double z, int tx, int ty) {
        write(i, s, face, x, y, z, tx, ty, 0);
    }

    private void write(int i, Surface s, int face, double x, double y, double z, int tx, int ty, int nidx) {
        if (mask != null && mask[i] == 0) return;
        if (figure) {
            int bx = i % stride - zx0, by = i / stride - zy0;
            if (bx >= 0 && by >= 0 && bx < zw && by < zh) {
                int j = by * zw + bx;
                if (z <= zbuf[j]) return;
                zbuf[j] = (float) z;
            }
        }
        if (depthTest) {
            int old = aux[i];
            if (old != 0 && (old >> SLOT_SHIFT & 7) == slot && (old >> FACE_SHIFT & 3) != FLAT && (old & EMISSIVE) == 0
                && (old & Z_MASK) > packZ(z) + 1) return;
        }
        double u, v, wz;
        if (!local) {
            u = x; v = y; wz = z;
        } else if (turned) {
            double dx = x - localX, dy = y - localY;
            u = dx * fx + dy * fy;
            v = -dx * fy + dy * fx;
            wz = z - localZ;
        } else {
            u = x - localX; v = y - localY; wz = z - localZ;
        }
        int c = s.shade(face, u, v, wz, tx - ditherX, ty - ditherY);
        color[i] = c & 0xffffff;
        int a = packZ(z) | face << FACE_SHIFT | slot << SLOT_SHIFT | extra | (c >>> 25 & 7) << CLASS_SHIFT | nidx << NORMAL_SHIFT;
        if ((c & Surface.EMISSIVE) != 0) a |= EMISSIVE;
        aux[i] = a;
        if (owner != null) owner[i] = ownerId;
    }

    /**
     * Starts a figure: until endFigure, pixels inside the given buffer rectangle are written only where they are
     * nearer than what the figure already drew there, so its parts can be drawn in any order.
     */
    public void beginFigure(int tx0, int ty0, int tx1, int ty1) {
        zx0 = Math.max(0, tx0);
        zy0 = Math.max(0, ty0);
        zw = Math.max(0, Math.min(w, tx1) - zx0);
        zh = Math.max(0, Math.min(h, ty1) - zy0);
        if (zbuf.length < zw * zh) zbuf = new float[zw * zh];
        java.util.Arrays.fill(zbuf, 0, zw * zh, Float.NEGATIVE_INFINITY);
        figure = true;
    }

    public void endFigure() { figure = false; }

    /** Texel range covering art-pixel rectangle; returns {tx0, ty0, tx1, ty1} in buffer coordinates, inclusive-exclusive. */
    private int[] range(double ax0, double ay0, double ax1, double ay1) {
        int tx0 = Math.max(0, (int) Math.floor((ax0 - 1) / 2.0) - ox), ty0 = Math.max(0, (int) Math.floor((ay0 - 1) / 2.0) - oy);
        int tx1 = Math.min(w, (int) Math.ceil((ax1 - 1) / 2.0) - ox + 1), ty1 = Math.min(h, (int) Math.ceil((ay1 - 1) / 2.0) - oy + 1);
        return new int[] { tx0, ty0, tx1, ty1 };
    }

    public void box(double x0, double y0, double z0, double x1, double y1, double z1, Surface all) {
        box(x0, y0, z0, x1, y1, z1, all, all, all);
    }

    /** A box with its three visible faces: the top, the +X side and the +Y side. Half-open, so neighbours meet exactly. */
    public void box(double x0, double y0, double z0, double x1, double y1, double z1, Surface top, Surface sideX, Surface sideY) {
        x0 += offX; x1 += offX; y0 += offY; y1 += offY;
        if (x1 - x0 <= 0 || y1 - y0 <= 0 || z1 - z0 < 0) return;
        int[] r = range(Projection.sx(x0, y1), Projection.sy(x0, y0, z1), Projection.sx(x1, y0), Projection.sy(x1, y1, z0));
        boolean sides = z1 > z0;
        for (int ty = r[1]; ty < r[3]; ty++) {
            int wy = oy + ty;
            double ay = 2.0 * wy + 1;
            int row = ty * stride;
            for (int tx = r[0]; tx < r[2]; tx++) {
                int wx = ox + tx;
                double ax = 2.0 * wx + 1;
                double s = (ay + z1 * 64) / 16, d = ax / 32;
                double px = (s + d) / 2, py = (s - d) / 2;
                if (top != null && px >= x0 && px < x1 && py >= y0 && py < y1) {
                    write(row + tx, top, TOP, px, py, z1, wx, wy);
                    continue;
                }
                if (!sides) continue;
                double fy = x1 - d, fz = ((x1 + fy) * 16 - ay) / 64;
                if (sideX != null && fy >= y0 && fy < y1 && fz >= z0 && fz < z1) {
                    write(row + tx, sideX, XF, x1, fy, fz, wx, wy);
                    continue;
                }
                double gx = d + y1, gz = ((gx + y1) * 16 - ay) / 64;
                if (sideY != null && gx >= x0 && gx < x1 && gz >= z0 && gz < z1) write(row + tx, sideY, YF, gx, y1, gz, wx, wy);
            }
        }
    }

    /** A flat polygon given by world points; lit as the given face. */
    public void poly(double[][] pts, Surface s, int face) {
        int n = pts.length;
        double[] px = new double[n], py = new double[n];
        double zs = 0, minx = 1e9, miny = 1e9, maxx = -1e9, maxy = -1e9;
        for (int i = 0; i < n; i++) {
            double x = pts[i][0] + offX, y = pts[i][1] + offY, z = pts[i][2];
            px[i] = Projection.sx(x, y);
            py[i] = Projection.sy(x, y, z);
            zs += z / n;
            minx = Math.min(minx, px[i]); maxx = Math.max(maxx, px[i]);
            miny = Math.min(miny, py[i]); maxy = Math.max(maxy, py[i]);
        }
        // the polygon's plane (Newell's method), so every pixel gets the height of the point it shows
        double nx = 0, ny = 0, nz = 0;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double[] a = pts[j], b = pts[i];
            nx += (a[1] - b[1]) * (a[2] + b[2]);
            ny += (a[2] - b[2]) * (a[0] + b[0]);
            nz += (a[0] - b[0]) * (a[1] + b[1]);
        }
        double nd = 2 * nx + 2 * ny + nz;
        double pd = nx * (pts[0][0] + offX) + ny * (pts[0][1] + offY) + nz * pts[0][2];
        boolean exact = Math.abs(nd) > 1e-9 * (Math.abs(nx) + Math.abs(ny) + Math.abs(nz)) && nx * nx + ny * ny + nz * nz > 1e-18;
        int[] r = range(minx, miny, maxx, maxy);
        for (int ty = r[1]; ty < r[3]; ty++) {
            int wy = oy + ty;
            double ay = 2.0 * wy + 1;
            for (int tx = r[0]; tx < r[2]; tx++) {
                int wx = ox + tx;
                double ax = 2.0 * wx + 1;
                boolean in = false;
                for (int i = 0, j = n - 1; i < n; j = i++) {
                    if ((py[i] > ay) != (py[j] > ay) && ax < (px[j] - px[i]) * (ay - py[i]) / (py[j] - py[i]) + px[i]) in = !in;
                }
                if (!in) continue;
                double z = zs;
                if (exact) {
                    double x0 = ay / 32 + ax / 64, y0 = ay / 32 - ax / 64;
                    z = (pd - nx * x0 - ny * y0) / nd;
                }
                double x = Projection.worldX(ax, ay, z), y = Projection.worldY(ax, ay, z);
                write(ty * stride + tx, s, face, x, y, z, wx, wy);
            }
        }
    }

    /**
     * A round or turned solid. Each pixel shows the surface point nearest the viewer on its line of sight, with its
     * own surface direction, so the lighting rounds the shape.
     */
    public void solid(Solid sh, Surface s) { solid(sh, s, null); }

    /** As solid, with another material for the back of a sheet. */
    public void solid(Solid sh, Surface s, Surface back) {
        double[] b = sh.box();
        double x0 = b[0] + offX, y0 = b[1] + offY, z0 = b[2], x1 = b[3] + offX, y1 = b[4] + offY, z1 = b[5];
        int[] r = range(Projection.sx(x0, y1), Projection.sy(x0, y0, z1), Projection.sx(x1, y0), Projection.sy(x1, y1, z0));
        double[] n = new double[4];
        double shx = (offX - offY) * 32, shy = (offX + offY) * 16;
        // blocks of 4 x 4 pixels far from the shape are skipped whole
        for (int by = r[1]; by < r[3]; by += 4) {
            for (int bx = r[0]; bx < r[2]; bx += 4) {
                double cxa = 2.0 * (ox + bx + 2), cya = 2.0 * (oy + by + 2);
                if (!sh.near(cxa - shx, cya - shy, 6)) continue;
                for (int ty = by; ty < Math.min(by + 4, r[3]); ty++) {
                    int wy = oy + ty;
                    double ay = 2.0 * wy + 1;
                    int row = ty * stride;
                    for (int tx = bx; tx < Math.min(bx + 4, r[2]); tx++) {
                        solidTexel(sh, s, back, n, tx, row, wy, ay, shx, shy);
                    }
                }
            }
        }
    }

    private void solidTexel(Solid sh, Surface s, Surface back, double[] n, int tx, int row, int wy, double ay, double shx, double shy) {
        int wx = ox + tx;
        double ax = 2.0 * wx + 1;
        if (!sh.near(ax - shx, ay - shy, 0)) return;
        double rx = ay / 32 + ax / 64 - offX, ry = ay / 32 - ax / 64 - offY;
        n[3] = 0;
        double z = sh.hit(rx, ry, n);
        if (Double.isNaN(z)) return;
        double nx = n[0], ny = n[1], nz = n[2];
        int face = nz > 0.55 ? TOP : nx >= ny ? XF : YF;
        write(row + tx, back != null && n[3] > 0 ? back : s, face, rx + 2 * z + offX, ry + 2 * z + offY, z, wx, wy,
            normalIndex(nx, ny, nz, wx, wy));
    }

    /** A one-pixel line between two world points. */
    public void line(double x0, double y0, double z0, double x1, double y1, double z1, Surface s, int face) {
        x0 += offX; x1 += offX; y0 += offY; y1 += offY;
        int a0 = (int) Math.floor(Projection.sx(x0, y0) / 2), b0 = (int) Math.floor(Projection.sy(x0, y0, z0) / 2);
        int a1 = (int) Math.floor(Projection.sx(x1, y1) / 2), b1 = (int) Math.floor(Projection.sy(x1, y1, z1) / 2);
        int n = Math.max(Math.abs(a1 - a0), Math.abs(b1 - b0));
        for (int k = 0; k <= n; k++) {
            double t = n == 0 ? 0 : k / (double) n;
            int wx = (int) Math.round(a0 + (a1 - a0) * t), wy = (int) Math.round(b0 + (b1 - b0) * t);
            int tx = wx - ox, ty = wy - oy;
            if (tx < 0 || ty < 0 || tx >= w || ty >= h) continue;
            write(ty * stride + tx, s, face, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, wx, wy);
        }
    }

    /** A small square of pixels centred on a world point. */
    public void dot(double x, double y, double z, Surface s, int face, int size) {
        x += offX;
        y += offY;
        int cx = (int) Math.floor(Projection.sx(x, y) / 2), cy = (int) Math.floor(Projection.sy(x, y, z) / 2);
        for (int dy = 0; dy < size; dy++) {
            for (int dx = 0; dx < size; dx++) {
                int tx = cx - size / 2 + dx - ox, ty = cy - size / 2 + dy - oy;
                if (tx < 0 || ty < 0 || tx >= w || ty >= h) continue;
                write(ty * stride + tx, s, face, x, y, z, tx + ox, ty + oy);
            }
        }
    }

    /**
     * Copies in a figure's picture drawn with its foot at the origin: moved by whole pixels (dx, dy), its heights
     * raised by dz in aux units. Pixels behind something already nearer in the frame are left out. A flash
     * draws the figure nearly white and unlit.
     */
    public void blitFigure(Sprite sp, int dx, int dy, int dz, boolean flash) {
        int x0 = sp.x0() + dx, y0 = sp.y0() + dy;
        int sx0 = Math.max(0, ox - x0), sy0 = Math.max(0, oy - y0);
        int sx1 = Math.min(sp.w(), ox + w - x0), sy1 = Math.min(sp.h(), oy + h - y0);
        int slotBits = slot << SLOT_SHIFT;
        for (int y = sy0; y < sy1; y++) {
            int src = y * sp.w(), dst = (y0 + y - oy) * stride + x0 - ox;
            for (int x = sx0; x < sx1; x++) {
                int a = sp.aux()[src + x];
                if (a == 0) continue;
                int i = dst + x;
                if (mask != null && mask[i] == 0) continue;
                int z = Math.max(1, Math.min(Z_MASK, (a & Z_MASK) + dz));
                int old = aux[i];
                if (old != 0 && (old >> SLOT_SHIFT & 7) == slot && (old >> FACE_SHIFT & 3) != FLAT && (old & EMISSIVE) == 0
                    && (old & Z_MASK) > z + 1) continue;
                int c = sp.color()[src + x];
                if (flash) {
                    c = Upscaler.mix(c, 0xfff2e6, 200);
                    a |= EMISSIVE;
                }
                color[i] = c;
                aux[i] = (a & ~(SLOT_MASK | Z_MASK)) | z | slotBits | extra;
                if (owner != null) owner[i] = ownerId;
            }
        }
    }

    /**
     * A figure's picture falling apart: t runs from 0 to 1. Pixels go from the top down in a ragged line that
     * glows like embers, the rest greys towards ash, and what has gone settles as dust on the ground below.
     */
    public void blitCrumble(Sprite sp, int dx, int dy, int dz, double t) {
        int x0 = sp.x0() + dx, y0 = sp.y0() + dy;
        int top = sp.h(), bottom = 0;
        for (int y = 0; y < sp.h(); y++) {
            for (int x = 0; x < sp.w(); x++) {
                if (sp.aux()[y * sp.w() + x] != 0) { top = Math.min(top, y); bottom = Math.max(bottom, y); }
            }
        }
        double span = Math.max(1, bottom - top);
        int slotBits = slot << SLOT_SHIFT;
        double grey = Math.min(1, t * 1.6);
        for (int y = 0; y < sp.h(); y++) {
            for (int x = 0; x < sp.w(); x++) {
                int a = sp.aux()[y * sp.w() + x];
                if (a == 0) continue;
                double n = org.entos.fairlight.scene.Noise.unit(x, y, 941);
                double v = 0.62 * (y - top) / span + 0.38 * n;
                int wx = x0 + x, wy = y0 + y, z = Math.max(1, Math.min(Z_MASK, (a & Z_MASK) + dz));
                int c = sp.color()[y * sp.w() + x];
                boolean ember = false;
                if (t * 1.15 > v) {
                    // gone: a few grains fall to the ground under the figure
                    if (n > 0.3) continue;
                    wy = (int) Math.min(y0 + bottom, wy + (t * 1.15 - v) * span * 1.4);
                    c = 0x6a625c;
                    z = Math.max(1, Math.min(Z_MASK, 512 + dz));
                } else if (t * 1.15 > v - 0.1) {
                    ember = true;
                    c = n < 0.5 ? 0xff8a30 : 0xffc060;
                } else {
                    c = Upscaler.mix(c, 0x5e5853, (int) (grey * 200));
                }
                int tx = wx - ox, ty = wy - oy;
                if (tx < 0 || ty < 0 || tx >= w || ty >= h) continue;
                int i = ty * stride + tx;
                if (mask != null && mask[i] == 0) continue;
                int old = aux[i];
                if (old != 0 && (old >> SLOT_SHIFT & 7) == slot && (old >> FACE_SHIFT & 3) != FLAT && (old & EMISSIVE) == 0
                    && (old & Z_MASK) > z + 1) continue;
                color[i] = c;
                aux[i] = (a & ~(SLOT_MASK | Z_MASK | EMISSIVE)) | z | slotBits | (ember ? EMISSIVE : 0);
                if (owner != null) owner[i] = 0;
            }
        }
    }

    /** Copies a finished picture in, replacing its slot and honouring the mask. */
    public void blit(Sprite sp) {
        int sx0 = Math.max(0, ox - sp.x0()), sy0 = Math.max(0, oy - sp.y0());
        int sx1 = Math.min(sp.w(), ox + w - sp.x0()), sy1 = Math.min(sp.h(), oy + h - sp.y0());
        int slotBits = slot << SLOT_SHIFT;
        for (int y = sy0; y < sy1; y++) {
            int src = y * sp.w(), dst = (sp.y0() + y - oy) * stride + sp.x0() - ox;
            for (int x = sx0; x < sx1; x++) {
                int a = sp.aux()[src + x];
                if (a == 0) continue;
                int i = dst + x;
                if (mask != null && mask[i] == 0) continue;
                if (depthTest) {
                    int old = aux[i];
                    if (old != 0 && (old >> SLOT_SHIFT & 7) == slot && (old >> FACE_SHIFT & 3) != FLAT && (old & EMISSIVE) == 0
                        && (old & Z_MASK) > (a & Z_MASK) + 1) continue;
                }
                color[i] = sp.color()[src + x];
                aux[i] = (a & ~SLOT_MASK) | slotBits | extra;
                if (owner != null) owner[i] = ownerId;
            }
        }
    }
}
