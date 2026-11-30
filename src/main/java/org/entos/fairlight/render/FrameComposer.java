package org.entos.fairlight.render;

import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * Ritar världen i fönstret som pixelkonst. Världen ritas först i en pixelram, där en pixel är
 * 2 x 2 bildpunkter i grundskala och rutnätet sitter fast i världen. Sedan förstoras pixelramen
 * till fönstret. Innehållet beror därför inte på zoom eller kamerans läge, och pixlarna glider aldrig.
 */
public final class FrameComposer {
    /** Bildpunkter i grundskala per pixel. */
    public static final int TEXEL = 2;
    /**
     * Pixlar som ritas utanför det som syns. Linjer som skärs av pixelramens kant rastreras olika
     * beroende på var kanten ligger, upp till ett tiotal pixlar in längs linjer med lutningen 2:1.
     * Marginalen håller den skillnaden utanför fönstret.
     */
    public static final int MARGIN = 16;
    /**
     * Pixelramens hörn låses till ett rutnät med denna steglängd. Så länge kameran rör sig inom
     * samma ruta ritas exakt samma pixlar.
     */
    public static final int GRID = 32;

    private BufferedImage texels, device;
    private final Upscaler upscaler = new Upscaler();

    /** Senaste bildrutans pixelram: läge i rutnätet och storlek. Läses av tester och mätningar. */
    public int originX, originY, texelW, texelH;
    public long worldNanos, upscaleNanos;

    public void draw(Graphics2D g, int winW, int winH, Scene scene, Camera cam, ItemPainter painter) {
        double p = winW / (double) Projection.VIEW_W * cam.zoom;
        double s = TEXEL * p;
        double cx = cam.cx + cam.ox, cy = cam.cy + cam.oy;
        int tx0 = Math.floorDiv((int) Math.floor((cx - winW / (2 * p)) / TEXEL) - MARGIN, GRID) * GRID;
        int ty0 = Math.floorDiv((int) Math.floor((cy - winH / (2 * p)) / TEXEL) - MARGIN, GRID) * GRID;
        int tx1 = (int) Math.ceil((cx + winW / (2 * p)) / TEXEL) + MARGIN, ty1 = (int) Math.ceil((cy + winH / (2 * p)) / TEXEL) + MARGIN;
        int tw = Math.floorDiv(tx1 - tx0 + GRID - 1, GRID) * GRID, th = Math.floorDiv(ty1 - ty0 + GRID - 1, GRID) * GRID;
        long t0 = System.nanoTime();
        renderTexels(scene, tx0, ty0, tw, th, painter);
        long t1 = System.nanoTime();
        if (device == null || device.getWidth() != winW || device.getHeight() != winH) {
            device = new BufferedImage(winW, winH, BufferedImage.TYPE_INT_RGB);
        }
        int[] src = ((DataBufferInt) texels.getRaster().getDataBuffer()).getData();
        int[] dst = ((DataBufferInt) device.getRaster().getDataBuffer()).getData();
        double offX = (TEXEL * (double) tx0 - cx) * p + winW / 2.0, offY = (TEXEL * (double) ty0 - cy) * p + winH / 2.0;
        upscaler.scale(src, texels.getWidth(), tw, th, dst, winW, winH, offX, offY, s);
        g.drawImage(device, 0, 0, null);
        worldNanos = t1 - t0;
        upscaleNanos = System.nanoTime() - t1;
    }

    /** Ritar pixelramen med övre vänstra pixeln (tx0, ty0) i världens rutnät. */
    public BufferedImage renderTexels(Scene scene, int tx0, int ty0, int tw, int th, ItemPainter painter) {
        if (texels == null || texels.getWidth() < tw || texels.getHeight() < th) {
            int cw = Math.max(tw, texels == null ? 0 : texels.getWidth()), ch = Math.max(th, texels == null ? 0 : texels.getHeight());
            texels = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D gt = texels.createGraphics();
        gt.setClip(0, 0, tw, th);
        Renderer.drawAt(gt, scene, TEXEL * (double) tx0, TEXEL * (double) ty0, 1.0 / TEXEL, tw, th, painter);
        gt.dispose();
        originX = tx0;
        originY = ty0;
        texelW = tw;
        texelH = th;
        return texels;
    }
}
