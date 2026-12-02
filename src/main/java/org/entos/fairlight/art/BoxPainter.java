package org.entos.fairlight.art;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.render.Iso;
import org.entos.fairlight.render.ItemPainter;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;

/** Draws everything as shaded boxes. Simple but complete: every archetype gets a picture with nothing drawn by hand. */
public class BoxPainter implements ItemPainter {
    protected static final double DIM = 0.6;
    protected static final BasicStroke ONE = new BasicStroke(1), TWO = new BasicStroke(2);
    public static final Color SKY = new Color(0x9db4c4);
    public static final Color DARK = new Color(0x14141c);

    @Override
    public void background(Graphics2D g, Scene scene, int w, int h) {
        g.setColor(scene.outdoors ? SKY : DARK);
        g.fillRect(0, 0, w, h);
    }

    @Override
    public void paint(Graphics2D g, DrawItem item, boolean dim) {
        double f = dim ? DIM : 1.0;
        int base = Palette.base(item.sprite());
        switch (item.kind()) {
            case FLOOR -> floor(g, item.box(), base, f);
            case PLINTH -> prism(g, item.box(), base, f * 0.8);
            case BARS -> bars(g, item.box(), f);
            case DOOR -> {
                if ("grille".equals(item.sprite()) && !item.state().startsWith("low")) bars(g, item.box(), f);
                else prism(g, item.box(), base, f);
            }
            case BODY -> body(g, item, base, f);
            case EFFECT -> { }
            default -> prism(g, item.box(), base, f);
        }
    }

    protected void floor(Graphics2D g, Bounds3D b, int base, double f) {
        g.setColor(Palette.shade(base, f));
        g.fillPolygon(Iso.top(b));
        g.setColor(Palette.shade(base, f * 0.88));
        g.setStroke(ONE);
        double z = b.maxZ();
        for (double x = Math.ceil(b.minX()); x <= b.maxX() + 1e-9; x++) {
            g.drawLine(Iso.px(x, b.minY()), Iso.py(x, b.minY(), z), Iso.px(x, b.maxY()), Iso.py(x, b.maxY(), z));
        }
        for (double y = Math.ceil(b.minY()); y <= b.maxY() + 1e-9; y++) {
            g.drawLine(Iso.px(b.minX(), y), Iso.py(b.minX(), y, z), Iso.px(b.maxX(), y), Iso.py(b.maxX(), y, z));
        }
    }

    protected void prism(Graphics2D g, Bounds3D b, int base, double f) {
        Polygon top = Iso.top(b), left = Iso.left(b), right = Iso.right(b);
        g.setColor(Palette.shade(base, f * 1.12));
        g.fillPolygon(top);
        g.setColor(Palette.shade(base, f * 0.86));
        g.fillPolygon(left);
        g.setColor(Palette.shade(base, f * 0.66));
        g.fillPolygon(right);
        g.setColor(Palette.shade(base, f * 0.45));
        g.setStroke(ONE);
        g.drawPolygon(top);
        g.drawPolygon(left);
        g.drawPolygon(right);
    }

    protected void bars(Graphics2D g, Bounds3D b, double f) {
        g.setColor(Palette.shade(0x2c2c32, f));
        g.setStroke(TWO);
        boolean alongX = b.sizeX() > b.sizeY();
        double len = alongX ? b.sizeX() : b.sizeY();
        int n = Math.max(2, (int) Math.round(len / 0.2));
        for (int i = 0; i <= n; i++) {
            double t = len * i / n;
            double x = alongX ? b.minX() + t : b.centreX(), y = alongX ? b.centreY() : b.minY() + t;
            g.drawLine(Iso.px(x, y), Iso.py(x, y, b.minZ()), Iso.px(x, y), Iso.py(x, y, b.maxZ()));
        }
        g.setStroke(ONE);
    }

    protected void body(Graphics2D g, DrawItem item, int base, double f) {
        prism(g, item.box(), base, f);
        if ("player".equals(item.sprite()) || item.state().length() > 0) {
            // a mark on the top that shows which way the figure faces
            Bounds3D b = item.box();
            double cx = b.centreX() + item.facing().dx * b.sizeX() * 0.3;
            double cy = b.centreY() + item.facing().dy * b.sizeY() * 0.3;
            g.setColor(Palette.shade(base, f * 0.4));
            g.fillRect(Iso.px(cx, cy) - 2, Iso.py(cx, cy, b.maxZ()) - 1, 4, 3);
        }
    }
}
