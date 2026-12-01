package org.entos.fairlight.art;

import org.entos.fairlight.render.Solid;
import org.entos.fairlight.render.Surface;
import org.entos.fairlight.render.TexelRaster;
import org.entos.fairlight.scene.Projection;

/**
 * A figure's own frame: u forward, v to its left, w up from its foot, turned to face any direction. Parts are round
 * shapes placed in that frame. While a rig is open, its parts cut into each other by depth, so their order does
 * not matter, and materials follow the figure as it turns.
 */
final class Rig {
    final TexelRaster r;
    final double cx, cy, cz, fx, fy;

    /** Opens a rig at a foot point facing (dx, dy); reach is how far parts may stick out, for the depth buffer. */
    Rig(TexelRaster r, double cx, double cy, double cz, double dx, double dy, double reach, double height) {
        double l = Math.sqrt(dx * dx + dy * dy);
        this.r = r;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.fx = l < 1e-9 ? 0 : dx / l;
        this.fy = l < 1e-9 ? 1 : dy / l;
        double x0 = cx - reach + r.offX, x1 = cx + reach + r.offX, y0 = cy - reach + r.offY, y1 = cy + reach + r.offY;
        int tx0 = (int) Math.floor(Projection.sx(x0, y1) / 2) - r.ox - 2, tx1 = (int) Math.ceil(Projection.sx(x1, y0) / 2) - r.ox + 2;
        int ty0 = (int) Math.floor(Projection.sy(x0, y0, cz + height) / 2) - r.oy - 2;
        int ty1 = (int) Math.ceil(Projection.sy(x1, y1, cz - 0.2) / 2) - r.oy + 2;
        r.beginFigure(tx0, ty0, tx1, ty1);
        r.local = true;
        r.turned = true;
        r.fx = fx;
        r.fy = fy;
        r.localX = cx + r.offX;
        r.localY = cy + r.offY;
        r.localZ = cz;
    }

    /** Another frame in the same figure, sharing its depth buffer: a head turned its own way, for instance. */
    Rig frame(double x, double y, double z, double dx, double dy) { return new Rig(this, x, y, z, dx, dy); }

    private Rig(Rig parent, double cx, double cy, double cz, double dx, double dy) {
        double l = Math.sqrt(dx * dx + dy * dy);
        this.r = parent.r;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.fx = l < 1e-9 ? parent.fx : dx / l;
        this.fy = l < 1e-9 ? parent.fy : dy / l;
    }

    /** A ball at a world point. */
    void ballAt(double[] p, double rad, Surface s) { r.solid(Solid.Ellipsoid.ball(p[0], p[1], p[2], rad), s); }

    /** A limb between two world points. */
    void limbAt(double[] a, double r0, double[] b, double r1, Surface s) {
        r.solid(new Solid.RoundCone(a[0], a[1], a[2], r0, b[0], b[1], b[2], r1), s);
    }

    /** A sheet through world points. */
    void sheetAt(double[][] pts, Surface front, Surface back) { r.solid(new Solid.Sheet(pts), front, back); }

    void close() {
        r.endFigure();
        r.local = false;
        r.turned = false;
        r.fx = 1;
        r.fy = 0;
    }

    double x(double u, double v) { return cx + u * fx - v * fy; }

    double y(double u, double v) { return cy + u * fy + v * fx; }

    /** True if the figure's front can be seen: it faces the viewer more than away. */
    boolean facesViewer() { return fx + fy > -0.2; }

    void ball(double u, double v, double w, double rad, Surface s) {
        r.solid(Solid.Ellipsoid.ball(x(u, v), y(u, v), cz + w, rad), s);
    }

    /** An ellipsoid with radii along the figure's forward, side and up axes. */
    void egg(double u, double v, double w, double ru, double rv, double rw, Surface s) {
        r.solid(Solid.Ellipsoid.of(x(u, v), y(u, v), cz + w, ru, rv, rw, fx, fy), s);
    }

    /** An ellipsoid tilted forward by an angle (as cosine and sine) about the side axis. */
    void egg(double u, double v, double w, double ru, double rv, double rw, double cos, double sin, Surface s) {
        double[] a1 = { fx * cos, fy * cos, sin }, a2 = { -fy, fx, 0 }, a3 = { -fx * sin, -fy * sin, cos };
        r.solid(new Solid.Ellipsoid(x(u, v), y(u, v), cz + w, a1, a2, a3, ru, rv, rw), s);
    }

    /** A limb: a round cone from one joint to another, with a radius at each end. */
    void limb(double u0, double v0, double w0, double r0, double u1, double v1, double w1, double r1, Surface s) {
        r.solid(new Solid.RoundCone(x(u0, v0), y(u0, v0), cz + w0, r0, x(u1, v1), y(u1, v1), cz + w1, r1), s);
    }

    void limb(double[] a, double r0, double[] b, double r1, Surface s) { limb(a[0], a[1], a[2], r0, b[0], b[1], b[2], r1, s); }

    void cyl(double u0, double v0, double w0, double u1, double v1, double w1, double rad, Surface s) {
        r.solid(new Solid.Cylinder(x(u0, v0), y(u0, v0), cz + w0, x(u1, v1), y(u1, v1), cz + w1, rad), s);
    }

    /** A box turned with the figure: centre and half sizes along forward, side and up. */
    void block(double u, double v, double w, double hu, double hv, double hw, Surface s) {
        r.solid(Solid.OBox.of(x(u, v), y(u, v), cz + w, hu, hv, hw, fx, fy), s);
    }

    /** A thin sheet through figure points {u, v, w}, with another material on its back. */
    void sheet(double[][] uvw, Surface front, Surface back) {
        double[][] pts = new double[uvw.length][];
        for (int i = 0; i < uvw.length; i++) pts[i] = new double[] { x(uvw[i][0], uvw[i][1]), y(uvw[i][0], uvw[i][1]), cz + uvw[i][2] };
        r.solid(new Solid.Sheet(pts), front, back);
    }

    /** A single pixel or small square at a figure point, such as an eye. */
    void dot(double u, double v, double w, Surface s, int size) {
        r.dot(x(u, v), y(u, v), cz + w, s, TexelRaster.XF, size);
    }

    /** A figure point in world coordinates. */
    double[] at(double u, double v, double w) { return new double[] { x(u, v), y(u, v), cz + w }; }
}
