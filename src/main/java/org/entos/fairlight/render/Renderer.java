package org.entos.fairlight.render;

import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;

/** Draws a scene to a Graphics2D. The same code is used for the window, reference images and colour-coded check images. */
public final class Renderer {
    private Renderer() { }

    /**
     * @param k magnification of the base scale
     * @param w the image's width in real pixels
     * @param h the image's height
     */
    public static void draw(Graphics2D g, Scene scene, Camera cam, int k, int w, int h, ItemPainter painter) {
        draw(g, scene, cam, (double) k, w, h, painter);
    }

    /**
     * Draws at any scale. The images are built from areas and lines, so they stay
     * sharp even when the scale is not a whole number.
     */
    public static void draw(Graphics2D g, Scene scene, Camera cam, double k, int w, int h, ItemPainter painter) {
        draw(g, scene, Math.round(w / 2.0 - (cam.cx + cam.ox) * k), Math.round(h / 2.0 - (cam.cy + cam.oy) * k), k, w, h, painter);
    }

    /** Draws so that the point (originX, originY) at base scale lands in the image's top-left corner. */
    public static void drawAt(Graphics2D g, Scene scene, double originX, double originY, double k, int w, int h,
                              ItemPainter painter) {
        draw(g, scene, -originX * k, -originY * k, k, w, h, painter);
    }

    private static void draw(Graphics2D g, Scene scene, double tx, double ty, double k, int w, int h, ItemPainter painter) {
        AffineTransform oldT = g.getTransform();
        Shape oldClip = g.getClip();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        painter.background(g, scene, w, h);
        g.translate(tx, ty);
        g.scale(k, k);
        Shape viewClip = g.getClip();
        for (Scene.Glimpse gl : scene.glimpses) {
            Area hole = new Area(Iso.poly(gl.front));
            hole.intersect(new Area(Iso.poly(gl.back)));
            if (hole.isEmpty()) continue;
            g.setClip(viewClip);
            g.clip(hole);
            for (DrawItem it : gl.floors) painter.paint(g, it, true);
            for (DrawItem it : gl.items) painter.paint(g, it, true);
        }
        g.setClip(viewClip);
        for (DrawItem it : scene.floors) painter.paint(g, it, false);
        for (DrawItem it : scene.items) painter.paint(g, it, false);
        g.setTransform(oldT);
        g.setClip(oldClip);
    }

    /** The whole-number magnification needed for a sharp image at a given zoom in a window with the scale windowScale. */
    public static int scaleFor(double zoom, int windowScale) {
        return Math.max(1, (int) Math.ceil(zoom * windowScale - 1e-9));
    }
}
