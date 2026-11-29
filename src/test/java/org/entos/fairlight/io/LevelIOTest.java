package org.entos.fairlight.io;

import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelValidator;
import org.entos.fairlight.core.level.MiniLevel;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.save.WorldSnapshot;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.testkit.Harness;
import org.entos.fairlight.testkit.MiniRun;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Kartfil, kartgranskning, sparning och inspelning. */
class LevelIOTest {
    @Test
    void levelSurvivesWriteAndReadUnchanged() {
        String first = LevelIO.write(MiniLevel.def());
        LevelDef back = LevelIO.parse(first);
        assertEquals(first, LevelIO.write(back), "läsa och skriva ska ge samma text");
        assertEquals(WorldSnapshot.take(WorldFactory.build(MiniLevel.def()), 0).fingerprint(),
            WorldSnapshot.take(WorldFactory.build(back), 0).fingerprint());
    }

    @Test
    void newerOrForeignFilesAreRefused() {
        LevelDef d = MiniLevel.def();
        d.version = LevelDef.VERSION + 1;
        assertThrows(IllegalArgumentException.class, () -> LevelIO.parse(LevelIO.write(d)));
        assertThrows(IllegalArgumentException.class, () -> LevelIO.parse("{\"format\":\"något annat\"}"));
    }

    @Test
    void theMiniLevelIsValidAndWinnable() {
        LevelValidator.Report r = LevelValidator.check(MiniLevel.def());
        assertEquals(List.of(), r.errors());
        assertEquals(java.util.Set.of("A", "B", "C"), r.reachable());
    }

    @Test
    void theValidatorFindsBrokenLevels() {
        LevelDef noKey = MiniLevel.def();
        noKey.things.removeIf(t -> "key".equals(t.kind));
        assertTrue(LevelValidator.check(noKey).errors().stream().anyMatch(e -> e.contains("C")), "utan nyckel nås inte kammaren");

        LevelDef noBarrel = MiniLevel.def();
        noBarrel.things.removeIf(t -> "barrel".equals(t.kind));
        assertTrue(LevelValidator.check(noBarrel).errors().stream().anyMatch(e -> e.contains("går inte att nå")),
            "utan tunna hålls gallret inte uppe");

        LevelDef hole = MiniLevel.def();
        hole.walls.removeIf(w -> w.id.startsWith("C|."));
        assertTrue(LevelValidator.check(hole).errors().stream().anyMatch(e -> e.contains("tomma intet")));

        LevelDef inWall = MiniLevel.def();
        inWall.player().x = 0.05;
        assertTrue(LevelValidator.check(inWall).errors().stream().anyMatch(e -> e.contains("startläget")));

        LevelDef twoPlayers = MiniLevel.def();
        twoPlayers.things.add(twoPlayers.player());
        assertFalse(LevelValidator.check(twoPlayers).ok());

        LevelDef badKey = MiniLevel.def();
        badKey.thing("key.chamber").opens = "finns inte";
        assertFalse(LevelValidator.check(badKey).ok());
    }

    @Test
    void theTestPlayerWinsTheMiniLevelAndTheRecordingReplaysExactly() {
        Harness h = new Harness(WorldFactory.build(MiniLevel.def()));
        MiniRun.play(h);
        assertTrue(h.world.won, "provbanan ska vara vunnen");
        String end = WorldSnapshot.take(h.world, 0).fingerprint();

        ReplayIO.Replay rec = ReplayIO.pack("mini", h.recorded);
        ReplayIO.Replay back = ReplayIO.parse(Json.write(rec));
        List<InputFrame> frames = ReplayIO.unpack(back);
        assertEquals(h.recorded, frames);
        Harness again = new Harness(WorldFactory.build(MiniLevel.def()));
        for (InputFrame f : frames) again.step(f);
        assertEquals(end, WorldSnapshot.take(again.world, 0).fingerprint(), "samma knappar ska ge samma spel");
    }

    @Test
    void savingAndLoadingMidGameChangesNothing(@TempDir Path dir) throws Exception {
        Harness full = new Harness(WorldFactory.build(MiniLevel.def()));
        MiniRun.play(full);
        List<InputFrame> frames = full.recorded;
        String expected = WorldSnapshot.take(full.world, 0).fingerprint();
        SaveIO io = new SaveIO(dir);
        for (int cut : new int[] { 1, frames.size() / 5, frames.size() / 2, frames.size() - 40 }) {
            Harness a = new Harness(WorldFactory.build(MiniLevel.def()));
            for (int i = 0; i < cut; i++) a.step(frames.get(i));
            io.save("1", WorldSnapshot.take(a.world, a.sim.previousInput().bits()));
            WorldSnapshot snap = io.load("1");
            World w = WorldFactory.build(MiniLevel.def());
            snap.applyTo(w);
            Harness b = new Harness(w);
            b.sim.setPreviousInput(new InputFrame(snap.inputBits));
            for (int i = cut; i < frames.size(); i++) b.step(frames.get(i));
            assertEquals(expected, WorldSnapshot.take(b.world, 0).fingerprint(), "avbrott vid steg " + cut);
        }
        assertTrue(io.exists("1"));
        assertFalse(io.exists("2"));
    }
}
