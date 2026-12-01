package org.entos.fairlight.render;

import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Environment;
import org.entos.fairlight.scene.EnvironmentBuilder;
import org.entos.fairlight.scene.Noise;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.scene.SceneBuilder;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * Draws the world in the window as pixel art. The world is first drawn in a pixel frame, where one pixel is
 * 2 x 2 art pixels and the grid is fixed to the world. That frame gets shadows, light, weather and glow, and
 * is then scaled up to the window. Content never depends on zoom or camera position, so pixels never crawl.
 */
public final class FrameComposer {
    /** Art pixels per pixel. */
    public static final int TEXEL = 2;
    /** Pixels drawn outside what is shown: as far as the glow round a flame reaches, so a glow never depends on where the frame ends. */
    public static final int MARGIN = 12;
    /** The frame's corner is locked to a grid with this step. */
    public static final int GRID = 16;

    private int[] color = new int[0], aux = new int[0];
    private BufferedImage device;
    private final Upscaler upscaler = new Upscaler();

    /** The last frame: its place in the world grid and size, and how long each stage took. */
    public int originX, originY, texelW, texelH;
    public long worldNanos, lightNanos, upscaleNanos;
    // which figure each pixel belongs to, for outlines; and which figure is the one the player can use
    private int[] owner = new int[0];
    private int owners, focusOwner = -1, focusBody = -1;
    // the rectangle the figures were drawn in, so the outline pass looks only there
    private int figX0, figY0, figX1, figY1;
    /** Particles and glow after the light. Tests that check the light alone turn this off. */
    public boolean post = true;

    public void draw(Graphics2D g, int winW, int winH, Scene scene, Camera cam, PixelArt art) {
        double p = winW / (double) Projection.VIEW_W * cam.zoom;
        double s = TEXEL * p;
        double cx = cam.cx + cam.ox, cy = cam.cy + cam.oy;
        int tx0 = Math.floorDiv((int) Math.floor((cx - winW / (2 * p)) / TEXEL) - MARGIN, GRID) * GRID;
        int ty0 = Math.floorDiv((int) Math.floor((cy - winH / (2 * p)) / TEXEL) - MARGIN, GRID) * GRID;
        int tx1 = (int) Math.ceil((cx + winW / (2 * p)) / TEXEL) + MARGIN, ty1 = (int) Math.ceil((cy + winH / (2 * p)) / TEXEL) + MARGIN;
        int tw = Math.floorDiv(tx1 - tx0 + GRID - 1, GRID) * GRID, th = Math.floorDiv(ty1 - ty0 + GRID - 1, GRID) * GRID;
        double visTop = (cy - winH / (2 * p)) / TEXEL, visBottom = (cy + winH / (2 * p)) / TEXEL;
        double visLeft = (cx - winW / (2 * p)) / TEXEL;
        render(scene, tx0, ty0, tw, th, art, visTop, visBottom, visLeft);
        long t2 = System.nanoTime();
        if (device == null || device.getWidth() != winW || device.getHeight() != winH) {
            device = new BufferedImage(winW, winH, BufferedImage.TYPE_INT_RGB);
        }
        int[] dst = ((DataBufferInt) device.getRaster().getDataBuffer()).getData();
        double offX = (TEXEL * (double) tx0 - cx) * p + winW / 2.0, offY = (TEXEL * (double) ty0 - cy) * p + winH / 2.0;
        upscaler.scale(color, tw, tw, th, dst, winW, winH, offX, offY, s);
        g.drawImage(device, 0, 0, null);
        upscaleNanos = System.nanoTime() - t2;
    }

    /** The colours of the last frame, row by row with texelW pixels per row. */
    public int[] colors() { return color; }

    /** The aux words of the last frame. */
    public int[] aux() { return aux; }

