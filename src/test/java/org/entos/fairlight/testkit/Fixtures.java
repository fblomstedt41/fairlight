package org.entos.fairlight.testkit;

import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Opening;
import org.entos.fairlight.core.model.SpaceKind;

/** Small test worlds shared by the tests. */
public final class Fixtures {
    private Fixtures() { }

    /**
     * Three spaces: a room R, a yard C east of the room and an upper floor U on top of the room.
     * A door between R and C, a stair from R up to U, a window from U out over the yard.
     */
    public static WorldBuilder threeSpaces() {
        WorldBuilder b = new WorldBuilder();
        b.space("R", "Room", SpaceKind.ROOM, 0, 2, 5, 7, 0, 2.25, "plank");
        b.space("C", "Yard", SpaceKind.COURTYARD, 5, 0, 15, 10, 0, 6, "cobble");
        b.space("U", "Upper floor", SpaceKind.TOWER, 0, 2, 5, 7, 2.5, 2.25, "plank").floorHoles
            .add(new double[] { 2.0, 2.125, 4.875, 3.125 });
        // the room
        b.wall("R.N", true, 2, 0, 5, 0, 2.25, "ashlar");
        b.wall("R.S", true, 7, 0, 5, 0, 2.25, "ashlar");
        b.wall("R.W", false, 0, 2, 7, 0, 2.25, "ashlar");
        b.wall("R.E", false, 5, 2, 7, 0, 2.5, "ashlar");
        b.doorway("R.E", 4, 5);
        // the upper floor
        b.wall("U.N", true, 2, 0, 5, 2.5, 2.25, "ashlar");
        b.wall("U.S", true, 7, 0, 5, 2.5, 2.25, "ashlar");
        b.wall("U.W", false, 0, 2, 7, 2.5, 2.25, "ashlar");
        b.wall("U.E", false, 5, 2, 7, 2.5, 2.25, "ashlar");
        b.opening("U.E", Opening.Kind.WINDOW, 4, 5, 0.75, 1.75);
        // the yard
        b.wall("C.Wa", false, 5, 0, 2, 0, 2.5, "ashlar");
        b.wall("C.Wb", false, 5, 7, 10, 0, 2.5, "ashlar");
        b.wall("C.N", true, 0, 5, 15, 0, 2.5, "ashlar");
        b.wall("C.S", true, 10, 5, 15, 0, 2.5, "ashlar");
        b.wall("C.E", false, 15, 0, 10, 0, 2.5, "ashlar");
        // a stair in the room along the north wall
        b.stairs(1.25, 2.625, 0, 1, 0, 10, 0.35, 1.0);
        b.solid("crate", 1.5, 6, 0, 1, 1, 0.5, 40);
        b.solid("barrel", 10, 3, 0, 0.8, 0.8, 0.6, 60);
        b.solid("crate", 2, 5.5, 2.5, 1, 1, 0.5, 40);
        return b;
    }
}
