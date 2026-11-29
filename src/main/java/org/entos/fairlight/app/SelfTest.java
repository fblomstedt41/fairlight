package org.entos.fairlight.app;

import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelDef.SpaceDef;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.editor.EditorState;
import org.entos.fairlight.game.GameFlow;
import org.entos.fairlight.game.GameFlow.Mode;
import org.entos.fairlight.io.ReplayIO;
import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.Projection;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Provkör det riktiga programmet: öppnar fönstret, trycker tangenter och klickar med musen
 * genom samma lyssnare som en människa använder, går in i editorn och provspelar, och spelar
 * sedan hela genomspelningen i fönstret. Skärmbilder sparas och en rapport skrivs ut.
 * Sparade spel hamnar i en tillfällig mapp, så att spelarens egna inte rörs.
 */
final class SelfTest {
    private final Game game;
    private final Path out;
    private final List<String> lines = new ArrayList<>();
    private int failures;
    private Robot robot;
    private Boolean screenReadable;

    private SelfTest(Game game, Path out) {
        this.game = game;
        this.out = out;
    }

    static int run() {
        try {
            Path home = Files.createTempDirectory("askvinge-selftest");
            System.setProperty("askvinge.home", home.toString());
            Path out = Path.of("askvinge-selftest");
            Files.createDirectories(out);
            Game game = new Game(Main.baseLevel(), null, true);
            SelfTest t = new SelfTest(game, out);
            Thread script = new Thread(() -> {
                try {
                    t.script();
                } catch (Throwable e) {
                    t.fail("självtestet avbröts: " + e);
                    e.printStackTrace();
                } finally {
                    game.stop();
                }
            }, "självtest");
            script.setDaemon(true);
            script.start();
            game.run();
            script.join(5000);
            t.summary();
            game.close();
            try (var files = Files.walk(home)) {
                files.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
            }
            return t.failures == 0 ? 0 : 1;
        } catch (Exception e) {
            e.printStackTrace();
            return 1;
        }
    }

    // ---- rapport ----------------------------------------------------------

    private void ok(String text) {
        lines.add("OK    " + text);
        System.out.println("OK    " + text);
    }

    private void fail(String text) {
        failures++;
        lines.add("FEL   " + text);
        System.out.println("FEL   " + text);
    }

    private void note(String text) {
        lines.add("OBS   " + text);
        System.out.println("OBS   " + text);
    }

    private void check(boolean cond, String text) {
        if (cond) ok(text); else fail(text);
    }

    private void summary() {
        double secs = (System.nanoTime() - game.started) / 1e9;
        double fps = secs <= 0 ? 0 : game.frames / secs;
        int n = (int) Math.min(game.frames, game.frameMicros.length);
        int[] t = java.util.Arrays.copyOf(game.frameMicros, n);
        java.util.Arrays.sort(t);
        double median = n == 0 ? 0 : t[n / 2] / 1000.0, p95 = n == 0 ? 0 : t[(int) (n * 0.95)] / 1000.0;
        double max = n == 0 ? 0 : t[n - 1] / 1000.0;
        note(String.format("%d bildrutor på %.0f s: %.0f per sekund. Tid per bildruta: median %.1f ms, 95 %% under %.1f ms, längst %.0f ms",
            game.frames, secs, fps, median, p95, max));
        check(fps >= 50, String.format("spelet håller minst 50 bildrutor per sekund (%.0f)", fps));
        check(p95 < 16.7, String.format("95 %% av bildrutorna ritas inom en sextiondels sekund (%.1f ms)", p95));
        note(game.audioDevice() ? "ljudkortet öppnades" : "inget ljudkort hittades; spelet kör tyst");
        if (focusLost > 0) {
            note("fönstret tappade fokus under testet (" + focusLost + (focusLost == 1 ? " gång" : " gånger") + "), troligen för att ett annat program kom fram. "
                + "Skärmbilder från de stunderna kan visa något annat än spelet");
        }
        check(game.problems.count() == 0, "inga fel under körningen (" + game.problems.count() + ")");
        String verdict = failures == 0 ? "SJÄLVTESTET GICK IGENOM" : "SJÄLVTESTET HITTADE " + failures + " FEL";
        lines.add(verdict);
        System.out.println(verdict);
        try {
            Files.write(out.resolve("rapport.txt"), lines);
            System.out.println("Rapport och skärmbilder: " + out.toAbsolutePath());
        } catch (Exception e) {
            System.out.println("Kunde inte skriva rapporten: " + e.getMessage());
        }
    }