    /** Draws the pixel frame with its top-left pixel at (tx0, ty0) in the world grid. */
    public void render(Scene scene, int tx0, int ty0, int tw, int th, PixelArt art, double visTop, double visBottom, double visLeft) {
        long t0 = System.nanoTime();
        int n = tw * th;
        if (color.length < n) {
            color = new int[n];
            aux = new int[n];
            owner = new int[n];
        }
        java.util.Arrays.fill(owner, 0, n, 0);
        java.util.Arrays.fill(aux, 0, n, 0);
        owners = 0;
        focusOwner = -1;
        figX0 = Integer.MAX_VALUE;
        figY0 = Integer.MAX_VALUE;
        figX1 = -1;
        figY1 = -1;
        originX = tx0;
        originY = ty0;
        texelW = tw;
        texelH = th;
        if (scene.env == null) scene.env = EnvironmentBuilder.daylight(scene.tick);
        TexelRaster r = new TexelRaster(color, aux, tw, tw, th, tx0, ty0);
        r.owner = owner;
        focusBody = scene.focusBodyId;
        for (int k = 0; k < scene.glimpses.size() && k < 6; k++) {
            Scene.Glimpse gl = scene.glimpses.get(k);
            byte[] hole = gl.view != null ? mask(hull(project(gl.view)), null, tx0, ty0, tw, th)
                : mask(project(gl.front), project(gl.back), tx0, ty0, tw, th);
            if (hole == null) continue;
            r.slot = k + 1;
            r.mask = gl.ground != null ? mask(hull(project(gl.ground)), null, tx0, ty0, tw, th) : hole;
            if (r.mask != null) for (DrawItem it : gl.floors) item(r, it, gl.bounds, art);
            r.mask = hole;
            for (DrawItem it : gl.items) item(r, it, gl.bounds, art);
        }
        r.mask = null;
        r.slot = 0;
        for (DrawItem it : scene.floors) item(r, it, scene.bounds, art);
        for (DrawItem it : scene.items) item(r, it, scene.bounds, art);
        // the sky last, only where nothing else was drawn
        sky(scene, tx0, ty0, tw, th, visTop, visBottom, visLeft);
        ShadowPass.apply(aux, tw, th, tx0, ty0, scene);
        long t1 = System.nanoTime();
        LightPass.apply(color, aux, tw, th, tx0, ty0, scene);
        Outline.apply(color, aux, owner, tw, th, ty0, scene.env, scene.outdoors, focusOwner, scene.tick, figX0, figY0, figX1, figY1);
        FireFx.apply(color, aux, tw, th, tx0, ty0, scene);
        SwingFx.apply(color, aux, tw, th, tx0, ty0, scene);
        if (post) {
            Particles.apply(color, aux, tw, th, tx0, ty0, scene, visTop, visBottom);
            Bloom.apply(color, aux, tw, th);
        }
        worldNanos = t1 - t0;
        lightNanos = System.nanoTime() - t1;
    }

    // ---- items -------------------------------------------------------------

    private void item(TexelRaster r, DrawItem it, double[] bounds, PixelArt art) {
        if (it.kind() == DrawItem.Kind.BODY && !it.still() && SceneBuilder.FIGURES.contains(it.sprite())) {
            figure(r, it, art);
            return;
        }
        // the thing the player can use now is outlined in gold
        boolean focus = it.bodyId() >= 0 && it.bodyId() == focusBody && r.slot == 0;
        if (focus) {
            r.ownerId = ++owners;
            focusOwner = r.ownerId;
            Bounds3D b = it.box();
            figX0 = Math.min(figX0, (int) Math.floor(Projection.sx(b.minX(), b.maxY()) / TEXEL) - r.ox - 2);
            figX1 = Math.max(figX1, (int) Math.ceil(Projection.sx(b.maxX(), b.minY()) / TEXEL) - r.ox + 2);
            figY0 = Math.min(figY0, (int) Math.floor(Projection.sy(b.minX(), b.minY(), b.maxZ()) / TEXEL) - r.oy - 2);
            figY1 = Math.max(figY1, (int) Math.ceil(Projection.sy(b.maxX(), b.maxY(), b.minZ()) / TEXEL) - r.oy + 2);
        }
        try {
            itemBody(r, it, bounds, art);
        } finally {
            r.ownerId = 0;
        }
    }

