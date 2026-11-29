package org.entos.fairlight.render;

import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Ritar världen skarpt vid vilken zoom som helst: först i hel förstoring till en bild i minnet,
 * sedan en enda nedskalning till fönstrets storlek.
 */
public final class FrameComposer {
    private BufferedImage buffer;

    /**
     * @param winW fönstrets bredd i bildpunkter
     * @param winH fönstrets höjd
     */
    public void draw(Graphics2D g, int winW, int winH, Scene scene, Camera cam, ItemPainter painter) {
        double windowScale = winW / (double) Projection.VIEW_W;
        double zoom = cam.zoom;
        int k = Math.max(1, (int) Math.ceil(zoom * windowScale - 1e-9));
        int w = (int) Math.ceil(Projection.VIEW_W * k / zoom), h = (int) Math.ceil(Projection.VIEW_H * k / zoom);
        if (buffer == null || buffer.getWidth() < w || buffer.getHeight() < h) {
            buffer = new BufferedImage(Math.max(w, buffer == null ? 0 : buffer.getWidth()),
                Math.max(h, buffer == null ? 0 : buffer.getHeight()), BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D bg = buffer.createGraphics();
        bg.setClip(0, 0, w, h);
        Renderer.draw(bg, scene, cam, k, w, h, painter);
        bg.dispose();
        boolean exact = w == winW && h == winH;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
            exact ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(buffer, 0, 0, winW, winH, 0, 0, w, h, null);
    }
}
