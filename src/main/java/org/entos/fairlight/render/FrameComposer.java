package org.entos.fairlight.render;

import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

import java.awt.Graphics2D;

/**
 * Ritar världen i fönstret vid kamerans zoom. Bilderna är uppbyggda av ytor och linjer och ritas
 * direkt i rätt skala, utan mellanbild.
 */
public final class FrameComposer {
    /**
     * @param winW fönstrets bredd i bildpunkter
     * @param winH fönstrets höjd
     */
    public void draw(Graphics2D g, int winW, int winH, Scene scene, Camera cam, ItemPainter painter) {
        double scale = winW / (double) Projection.VIEW_W * cam.zoom;
        java.awt.Shape clip = g.getClip();
        g.clipRect(0, 0, winW, winH);
        Renderer.draw(g, scene, cam, scale, winW, winH, painter);
        g.setClip(clip);
    }
}
