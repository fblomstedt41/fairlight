package org.entos.fairlight.game;

import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.level.LevelValidator;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.testkit.BaseRun;
import org.entos.fairlight.testkit.Harness;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Hela spelet: grundkartan är giltig och en testspelare vinner den utan fönster. */
class PlaythroughTest {
    @Test
    void theBaseLevelIsValid() {
        LevelValidator.Report r = LevelValidator.check(BaseLevel.def());
        assertEquals(List.of(), r.errors());
        assertEquals(List.of(), r.warnings());
        assertEquals(20, r.reachable().size());
    }

    /** Kartfilen som följer med spelet ska vara exakt den som koden i BaseLevel beskriver. */
    @Test
    void theShippedLevelFileMatchesTheCode() throws Exception {
        java.nio.file.Path file = java.nio.file.Path.of("src/main/resources/levels/askvinge.json");
        String text = org.entos.fairlight.io.LevelIO.write(BaseLevel.def());
        if (Boolean.getBoolean("golden.update")) java.nio.file.Files.writeString(file, text);
        assertEquals(text, java.nio.file.Files.readString(file), "kör med -Dgolden.update=true efter en ändring i BaseLevel");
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
        assertTrue(h.world.won, "spelet ska vara vunnet");
        assertTrue(h.player().actor.health > 0);
        assertEquals(10, h.world.inventory.journal.size(), "alla tio rullar ska vara lästa");
        System.out.printf("hela spelet: %d min %d s, hälsa kvar %d%n", h.world.tick / 3600, h.world.tick / 60 % 60,
            h.player().actor.health);
        // inspelningen följer med spelet och visas med flaggan --demo
        java.nio.file.Path file = java.nio.file.Path.of("src/main/resources/replays/genomspelning.json");
        if (Boolean.getBoolean("golden.update")) {
            org.entos.fairlight.io.ReplayIO.save(org.entos.fairlight.io.ReplayIO.pack("askvinge", h.recorded), file);
        }
    }

    /** Den medföljande inspelningen ska fortfarande leda till seger. Går den sönder har spelet ändrats. */
    @Test
    void theShippedReplayStillWins() {
        org.entos.fairlight.io.ReplayIO.Replay r = org.entos.fairlight.io.ReplayIO.loadDemo();
        assertNotNull(r, "inspelningen saknas: kör med -Dgolden.update=true");
        Harness h = new Harness(WorldFactory.build(org.entos.fairlight.io.LevelIO.loadResource(
            org.entos.fairlight.io.LevelIO.BASE_LEVEL)));
        for (org.entos.fairlight.core.sim.InputFrame f : org.entos.fairlight.io.ReplayIO.unpack(r)) h.step(f);
        assertTrue(h.world.won, "inspelningen vinner inte längre. Kör med -Dgolden.update=true om ändringen är avsedd");
    }
}
