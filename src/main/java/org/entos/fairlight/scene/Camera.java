package org.entos.fairlight.scene;

/** Kamerans läge: den bildpunkt i grundskala som ligger mitt i bilden, och zoomen. */
public final class Camera {
    public double cx, cy;
    public double zoom = 1;
    /** Tillfällig förskjutning när bilden skakar, i bildpunkter i grundskala. */
    public double ox, oy;

    public double viewW() { return Projection.VIEW_W / zoom; }
    public double viewH() { return Projection.VIEW_H / zoom; }
}
