package org.entos.fairlight.core;

import org.entos.fairlight.core.geom.Axis;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Bounds3DTest {
    @Test
    void touchingBoxesDoNotIntersect() {
        Bounds3D a = new Bounds3D(0, 0, 0, 1, 1, 1);
        assertFalse(a.intersects(new Bounds3D(1, 0, 0, 2, 1, 1)));
        assertTrue(a.intersects(new Bounds3D(0.9, 0, 0, 2, 1, 1)));
        assertFalse(a.intersects(new Bounds3D(0, 0, 1, 1, 1, 2)));
    }

    @Test
    void centreBoxAndExtrude() {
        Bounds3D b = Bounds3D.ofCentre(2, 3, 1, 0.5, 0.5, 1);
        assertEquals(1.75, b.minX());
        assertEquals(3.25, b.maxY());
        assertEquals(2, b.maxZ());
        assertEquals(1.25, b.extrude(Axis.X, -0.5).minX());
        assertEquals(2.25, b.extrude(Axis.X, -0.5).maxX());
        assertEquals(2.5, b.extrude(Axis.Z, 0.5).maxZ());
    }

    @Test
    void directions() {
        assertEquals(Dir8.N, Dir8.of(0, -1, Dir8.S));
        assertEquals(Dir8.SE, Dir8.of(1, 1, Dir8.S));
        assertEquals(Dir8.W, Dir8.nearest(-3, 0.1, Dir8.S));
        assertEquals(Dir8.S, Dir8.nearest(0, 0, Dir8.S));
        assertEquals(Dir8.N, Dir8.NE.cardinal());
    }

    @Test
    void inputFrameEdges() {
        InputFrame a = InputFrame.of(Button.JUMP, Button.UP);
        assertTrue(a.has(Button.JUMP));
        assertFalse(a.has(Button.RUN));
        assertTrue(a.pressed(Button.JUMP, InputFrame.NONE));
        assertFalse(a.pressed(Button.JUMP, a));
    }
}
