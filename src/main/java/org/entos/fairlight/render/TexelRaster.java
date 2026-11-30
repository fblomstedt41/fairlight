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
    public static final int EMISSIVE = 1 << 15, PLAYER = 1 << 16, CLASS_SHIFT = 17, CLASS_MASK = 15 << CLASS_SHIFT;
    public static final int SHADOW_SHIFT = 21, SHADOW_MASK = 15 << SHADOW_SHIFT, FIRE_SHADOW = 1 << 25;
    public static final int SKY_SLOT = 7;
    public static final int GRASS = 1, WATER = 2, FOLIAGE = 3, METAL = 4, EMBER = 5;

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
        if (mask != null && mask[i] == 0) return;
        double u = local ? x - localX : x, v = local ? y - localY : y, wz = local ? z - localZ : z;
        int c = s.shade(face, u, v, wz, tx, ty);
        color[i] = c & 0xffffff;
        int a = packZ(z) | face << FACE_SHIFT | slot << SLOT_SHIFT | extra | (c >>> 25 & 15) << CLASS_SHIFT;
        if ((c & Surface.EMISSIVE) != 0) a |= EMISSIVE;
        aux[i] = a;
    }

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
                double x = Projection.worldX(ax, ay, zs), y = Projection.worldY(ax, ay, zs);
                write(ty * stride + tx, s, face, x, y, zs, wx, wy);
            }
        }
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
                color[i] = sp.color()[src + x];
                aux[i] = (a & ~SLOT_MASK) | slotBits | extra;
            }
        }
    }
}
