package org.entos.fairlight.render;

import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.Graphics2D;

/** Ritar scenens delar. Koordinaterna är bildpunkter i grundskala; skalningen sköter Renderer. */
public interface ItemPainter {
    /** Fyller bakgrunden. Koordinaterna här är hela bildens, i verkliga bildpunkter. */
    void background(Graphics2D g, Scene scene, int w, int h);

    /** Ritar en sak. dim är sant för det som skymtar genom en öppning. */
    void paint(Graphics2D g, DrawItem item, boolean dim);
}
