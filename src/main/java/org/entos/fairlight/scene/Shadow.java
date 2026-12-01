package org.entos.fairlight.scene;

/** A soft oval shadow on the surface at height z, under a body. Strength 0..1. */
public record Shadow(double x, double y, double z, double rx, double ry, float strength) { }
