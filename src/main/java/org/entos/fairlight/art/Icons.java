package org.entos.fairlight.art;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.render.TexelRaster;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Projection;

import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/** Small pixel-art pictures of things, for the inventory: drawn with the game's own art and plain light. */
public final class Icons implements Function<Body, BufferedImage> {
    private final PixelArt art = new PixelArt();
    private final Map<String, BufferedImage> cache = new ConcurrentHashMap<>();
    private static final float[] FACE = { 1.12f, 0.74f, 0.9f, 1f };

    @Override
    public BufferedImage apply(Body b) {
        String state = b.item != null && b.item.opens != null ? "key:" + b.item.opens : "";
        return cache.computeIfAbsent(b.kind + "|" + state + "|" + b.sx + "x" + b.sy + "x" + b.sz, k -> draw(b, state));
    }

    private BufferedImage draw(Body body, String state) {
        Bounds3D box = Bounds3D.ofCentre(0, 0, 0, body.sx, body.sy, body.sz);
        int x0 = (int) Math.floor(Projection.sx(box.minX(), box.maxY()) / 2) - 3, x1 = (int) Math.ceil(Projection.sx(box.maxX(), box.minY()) / 2) + 3;
        int y0 = (int) Math.floor(Projection.sy(box.minX(), box.minY(), box.maxZ()) / 2) - 6;
        int y1 = (int) Math.ceil(Projection.sy(box.maxX(), box.maxY(), 0) / 2) + 2;
        int w = x1 - x0, h = y1 - y0;
        int[] c = new int[w * h], a = new int[w * h];
        TexelRaster r = new TexelRaster(c, a, w, w, h, x0, y0);
        art.paint(r, new DrawItem(DrawItem.Kind.BODY, box, body.kind, body.id, Dir8.S, state, 0), null);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < c.length; i++) {
            if (a[i] == 0) continue;
            int ni = TexelRaster.normal(a[i]);
            float f = (a[i] & TexelRaster.EMISSIVE) != 0 ? 1f
                : ni != 0 ? 0.78f + 0.36f * TexelRaster.NZ[ni] + 0.06f * TexelRaster.NY[ni] - 0.04f * TexelRaster.NX[ni] : FACE[TexelRaster.face(a[i])];
            int rr = Math.min(255, (int) ((c[i] >> 16 & 255) * f * 1.15f)), gg = Math.min(255, (int) ((c[i] >> 8 & 255) * f * 1.15f)),
                bb = Math.min(255, (int) ((c[i] & 255) * f * 1.15f));
            img.setRGB(i % w, i / w, 0xff000000 | rr << 16 | gg << 8 | bb);
        }
        return img;
    }
}
