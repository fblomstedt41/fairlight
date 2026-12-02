package org.entos.fairlight.game;

import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.LevelValidator;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.testkit.BaseRun;
import org.entos.fairlight.testkit.Harness;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The whole game: the base map is valid and a test player wins it without a window. */
class PlaythroughTest {
    @Test
    void theBaseLevelIsValid() {
        LevelValidator.Report r = LevelValidator.check(BaseLevel.def());
        assertEquals(List.of(), r.errors());
        assertEquals(List.of(), r.warnings());
        assertEquals(20, r.reachable().size());
    }

    /** The map file shipped with the game must be exactly the one the code in BaseLevel describes. */
    @Test
    void theShippedLevelFileMatchesTheCode() throws Exception {
        java.nio.file.Path file = java.nio.file.Path.of("src/main/resources/levels/askvinge.json");
        String text = org.entos.fairlight.io.LevelIO.write(BaseLevel.def());
        if (Boolean.getBoolean("golden.update")) java.nio.file.Files.writeString(file, text);
        assertEquals(text, java.nio.file.Files.readString(file), "run with -Dgolden.update=true after a change to BaseLevel");
        assertEquals(text, org.entos.fairlight.io.LevelIO.write(org.entos.fairlight.io.LevelIO.loadResource(
            org.entos.fairlight.io.LevelIO.BASE_LEVEL)));
    }

    @Test
    void theTestPlayerWinsTheWholeGame() throws Exception {
        Harness h = new Harness(WorldFactory.build(org.entos.fairlight.io.LevelIO.parse(
            org.entos.fairlight.io.LevelIO.write(BaseLevel.def()))));
        BaseRun run = new BaseRun(h);
        run.verbose = true;
        run.play();
        assertTrue(h.world.won, "the game should be won");
        assertTrue(h.player().actor.health > 0);
        assertEquals(10, h.world.inventory.journal.size(), "all ten scrolls should have been read");
        System.out.printf("whole game: %d min %d s, health left %d%n", h.world.tick / 3600, h.world.tick / 60 % 60,
            h.player().actor.health);
        // the recording ships with the game and is shown with the --demo flag
        java.nio.file.Path file = java.nio.file.Path.of("src/main/resources/replays/playthrough.json");
        if (Boolean.getBoolean("golden.update")) {
            org.entos.fairlight.io.ReplayIO.save(org.entos.fairlight.io.ReplayIO.pack("askvinge", h.recorded), file);
        }
    }

    /** The shipped recording must still lead to a win. If it breaks, the game has changed. */
    @Test
    void theShippedReplayStillWins() {
        org.entos.fairlight.io.ReplayIO.Replay r = org.entos.fairlight.io.ReplayIO.loadDemo();
        assertNotNull(r, "the recording is missing: run with -Dgolden.update=true");
        Harness h = new Harness(WorldFactory.build(org.entos.fairlight.io.LevelIO.loadResource(
            org.entos.fairlight.io.LevelIO.BASE_LEVEL)));
        for (org.entos.fairlight.core.sim.InputFrame f : org.entos.fairlight.io.ReplayIO.unpack(r)) h.step(f);
        assertTrue(h.world.won, "the recording no longer wins. Run with -Dgolden.update=true if the change is intended");
    }
}