    private void itemBody(TexelRaster r, DrawItem it, double[] bounds, PixelArt art) {
        if (it.kind() == DrawItem.Kind.BODY && "dragon".equals(it.sprite())) {
            dragon(r, it, art);
            return;
        }
        if (it.kind() == DrawItem.Kind.EFFECT && it.sprite().startsWith("crumble:")) {
            crumble(r, it, art);
            return;
        }
        // things standing in the room are drawn with a depth test, so a part that reaches out of its box (the
        // dragon's neck and tail) meets them correctly in either order
        boolean body = it.kind() == DrawItem.Kind.BODY || it.kind() == DrawItem.Kind.DOOR;
        if (it.still()) {
            String key = key(it, bounds);
            Sprite sp = SpriteCache.get(key);
            if (sp == null) {
                sp = bake(it, bounds, art);
                SpriteCache.put(key, sp);
            }
            r.depthTest = body;
            r.blit(sp);
            r.depthTest = false;
            return;
        }
        r.depthTest = body;
        r.extra = (it.flags() & DrawItem.PLAYER) != 0 ? TexelRaster.PLAYER : 0;
        if (it.kind() == DrawItem.Kind.BODY) {
            // moving figures stand on whole pixels: their foot lands on a pixel corner
            Bounds3D b = it.box();
            double sx = Projection.sx(b.centreX(), b.centreY()), sy = Projection.sy(b.centreX(), b.centreY(), b.minZ());
            double dsx = Math.round(sx / TEXEL) * TEXEL - sx, dsy = Math.round(sy / TEXEL) * TEXEL - sy;
            r.offX = (dsx / Projection.HALF_W + dsy / Projection.HALF_H) / 2;
            r.offY = (dsy / Projection.HALF_H - dsx / Projection.HALF_W) / 2;
        }
        art.paint(r, it, bounds);
        r.offX = 0;
        r.offY = 0;
        r.extra = 0;
        r.depthTest = false;
    }

    /** A person or hound: its picture for this pose and direction, drawn once with the foot at the origin and copied in. */
    private void figure(TexelRaster r, DrawItem it, PixelArt art) {
        Bounds3D b = it.box();
        String key = it.sprite() + '|' + it.state() + '|' + it.facing() + '|' + (it.flags() & DrawItem.LOOK);
        Sprite sp = FigureCache.get(key);
        if (sp == null) {
            DrawItem home = new DrawItem(it.kind(), Bounds3D.ofCentre(0, 0, 0, b.sizeX(), b.sizeY(), b.sizeZ()), it.sprite(), it.bodyId(),
                it.facing(), it.state(), it.phase(), it.flags() & DrawItem.LOOK);
            sp = bakeFigure(home, art);
            FigureCache.put(key, sp);
        }
        double fx = b.centreX(), fy = b.centreY(), fz = b.minZ();
        int dx = (int) Math.round(Projection.sx(fx, fy) / TEXEL), dy = (int) Math.round(Projection.sy(fx, fy, fz) / TEXEL);
        r.extra = (it.flags() & DrawItem.PLAYER) != 0 ? TexelRaster.PLAYER : 0;
        r.ownerId = r.slot == 0 ? ++owners : 0;
        if (it.bodyId() >= 0 && it.bodyId() == focusBody && r.slot == 0) focusOwner = r.ownerId;
        r.blitFigure(sp, dx, dy, (int) Math.round(fz * 32), (it.flags() & DrawItem.TINT_MASK) >> DrawItem.TINT_SHIFT);
        if (r.ownerId > 0) {
            figX0 = Math.min(figX0, sp.x0() + dx - r.ox);
            figY0 = Math.min(figY0, sp.y0() + dy - r.oy);
            figX1 = Math.max(figX1, sp.x0() + dx - r.ox + sp.w());
            figY1 = Math.max(figY1, sp.y0() + dy - r.oy + sp.h());
        }
        r.ownerId = 0;
        r.extra = 0;
    }

    /** A figure falling apart into ash, from the top down, over the effect's life. */
    private void crumble(TexelRaster r, DrawItem it, PixelArt art) {
        String[] k = it.sprite().split(":");
        String kind = k[1];
        org.entos.fairlight.core.geom.Dir8 facing = org.entos.fairlight.core.geom.Dir8.valueOf(k[2]);
        double[] size = "captain".equals(kind) ? new double[] { 0.6, 0.6, 1.25 } : "guard".equals(kind) ? new double[] { 0.5, 0.5, 1.1 }
            : "hound".equals(kind) ? new double[] { 0.5, 0.5, 0.5 } : new double[] { 0.5, 0.5, 1.0 };
        String key = kind + "|stagger:0|" + facing + "|0";
        Sprite sp = FigureCache.get(key);
        if (sp == null) {
            sp = bakeFigure(new DrawItem(DrawItem.Kind.BODY, Bounds3D.ofCentre(0, 0, 0, size[0], size[1], size[2]), kind, -1, facing,
                "stagger:0", 0, 0), art);
            FigureCache.put(key, sp);
        }
        Bounds3D b = it.box();
        double fx = b.centreX(), fy = b.centreY(), fz = b.minZ() + 0.05;
        int dx = (int) Math.round(Projection.sx(fx, fy) / TEXEL), dy = (int) Math.round(Projection.sy(fx, fy, fz) / TEXEL);
        double life = Math.max(1, Integer.parseInt(it.state()));
        r.blitCrumble(sp, dx, dy, (int) Math.round(fz * 32), it.phase() / life);
    }

