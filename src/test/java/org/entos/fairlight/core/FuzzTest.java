package org.entos.fairlight.core;

import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.testkit.Fixtures;
import org.entos.fairlight.testkit.Harness;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Slumpade knapptryck med fast frö. Harness kontrollerar varje steg att inget går sönder. */
class FuzzTest {
    static final Button[] PLAY = { Button.UP, Button.DOWN, Button.LEFT, Button.RIGHT, Button.RUN, Button.JUMP,
        Button.USE, Button.DROP, Button.ATTACK, Button.EAT, Button.SLOT1, Button.SLOT2 };

    static InputFrame random(Random rnd, InputFrame last) {
        if (rnd.nextInt(8) != 0) return last;
        int bits = 0;
        for (Button b : PLAY) if (rnd.nextInt(4) == 0) bits |= b.bit();
        return new InputFrame(bits);
    }

    static String run(long seed, int ticks, double x, double y, double z) {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(x, y, z);
        World w = b.build();
        Harness h = new Harness(w);
        Random rnd = new Random(seed);
        InputFrame in = InputFrame.NONE;
        for (int i = 0; i < ticks; i++) {
            in = random(rnd, in);
            h.step(in);
        }
        return w.player().x + "," + w.player().y + "," + w.player().z + "," + w.player().spaceId;
    }

    @Test
    void shortRandomWalksKeepEverythingValid() {
        for (long seed = 1; seed <= 6; seed++) run(seed, 3000, 3, 5, 0);
    }

    @Test
    void sameInputGivesSameGame() {
        assertEquals(run(42, 4000, 8, 5, 0), run(42, 4000, 8, 5, 0));
    }

    @Test
    @Tag("slow")
    void longRandomWalks() {
        for (long seed = 100; seed < 106; seed++) run(seed, 100_000, 3, 5, 0);
        for (long seed = 200; seed < 203; seed++) run(seed, 100_000, 3, 5, 2.5);
    }
}
