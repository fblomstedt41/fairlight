package org.entos.fairlight.render;

import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.Graphics2D;

/** Draws the parts of a scene. Coordinates are pixels at base scale; Renderer takes care of the scaling. */
public interface ItemPainter {
    /** Fills the background. The coordinates here are the whole image's, in real pixels. */
    void background(Graphics2D g, Scene scene, int w, int h);

    /** Draws a thing. dim is true for what shows through an opening. */
    void paint(Graphics2D g, DrawItem item, boolean dim);
}
