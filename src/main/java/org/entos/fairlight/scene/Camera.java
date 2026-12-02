package org.entos.fairlight.scene;

/** The camera's position: the pixel at base scale that lies in the middle of the picture, and the zoom. */
public final class Camera {
    public double cx, cy;
    public double zoom = 1;
    /** Temporary offset while the picture shakes, in pixels at base scale. */
    public double ox, oy;

    public double viewW() { return Projection.VIEW_W / zoom; }
    public double viewH() { return Projection.VIEW_H / zoom; }
}
