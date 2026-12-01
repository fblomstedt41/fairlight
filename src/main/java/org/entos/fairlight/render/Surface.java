package org.entos.fairlight.render;

/**
 * A material: the colour at each point of a surface. Coordinates are in world units, either world
 * coordinates (floors, walls) or relative to the object (figures, furniture), so textures never swim.
 */
public interface Surface {
    /** Emissive: not darkened by the lighting. */
    int EMISSIVE = 1 << 24;

    /** Material class for the lighting pass, placed in bits 25..28. */
    static int cls(int c) { return c << 25; }

    /**
     * @param face TexelRaster.TOP, XF or YF
     * @param tx   the texel's x in the world-anchored grid, for dithering
     * @return RGB in bits 0..23, plus EMISSIVE and a material class
     */
    int shade(int face, double u, double v, double w, int tx, int ty);
}
