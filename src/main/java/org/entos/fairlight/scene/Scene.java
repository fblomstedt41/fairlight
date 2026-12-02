package org.entos.fairlight.scene;

import java.util.ArrayList;
import java.util.List;

/** Everything to draw for a space, in the right order. Plain data without a graphics library. */
public final class Scene {
    /** A glimpse of the neighbouring space through an opening in a far wall. */
    public static final class Glimpse {
        /** The hole's quadrilateral on the front and back of the wall, as {x, y, z} per corner. */
        public double[][] front, back;
        /**
         * For an open side: the strip of the neighbour beyond the edge, as box corners {x, y, z}, and the ground of that
         * strip. What is seen through the side is clipped to these instead of to the hole. Null for doors and windows.
         */
        public double[][] view, ground;
        public String spaceId;
        public final List<DrawItem> floors = new ArrayList<>();
        public final List<DrawItem> items = new ArrayList<>();
        /** The neighbour's footprint and floor: {minX, minY, maxX, maxY, floorZ}. */
        public double[] bounds;
        public boolean outdoors;
        public String kind;
        public String ambience;
    }

    public String spaceId;
    public boolean outdoors;
    /** Kind of the current space (a SpaceKind name). */
    public String kind;
    /** Atmosphere of the current space, or null. */
    public String ambience;
    /** The current space's footprint and floor: {minX, minY, maxX, maxY, floorZ}. */
    public double[] bounds;
    /** World tick the scene was built at. Animation and particles follow it. */
    public long tick;
    /** Light and sky at this moment; null draws the scene with plain daylight. */
    public Environment env;
    public final List<Light> lights = new ArrayList<>();
    public final List<Shadow> shadows = new ArrayList<>();
    /** Solid boxes in the current space that throw sun, moon and fire shadows on the floor. */
    public final List<org.entos.fairlight.core.geom.Bounds3D> casters = new ArrayList<>();
    /** Boxes at least waist high that stand between dragon fire and the ground; with the fire's origin. */
    public final List<org.entos.fairlight.core.geom.Bounds3D> fireCasters = new ArrayList<>();
    public double[] fireOrigin;
    /**
     * The dragon's breath, when there is one in the current space: the head's middle, the mouth, the direction of
     * the fire, the ground's height, the stage (0 drawing breath, 1 fire, 2 embers afterwards), ticks into it, and
     * what stops the flames.
     */
    public record Breath(double hx, double hy, double mx, double my, double mz, double dx, double dy, double floorZ, int stage, int timer,
                         long seed, FireGeometry geo) { }

    public Breath breath;

    /**
     * The dragon's fire from the air: the mouth, where the fire meets the ground now, the direction of the flight,
     * the ground's height, where the burning trail began and how long it is, the stage (0 hanging in the air with
     * its line chosen, 1 the pass, 2 the trail burning down afterwards), ticks since the end of the trail was lit,
     * and a seed.
     */
    public record AirFire(double mx, double my, double mz, double gx, double gy, double ux, double uy, double floorZ, double x0, double y0,
                          double along, int stage, int age, long seed) { }

    public AirFire airFire;
    /** The body the player would act on with E, outlined in gold; -1 for none. */
    public int focusBodyId = -1;
    public final List<Glimpse> glimpses = new ArrayList<>();
    public final List<DrawItem> floors = new ArrayList<>();
    /** Sorted from back to front. */
    public final List<DrawItem> items = new ArrayList<>();
    /** The number of cycles in the depth order that could not be resolved. Should be zero. */
    public int unresolvedCycles;
}