    /**
     * The dragon: drawn whole into its own picture, kept while its pose is unchanged (it moves in steps of a few
     * ticks), and copied in with a depth test so its neck and tail meet everything else correctly.
     */
    private void dragon(TexelRaster r, DrawItem it, PixelArt art) {
        Bounds3D b = it.box();
        String key = it.state() + '|' + it.facing() + '|' + it.phase() + '|' + Math.round(b.minX() * 64) + ',' + Math.round(b.minY() * 64)
            + ',' + Math.round(b.minZ() * 64);
        Sprite sp = DRAGONS.get(key);
        if (sp == null) {
            double reach = 5.4, top = b.minZ() + 4.8, cx = b.centreX(), cy = b.centreY();
            int x0 = (int) Math.floor(Projection.sx(cx - reach, cy + reach) / TEXEL) - 2, x1 = (int) Math.ceil(Projection.sx(cx + reach, cy - reach) / TEXEL) + 2;
            int y0 = (int) Math.floor(Projection.sy(cx - reach, cy - reach, top) / TEXEL) - 2;
            int y1 = (int) Math.ceil(Projection.sy(cx + reach, cy + reach, b.minZ() - 0.2) / TEXEL) + 2;
            int w = x1 - x0, h = y1 - y0;
            int[] c = new int[w * h], a = new int[w * h];
            art.paint(new TexelRaster(c, a, w, w, h, x0, y0), it, null);
            sp = crop(new Sprite(x0, y0, w, h, c, a));
            DRAGONS.put(key, sp);
        }
        r.depthTest = true;
        r.blit(sp);
        r.depthTest = false;
    }

    /** The smallest picture holding every drawn pixel of a larger one. */
    private static Sprite crop(Sprite sp) {
        int x0 = sp.w(), y0 = sp.h(), x1 = -1, y1 = -1;
        for (int y = 0; y < sp.h(); y++) {
            for (int x = 0; x < sp.w(); x++) {
                if (sp.aux()[y * sp.w() + x] == 0) continue;
                x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            }
        }
        if (x1 < 0) return new Sprite(sp.x0(), sp.y0(), 0, 0, new int[0], new int[0]);
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        int[] c = new int[w * h], a = new int[w * h];
        for (int y = 0; y < h; y++) {
            System.arraycopy(sp.color(), (y0 + y) * sp.w() + x0, c, y * w, w);
            System.arraycopy(sp.aux(), (y0 + y) * sp.w() + x0, a, y * w, w);
        }
        return new Sprite(sp.x0() + x0, sp.y0() + y0, w, h, c, a);
    }

    /** The last few pictures of the dragon, by pose. */
    private static final java.util.Map<String, Sprite> DRAGONS = java.util.Collections.synchronizedMap(
        new java.util.LinkedHashMap<String, Sprite>(8, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(java.util.Map.Entry<String, Sprite> e) { return size() > 6; }
        });

    private static Sprite bakeFigure(DrawItem it, PixelArt art) {
        double reach = 0.9, top = it.box().sizeZ() + 0.45;
        int x0 = (int) Math.floor(Projection.sx(-reach, reach) / TEXEL) - 3, x1 = (int) Math.ceil(Projection.sx(reach, -reach) / TEXEL) + 3;
        int y0 = (int) Math.floor(Projection.sy(-reach, -reach, top) / TEXEL) - 3, y1 = (int) Math.ceil(Projection.sy(reach, reach, -0.1) / TEXEL) + 3;
        int w = x1 - x0, h = y1 - y0;
        int[] c = new int[w * h], a = new int[w * h];
        art.paint(new TexelRaster(c, a, w, w, h, x0, y0), it, null);
        return new Sprite(x0, y0, w, h, c, a);
    }

