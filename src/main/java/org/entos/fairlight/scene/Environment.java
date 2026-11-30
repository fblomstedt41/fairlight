package org.entos.fairlight.scene;

/**
 * Light and sky at one moment: the hour, sun and moon, the colour of the sky and of the ambient light,
 * clouds, rain and wind. Built by EnvironmentBuilder from the world clock and weather.
 */
public final class Environment {
    public static final int TOP = 0, XFACE = 1, YFACE = 2;

    public double hour;
    public long tick;
    /** Sky gradient, top and horizon. */
    public int skyTop, skyBottom;
    /** Light from the open sky, per channel. */
    public float[] skyLight = new float[3];
    /** Direction towards the sun or moon, whichever lights the scene, and its colour (zero if none). */
    public double[] lightDir = { 0, 0, 1 };
    public float[] direct = new float[3];
    /** 0 by day, 1 in deep night. */
    public double night;
    public double cloud, rain;
    /** Wind along x and y, units per second, for rain, ash and clouds. */
    public double windX, windY;
    /** Ground mist amount by time of day (multiplied by the space's own mist). */
    public double mist;
    /** Strength of sun or moon shadows, 0..1. */
    public double shadow;
    public boolean stars;
    /** True when the picture should be drawn without daylight changes (editor overview). */
    public boolean ambientOnly;

    private static final float[] SKY_FACE = { 1.0f, 0.80f, 0.90f };
    private static final double[][] NORMALS = { { 0, 0, 1 }, { 1, 0, 0 }, { 0, 1, 0 } };

    /**
     * Ambient light on a surface facing any direction (a unit normal). For the three box faces it gives what
     * {@link #ambient} gives: the sky's share falls off towards the sides, and only half reaches a face turned down.
     */
    public float[] ambientN(String kind, boolean outdoors, double nx, double ny, double nz) {
        double sky = SKY_FACE[1] * nx * nx + SKY_FACE[2] * ny * ny + (nz >= 0 ? SKY_FACE[0] : 0.55f) * nz * nz;
        float[] out = new float[3];
        if (outdoors) {
            double nd = Math.max(0, nx * lightDir[0] + ny * lightDir[1] + nz * lightDir[2]);
            for (int c = 0; c < 3; c++) out[c] = (float) (skyLight[c] * sky + direct[c] * nd);
        } else {
            boolean low = "LOW".equals(kind);
            float[] base = low ? new float[] { 0.12f, 0.11f, 0.11f } : new float[] { 0.17f, 0.155f, 0.14f };
            double share = low ? 0.2 : 0.78;
            for (int c = 0; c < 3; c++) out[c] = (float) ((base[c] + skyLight[c] * share) * sky);
        }
        return out;
    }

    /** Ambient light on a face of the given orientation, for a space of the given kind. */
    public float[] ambient(String kind, boolean outdoors, int face) {
        float[] out = new float[3];
        if (outdoors) {
            double nd = Math.max(0, NORMALS[face][0] * lightDir[0] + NORMALS[face][1] * lightDir[1] + NORMALS[face][2] * lightDir[2]);
            for (int c = 0; c < 3; c++) out[c] = (float) (skyLight[c] * SKY_FACE[face] + direct[c] * nd);
        } else {
            boolean low = "LOW".equals(kind);
            float[] base = low ? new float[] { 0.12f, 0.11f, 0.11f } : new float[] { 0.17f, 0.155f, 0.14f };
            double share = low ? 0.2 : 0.78;
            for (int c = 0; c < 3; c++) out[c] = (float) ((base[c] + skyLight[c] * share) * SKY_FACE[face]);
        }
        return out;
    }
}
