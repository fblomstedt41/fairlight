package org.entos.fairlight.render;

import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws each thing in its own flat colour. The image then shows which thing lies on top
 * at each pixel, which the tests use to check how the image is built up.
 */
public final class IdPainter implements ItemPainter {
    /** The things in the order they were drawn. The colour for thing i is i + 1. */
    public final List<DrawItem> painted = new ArrayList<>();
    public final List<Boolean> dimmed = new ArrayList<>();

    @Override
    public void background(Graphics2D g, Scene scene, int w, int h) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, w, h);
    }

    @Override
    public void paint(Graphics2D g, DrawItem item, boolean dim) {
        if (item.kind() == DrawItem.Kind.EFFECT) return;
        painted.add(item);
        dimmed.add(dim);
        g.setColor(new Color(painted.size()));
        if (item.kind() == DrawItem.Kind.FLOOR) g.fillPolygon(Iso.top(item.box()));
        else g.fillPolygon(Iso.silhouette(item.box()));
    }

    /** The thing that lies on top at a pixel, or null for the background. */
    public DrawItem at(int rgb) {
        int i = (rgb & 0xffffff) - 1;
        return i >= 0 && i < painted.size() ? painted.get(i) : null;
    }

    public boolean dimAt(int rgb) {
        int i = (rgb & 0xffffff) - 1;
        return i >= 0 && i < painted.size() && dimmed.get(i);
    }
}
