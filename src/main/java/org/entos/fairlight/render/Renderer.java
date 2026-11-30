package org.entos.fairlight.render;

import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;

/** Ritar en scen till en Graphics2D. Samma kod används för fönstret, referensbilder och färgkodade kontrollbilder. */
public final class Renderer {
    private Renderer() { }

    /**
     * @param k förstoring av grundskalan
     * @param w bildens bredd i verkliga bildpunkter
     * @param h bildens höjd
     */
    public static void draw(Graphics2D g, Scene scene, Camera cam, int k, int w, int h, ItemPainter painter) {
        draw(g, scene, cam, (double) k, w, h, painter);
    }

    /**
     * Ritar med en godtycklig skala. Bilderna är uppbyggda av ytor och linjer, så de blir
     * skarpa även när skalan inte är ett heltal.
     */
    public static void draw(Graphics2D g, Scene scene, Camera cam, double k, int w, int h, ItemPainter painter) {
        draw(g, scene, Math.round(w / 2.0 - (cam.cx + cam.ox) * k), Math.round(h / 2.0 - (cam.cy + cam.oy) * k), k, w, h, painter);
    }

    /** Ritar så att punkten (originX, originY) i grundskala hamnar i bildens övre vänstra hörn. */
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

    /** Hel förstoring som behövs för att bilden ska bli skarp vid en viss zoom i ett fönster med skalan windowScale. */
    public static int scaleFor(double zoom, int windowScale) {
        return Math.max(1, (int) Math.ceil(zoom * windowScale - 1e-9));
    }
}