    static String key(DrawItem it, double[] bounds) {
        Bounds3D b = it.box();
        StringBuilder k = new StringBuilder(96).append(it.kind()).append('|').append(it.sprite()).append('|').append(it.state())
            .append('|').append(PixelArt.frame(it)).append('|').append(it.facing()).append('|')
            .append(Math.round(b.minX() * 64)).append(',').append(Math.round(b.minY() * 64)).append(',').append(Math.round(b.minZ() * 64))
            .append(',').append(Math.round(b.maxX() * 64)).append(',').append(Math.round(b.maxY() * 64)).append(',')
            .append(Math.round(b.maxZ() * 64));
        if (it.kind() == DrawItem.Kind.FLOOR && bounds != null) {
            for (double v : bounds) k.append('|').append(Math.round(v * 64));
        }
        return k.toString();
    }

    /** Draws a still item once into its own small picture. */
    private static Sprite bake(DrawItem it, double[] bounds, PixelArt art) {
        Bounds3D b = it.box();
        int pad = 6, up = it.kind() == DrawItem.Kind.BODY ? 34 : 14;
        int x0 = (int) Math.floor(Projection.sx(b.minX(), b.maxY()) / TEXEL) - pad;
        int x1 = (int) Math.ceil(Projection.sx(b.maxX(), b.minY()) / TEXEL) + pad;
        int y0 = (int) Math.floor(Projection.sy(b.minX(), b.minY(), b.maxZ()) / TEXEL) - up;
        int y1 = (int) Math.ceil(Projection.sy(b.maxX(), b.maxY(), b.minZ()) / TEXEL) + pad;
        int w = x1 - x0, h = y1 - y0;
        int[] c = new int[w * h], a = new int[w * h];
        TexelRaster r = new TexelRaster(c, a, w, w, h, x0, y0);
        art.paint(r, it, bounds);
        return new Sprite(x0, y0, w, h, c, a);
    }

    /** Pixels of the frame inside polygon f, and inside b too when given (a glimpse's opening). Null if none. */
    private static byte[] mask(double[][] f, double[][] b, int ox, int oy, int w, int h) {
        double minx = 1e9, miny = 1e9, maxx = -1e9, maxy = -1e9;
        for (double[] p : f) {
            minx = Math.min(minx, p[0]); maxx = Math.max(maxx, p[0]);
            miny = Math.min(miny, p[1]); maxy = Math.max(maxy, p[1]);
        }
        int tx0 = Math.max(0, (int) Math.floor(minx / TEXEL) - ox), tx1 = Math.min(w - 1, (int) Math.ceil(maxx / TEXEL) - ox);
        int ty0 = Math.max(0, (int) Math.floor(miny / TEXEL) - oy), ty1 = Math.min(h - 1, (int) Math.ceil(maxy / TEXEL) - oy);
        if (tx0 > tx1 || ty0 > ty1) return null;
        byte[] m = new byte[w * h];
        boolean any = false;
        for (int ty = ty0; ty <= ty1; ty++) {
            double ay = TEXEL * (oy + ty) + 1;
            for (int tx = tx0; tx <= tx1; tx++) {
                double ax = TEXEL * (ox + tx) + 1;
                if (inQuad(f, ax, ay) && (b == null || inQuad(b, ax, ay))) {
                    m[ty * w + tx] = 1;
                    any = true;
                }
            }
        }
        return any ? m : null;
    }

    private static double[][] project(double[][] q) {
        double[][] out = new double[q.length][];
        for (int i = 0; i < q.length; i++) out[i] = new double[] { Projection.sx(q[i][0], q[i][1]), Projection.sy(q[i][0], q[i][1], q[i][2]) };
        return out;
    }

    /** Convex hull of screen points, in order around the edge. */
    private static double[][] hull(double[][] pts) {
        double[][] p = pts.clone();
        java.util.Arrays.sort(p, (u, v) -> u[0] != v[0] ? Double.compare(u[0], v[0]) : Double.compare(u[1], v[1]));
        double[][] h = new double[2 * p.length][];
        int k = 0;
        for (int pass = 0; pass < 2; pass++) {
            int start = k;
            for (int i = 0; i < p.length; i++) {
                double[] q = p[pass == 0 ? i : p.length - 1 - i];
                while (k >= start + 2 && cross(h[k - 2], h[k - 1], q) <= 0) k--;
                h[k++] = q;
            }
            k--;
        }
        return java.util.Arrays.copyOf(h, Math.max(k, 0));
    }

    private static double cross(double[] o, double[] a, double[] b) {
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
    }

    private static boolean inQuad(double[][] q, double x, double y) {
        boolean in = false;
        for (int i = 0, j = q.length - 1; i < q.length; j = i++) {
            if ((q[i][1] > y) != (q[j][1] > y) && x < (q[j][0] - q[i][0]) * (y - q[i][1]) / (q[j][1] - q[i][1]) + q[i][0]) in = !in;
        }
        return in;
    }