    // ---- hjälp ------------------------------------------------------------

    private boolean await(BooleanSupplier cond, long ms) throws InterruptedException {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            if (cond.getAsBoolean()) return true;
            Thread.sleep(15);
        }
        return cond.getAsBoolean();
    }

    private void ticks(int n) throws InterruptedException {
        long target = game.ticks + n;
        await(() -> game.ticks >= target, n * 50L + 2000);
    }

    private javax.swing.JComponent canvas() { return game.window.surface(); }

    /** Skickar en tangent till fönstrets lyssnare, som när en människa trycker. */
    private void key(int id, int code, int modifiers) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            KeyEvent e = new KeyEvent(canvas(), id, System.currentTimeMillis(), modifiers, code, KeyEvent.CHAR_UNDEFINED);
            for (KeyListener l : canvas().getKeyListeners()) {
                if (id == KeyEvent.KEY_PRESSED) l.keyPressed(e); else l.keyReleased(e);
            }
        });
    }

    private void tap(int code) throws Exception { tap(code, 0); }

    private void tap(int code, int modifiers) throws Exception {
        key(KeyEvent.KEY_PRESSED, code, modifiers);
        ticks(3);
        key(KeyEvent.KEY_RELEASED, code, modifiers);
        ticks(3);
    }

    /** Håller en tangent nere. Trycket upprepas som när ett riktigt tangentbord repeterar. */
    private void hold(int code, int n) throws Exception {
        key(KeyEvent.KEY_PRESSED, code, 0);
        for (int done = 0; done < n; done += 5) {
            ticks(Math.min(5, n - done));
            if (done + 5 < n) key(KeyEvent.KEY_PRESSED, code, 0);
        }
        key(KeyEvent.KEY_RELEASED, code, 0);
        ticks(2);
    }

    /** Ett musklick i fönstret, i bildpunkter på spelytan. */
    private void click(int x, int y) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            long now = System.currentTimeMillis();
            MouseEvent press = new MouseEvent(canvas(), MouseEvent.MOUSE_PRESSED, now, InputEvent.BUTTON1_DOWN_MASK, x, y, 1,
                false, MouseEvent.BUTTON1);
            MouseEvent release = new MouseEvent(canvas(), MouseEvent.MOUSE_RELEASED, now + 50, 0, x, y, 1, false,
                MouseEvent.BUTTON1);
            for (MouseListener l : canvas().getMouseListeners()) l.mousePressed(press);
            for (MouseListener l : canvas().getMouseListeners()) l.mouseReleased(release);
        });
        ticks(3);
    }

    private static AbstractButton findButton(Container c, String text) {
        for (Component k : c.getComponents()) {
            if (k instanceof AbstractButton b && text.equals(b.getText())) return b;
            if (k instanceof Container sub) {
                AbstractButton b = findButton(sub, text);
                if (b != null) return b;
            }
        }
        return null;
    }

    /** Sparar det fönstret visar just nu. Kräver att programmet får spela in skärmen. */
    private void shot(String name) throws Exception {
        ticks(4);
        if (robot == null) robot = new Robot();
        Rectangle[] r = new Rectangle[1];
        SwingUtilities.invokeAndWait(() -> r[0] = new Rectangle(canvas().getLocationOnScreen(), canvas().getSize()));
        BufferedImage img = robot.createScreenCapture(r[0]);
        ImageIO.write(img, "png", out.resolve(name + ".png").toFile());
        if (screenReadable == null) {
            // titelskärmens guldfärgade rubrik visar om bilden verkligen kommer från fönstret
            int gold = 0;
            for (int y = 0; y < img.getHeight(); y += 2) {
                for (int x = 0; x < img.getWidth(); x += 2) {
                    int p = img.getRGB(x, y), rr = p >> 16 & 255, gg = p >> 8 & 255, bb = p & 255;
                    if (Math.abs(rr - 232) < 20 && Math.abs(gg - 192) < 24 && Math.abs(bb - 80) < 30) gold++;
                }
            }
            screenReadable = gold > 200;
            if (screenReadable) ok("skärmbilden visar fönstrets innehåll");
            else note("skärmbilderna visar inte fönstrets innehåll; programmet saknar troligen behörighet att spela in "
                + "skärmen. Fönstret i sig prövas ändå");
        }
    }

    private Body player() { return game.flow.session().world.player(); }

    // ---- manuset ----------------------------------------------------------

    private volatile int focusLost;

    private void script() throws Exception {
        GameFlow flow = game.flow;
        canvas().addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) { focusLost++; }
        });
        check(await(() -> game.frames > 10, 15000), "fönstret öppnas och ritar");
        java.awt.Dimension[] size = new java.awt.Dimension[1];
        SwingUtilities.invokeAndWait(() -> size[0] = canvas().getSize());
        check(size[0].width == GameWindow.WIDTH && size[0].height == GameWindow.HEIGHT,
            "spelytan är " + GameWindow.WIDTH + " x " + GameWindow.HEIGHT + " bildpunkter (" + size[0].width + " x " + size[0].height + ")");
        check(flow.mode() == Mode.TITLE, "titelskärmen visas");
        shot("1-titel");

        // spela
        tap(KeyEvent.VK_ENTER);
        check(await(() -> flow.mode() == Mode.PLAY, 3000), "Enter startar ett nytt spel");
        double y0 = player().y;
        hold(KeyEvent.VK_UP, 45);
        check(y0 - player().y > 0.5, String.format("piltangenten flyttar figuren (%.2f rutor)", y0 - player().y));
        double x0 = player().x;
        hold(KeyEvent.VK_A, 20);
        check(x0 - player().x > 0.3, String.format("WASD flyttar figuren (%.2f rutor)", x0 - player().x));
        hold(KeyEvent.VK_D, 20);
        hold(KeyEvent.VK_W, 10);
        shot("2-spel");
        tap(KeyEvent.VK_E);
        check(flow.session().world.inventory.hasSword, "E plockar upp svärdet från stubben");
        tap(KeyEvent.VK_SPACE);
        check(await(() -> !player().grounded || player().z > 0.01, 500) || player().z > 0, "mellanslag hoppar");
        ticks(60);
        tap(KeyEvent.VK_J);
        check(game.problems.count() == 0, "J hugger utan fel");
        tap(KeyEvent.VK_I);
        check(flow.mode() == Mode.INVENTORY, "I öppnar inventory");
        shot("3-inventory");
        tap(KeyEvent.VK_I);
        check(flow.mode() == Mode.PLAY, "I stänger inventory");
        tap(KeyEvent.VK_ESCAPE);
        check(flow.mode() == Mode.PAUSE, "Esc pausar");
        shot("4-paus");
        for (int i = 0; i < 5; i++) tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_ENTER);
        check(await(() -> flow.mode() == Mode.TITLE, 2000), "pausmenyn går tillbaka till titeln");

        // editorn
        int edit = -1;
        for (int i = 0; i < flow.menu().size(); i++) if ("Redigera".equals(flow.menu().get(i).label())) edit = i;
        for (int i = 0; i < edit; i++) tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_ENTER);
        check(await(() -> flow.mode() == Mode.EDIT && game.editor.active(), 3000), "Redigera öppnar editorn");
        AbstractButton[] tool = new AbstractButton[1];
        await(() -> (tool[0] = findButton(game.window.frame().getContentPane(), "sätt ut sak")) != null, 3000);
        check(tool[0] != null, "editorns panel visas bredvid spelytan");
        shot("5-editor");
        EditorState ed = game.editor.state();
        int before;
        double tx, ty;
        synchronized (ed) {
            before = ed.def.things.size();
            SpaceDef s = ed.space();
            tx = s.minX + 2.0;
            ty = s.minY + 2.0;
        }
        if (tool[0] != null) {
            SwingUtilities.invokeAndWait(tool[0]::doClick);
            check(ed.tool == EditorState.Tool.THING, "panelens knapp byter verktyg");
            Camera cam = game.editor.view().camera;
            double scale = GameWindow.WIDTH / (double) Projection.VIEW_W * cam.zoom;
            double z = ed.space().floorZ;
            int px = (int) Math.round((Projection.sx(tx, ty) - cam.cx) * scale + GameWindow.WIDTH / 2.0);
            int py = (int) Math.round((Projection.sy(tx, ty, z) - cam.cy) * scale + GameWindow.HEIGHT / 2.0);
            click(px, py);
            LevelDef.ThingDef placed;
            synchronized (ed) {
                placed = ed.def.things.size() == before + 1 ? ed.def.things.get(ed.def.things.size() - 1) : null;
            }
            check(placed != null && Math.abs(placed.x - tx) < 0.3 && Math.abs(placed.y - ty) < 0.3,
                "ett musklick sätter ut en sak där pekaren är" + (placed == null ? "" : String.format(" (%.2f, %.2f)", placed.x, placed.y)));
            shot("6-editor-sak");
            tap(KeyEvent.VK_F5);
            check(await(() -> flow.mode() == Mode.PLAY, 3000), "F5 provspelar kartan");
            check(flow.session() != null && flow.session().world.bodies.values().stream()
                .anyMatch(b -> "crate".equals(b.kind) && Math.abs(b.x - tx) < 0.3), "provspelet innehåller den nya saken");
            shot("7-provspel");
            tap(KeyEvent.VK_F5);
            check(await(() -> flow.mode() == Mode.EDIT && game.editor.active(), 3000), "F5 går tillbaka till editorn");
            tap(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK);
            synchronized (ed) {
                check(ed.def.things.size() == before, "Cmd+Z ångrar");
            }
        }
        tap(KeyEvent.VK_ESCAPE);
        check(await(() -> flow.mode() == Mode.TITLE, 3000), "Esc lämnar editorn");
        ticks(10);
        check(findButton(game.window.frame().getContentPane(), "sätt ut sak") == null, "panelen försvinner med editorn");

        // hela spelet i fönstret, åtta steg per bildruta
        ReplayIO.Replay r = ReplayIO.loadDemo();
        check(r != null, "genomspelningen följer med programmet");
        if (r == null) return;
        game.playReplay(ReplayIO.unpack(r), 8);
        check(await(() -> flow.mode() == Mode.PLAY, 3000), "genomspelningen startar");
        List<String> seen = new ArrayList<>();
        long end = System.currentTimeMillis() + 120_000;
        int n = 0;
        while (System.currentTimeMillis() < end && flow.mode() == Mode.PLAY) {
            String space = flow.session().world.player().spaceId;
            if (space != null && !seen.contains(space)) {
                seen.add(space);
                if (List.of("F2", "G", "C", "K", "CL", "CH", "H", "W1", "W2", "WW", "E0", "FD").contains(space)) {
                    shot(String.format("8-%02d-%s", ++n, space));
                }
            }
            Thread.sleep(20);
        }
        check(flow.mode() == Mode.WON, "genomspelningen slutar på segerskärmen");
        check(seen.size() >= 18, "genomspelningen passerade " + seen.size() + " utrymmen: " + String.join(" ", seen));
        shot("9-seger");
        tap(KeyEvent.VK_ENTER);
        check(await(() -> flow.mode() == Mode.TITLE, 3000), "segerskärmen går tillbaka till menyn");
    }
}
