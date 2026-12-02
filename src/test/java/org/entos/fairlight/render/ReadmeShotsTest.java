package org.entos.fairlight.render;

import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.level.BaseLevel;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.editor.EditorState;
import org.entos.fairlight.editor.EditorView;
import org.entos.fairlight.game.GameFlow;
import org.entos.fairlight.io.ReplayIO;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Writes the screenshots shown in the README to docs/images. The game pictures come from the shipped playthrough,
 * played back and drawn the way the window draws it, interface included; the evening and night pictures are drawn
 * with the clock fixed, since the playthrough is over before dusk. Runs only with -Dshots.update=true, so the
 * committed images change only when someone asks for it.
 */
class ReadmeShotsTest {
    private static final Path DIR = Path.of("docs/images");
    private static final Path REPLAY = Path.of("src/main/resources/replays/playthrough.json");

    /** A moment in the playthrough: the first tick the condition holds, plus a few ticks for the motion to show. */
    private record Moment(String file, Predicate<GameFlow> when, int after) { }

    private static Body dragon(World w) {
        for (Body b : w.bodies.values()) if ("dragon".equals(b.kind)) return b;
        return null;
    }

    private static Predicate<GameFlow> dragonIn(Brain.State s) {
        return f -> {
            Body d = dragon(f.session().world);
            return d != null && d.brain != null && d.brain.state == s;
        };
    }

    private static Predicate<GameFlow> playerHits(String kind, String space) {
        return f -> {
            World w = f.session().world;
            if (space != null && !space.equals(w.player().spaceId)) return false;
            for (GameEvent e : f.events()) {
                if (e instanceof GameEvent.Hit h && h.attacker() == w.player().id && kind.equals(h.targetKind())) return true;
            }
            return false;
        };
    }

    private static int carried(World w) {
        int n = 0;
        for (int s : w.inventory.slots) if (s >= 0) n++;
        return n;
    }

    @Test
    void theReadmeScreenshots() throws IOException {
        assumeTrue(Boolean.getBoolean("shots.update"), "run with -Dshots.update=true to rewrite docs/images");
        Files.createDirectories(DIR);
        List<InputFrame> frames = ReplayIO.unpack(ReplayIO.load(REPLAY));

        GameFlow flow = new GameFlow(new ScreensTest.MemoryHost(BaseLevel.def()));
        flow.newGame();

        List<Moment> moments = List.of(
            new Moment("glade", f -> f.session().world.tick >= 90, 0),
            new Moment("courtyard-fight", playerHits("guard", "C"), 3),
            new Moment("dragon-breath", dragonIn(Brain.State.FIRE), 45),
            new Moment("dragon-head", playerHits("dragon", null), 2),
            new Moment("dragon-strafe", dragonIn(Brain.State.STRAFE), 22));
        Map<String, Long> due = new LinkedHashMap<>();
        long mostCarriedAt = 0;
        int mostCarried = -1;
        for (InputFrame in : frames) {
            flow.replayStep(in);
            if (flow.mode() == GameFlow.Mode.WON) break;
            World w = flow.session().world;
            for (Moment m : moments) {
                if (!due.containsKey(m.file()) && m.when().test(flow)) due.put(m.file(), w.tick + m.after());
            }
            for (var e : due.entrySet()) {
                if (e.getValue() == w.tick) write(ScreensTest.screen(flow), e.getKey());
            }
            if (carried(w) > mostCarried) {
                mostCarried = carried(w);
                mostCarriedAt = w.tick;
            }
        }
        assertEquals(GameFlow.Mode.WON, flow.mode(), "the playthrough should still win");
        assertEquals(moments.size(), due.size(), "every moment was reached: " + due.keySet());
        write(ScreensTest.screen(flow), "victory");

        // the inventory, at the moment Tyra carries the most
        GameFlow again = new GameFlow(new ScreensTest.MemoryHost(BaseLevel.def()));
        again.newGame();
        for (InputFrame in : frames) {
            again.replayStep(in);
            if (again.session().world.tick >= mostCarriedAt) break;
        }
        again.step(InputFrame.of(Button.INVENTORY));
        again.step(InputFrame.NONE);
        assertEquals(GameFlow.Mode.INVENTORY, again.mode());
        write(ScreensTest.screen(again), "inventory");

        // evening and night, which the playthrough does not reach
        write(GalleryTest.space("C", 19, false), "courtyard-dusk");
        write(GalleryTest.space("CL", 1, false), "cellar-night");
        write(GalleryTest.space("F2", 6, true), "forest-rain");

        // the level editor, on the courtyard
        EditorState ed = new EditorState(BaseLevel.def());
        ed.spaceId = "C";
        EditorView view = new EditorView();
        view.frame(ed);
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        view.draw(g, 1280, 720, ed, new PixelArt());
        g.dispose();
        write(img, "editor");

        assertTrue(Files.size(DIR.resolve("dragon-strafe.png")) > 50_000);
    }

    private static void write(BufferedImage img, String name) throws IOException {
        ImageIO.write(img, "png", DIR.resolve(name + ".png").toFile());
    }
}