    // ---- sky ---------------------------------------------------------------

    private static final double[] BAYER4 = { 0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5 };

    /** Fills the frame with the sky outdoors, or darkness indoors. The sky follows the window, not the world. */
    private void sky(Scene scene, int ox, int oy, int w, int h, double visTop, double visBottom, double visLeft) {
        Environment env = scene.env;
        int skyAux = TexelRaster.SKY_SLOT << TexelRaster.SLOT_SHIFT | TexelRaster.FLAT << TexelRaster.FACE_SHIFT | 1;
        boolean out = scene.outdoors;
        double span = Math.max(1, visBottom - visTop);
        int camX = (int) Math.floor(visLeft), camY = (int) Math.floor(visTop);
        long t = scene.tick;
        // clouds are lit by the sky; in rain they turn darker than the sky behind them
        float lit = (float) (1.5 - 0.7 * env.rain);
        int cloudCol = LightPass.scale(env.rain > 0.3 ? 0x8a8e98 : 0xd0d4dc, env.skyLight[0] * lit + 0.15f, env.skyLight[1] * lit + 0.15f,
            env.skyLight[2] * lit + 0.18f);
        int[] band = new int[4];
        for (int ty = 0; ty < h; ty++) {
            int row = ty * w;
            int sy = oy + ty - camY;
            if (!out) {
                for (int tx = 0; tx < w; tx++) {
                    if (aux[row + tx] != 0) continue;
                    color[row + tx] = 0x0b0a10;
                    aux[row + tx] = skyAux;
                }
                continue;
            }
            double v = Math.max(0, Math.min(1, (oy + ty - visTop) / span));
            for (int k = 0; k < 4; k++) {
                double d = (BAYER4[k | (sy & 3) << 2] + 0.5) / 16 - 0.5;
                double vv = Math.max(0, Math.min(1, v + d * 0.06));
                band[k] = EnvironmentBuilder.mixRgb(env.skyTop, env.skyBottom, Math.round(vv * 12) / 12.0);
            }
            boolean clouds = env.cloud > 0.04;
            boolean stars = env.stars && v < 0.75;
            // one star at most in each 6 x 6 block of the sky, at a place of its own
            long by = Math.floorDiv(sy, 6);
            int starRow = Math.floorMod(sy, 6);
            long lastBlock = Long.MIN_VALUE;
            int starAt = -1, starCol = 0;
            for (int tx = 0; tx < w; tx++) {
                if (aux[row + tx] != 0) continue;
                int sx = ox + tx - camX;
                int c = band[sx & 3];
                if (stars) {
                    long bx = Math.floorDiv(sx, 6);
                    if (bx != lastBlock) {
                        lastBlock = bx;
                        boolean here = starRow == (int) (Noise.unit(bx, by, 603) * 6) && Noise.unit(bx, by, 601) < 0.10;
                        starAt = here ? (int) (Noise.unit(bx, by, 602) * 6) : -1;
                        starCol = here ? (Noise.unit(bx, by, t / 20) < 0.15 ? 0x8890b0 : 0xd8dcf0) : 0;
                    }
                    if (starAt >= 0 && Math.floorMod(sx, 6) == starAt) c = starCol;
                }
                if (clouds) {
                    double cv = 0.65 * Noise.smooth2((sx + t * 0.03 * Math.abs(env.windX + 0.3)) / 22.0, sy / 8.0, 611)
                        + 0.35 * Noise.smooth2(sx / 9.0, sy / 4.0, 612);
                    double thr = 1 - env.cloud * 0.7;
                    double d = (BAYER4[(sx & 3) | (sy & 3) << 2] + 0.5) / 16 - 0.5;
                    if (cv > thr + d * 0.06) {
                        // fair-weather clouds are lighter than the sky; rain clouds are darker
                        int cc = env.rain > 0.3 ? EnvironmentBuilder.mixRgb(c, 0x1a1c24, 0.35) : EnvironmentBuilder.mixRgb(c, cloudCol, 0.8);
                        c = EnvironmentBuilder.mixRgb(c, cc, Math.min(1, (cv - thr) * 5 + 0.35));
                    }
                }
                color[row + tx] = c;
                aux[row + tx] = skyAux;
            }
        }
    }
}
