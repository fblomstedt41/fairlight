package org.entos.fairlight.render;

import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Ritar varje sak i en egen platt färg. Bilden visar då vilken sak som ligger överst
 * i varje bildpunkt, vilket testerna använder för att granska bildens uppbyggnad.
 */
public final class IdPainter implements ItemPainter {
    /** Sakerna i den ordning de ritades. Färgen för sak i är i + 1. */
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

    /** Saken som ligger överst i en bildpunkt, eller null för bakgrund. */
    public DrawItem at(int rgb) {
        int i = (rgb & 0xffffff) - 1;
        return i >= 0 && i < painted.size() ? painted.get(i) : null;
    }

    public boolean dimAt(int rgb) {
        int i = (rgb & 0xffffff) - 1;
        return i >= 0 && i < painted.size() && dimmed.get(i);
    }
}
