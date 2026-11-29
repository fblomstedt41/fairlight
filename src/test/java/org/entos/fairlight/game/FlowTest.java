package org.entos.fairlight.game;

import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.MiniLevel;
import org.entos.fairlight.core.save.WorldSnapshot;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.game.GameFlow.Mode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Spelets lägen mot varje knapp. */
class FlowTest {
    static final class FakeHost implements GameFlow.Host {
        final Map<String, WorldSnapshot> saved = new LinkedHashMap<>();
        boolean quit, sound = true;

        @Override public LevelDef level() { return MiniLevel.def(); }
        @Override public List<String> saves() { return new ArrayList<>(saved.keySet()); }
        @Override public WorldSnapshot load(String slot) { return saved.get(slot); }
        @Override public void save(String slot, WorldSnapshot s) { saved.put(slot, s); }
        @Override public void quit() { quit = true; }
        @Override public boolean sound() { return sound; }
        @Override public void setSound(boolean on) { sound = on; }
    }

    private static void tap(GameFlow f, Button... b) {
        f.step(InputFrame.of(b));
        f.step(InputFrame.NONE);
    }

    private static void hold(GameFlow f, int ticks, Button... b) {
        for (int i = 0; i < ticks; i++) f.step(InputFrame.of(b));
        f.step(InputFrame.NONE);
    }

    private static List<String> labels(GameFlow f) { return f.menu().stream().map(GameFlow.MenuItem::label).toList(); }

    @Test
    void titleMenuStartsAndQuits() {
        FakeHost host = new FakeHost();
        GameFlow f = new GameFlow(host);
        assertEquals(Mode.TITLE, f.mode());
        assertEquals(List.of("Nytt spel", "Ljud: på", "Redigera", "Avsluta"), labels(f));
        tap(f, Button.DOWN);
        tap(f, Button.CONFIRM);
        assertFalse(host.sound);
        assertEquals("Ljud: av", labels(f).get(1));
        tap(f, Button.UP);
        tap(f, Button.UP);
        assertEquals(3, f.menuIndex(), "menyn går runt");
        tap(f, Button.CONFIRM);
        assertTrue(host.quit);
        tap(f, Button.DOWN);
        tap(f, Button.CONFIRM);
        assertEquals(Mode.PLAY, f.mode());
        assertNotNull(f.session());
    }

    @Test
    void theKeyThatConfirmsTheMenuDoesNotActInTheGame() {
        GameFlow f = new GameFlow(new FakeHost());
        f.step(InputFrame.of(Button.JUMP));
        assertEquals(Mode.PLAY, f.mode());
        for (int i = 0; i < 20; i++) f.step(InputFrame.of(Button.JUMP));
        assertEquals(0, f.session().world.player().z, 1e-9, "hoppknappen hölls redan nere");
    }

    @Test
    void pauseInventoryAndBack() {
        GameFlow f = new GameFlow(new FakeHost());
        tap(f, Button.CONFIRM);
        long t = f.session().world.tick;
        tap(f, Button.PAUSE);
        assertEquals(Mode.PAUSE, f.mode());
        hold(f, 30, Button.RIGHT);
        assertEquals(t, f.session().world.tick, "spelet står still i pausen");
        tap(f, Button.PAUSE);
        assertEquals(Mode.PLAY, f.mode());
        tap(f, Button.INVENTORY);
        assertEquals(Mode.INVENTORY, f.mode());
        tap(f, Button.RIGHT);
        assertEquals(1, f.session().world.inventory.selected);
        tap(f, Button.SLOT4);
        assertEquals(3, f.session().world.inventory.selected);
        tap(f, Button.INVENTORY);
        assertEquals(Mode.PLAY, f.mode());
        tap(f, Button.PAUSE);
        assertEquals(List.of("Fortsätt", "Spara på plats 1", "Spara på plats 2", "Spara på plats 3", "Ljud: på", "Till menyn"), labels(f));
        for (int i = 0; i < 5; i++) tap(f, Button.DOWN);
        tap(f, Button.CONFIRM);
        assertEquals(Mode.TITLE, f.mode());
    }

    @Test
    void savingAndContinuing() {
        FakeHost host = new FakeHost();
        GameFlow f = new GameFlow(host);
        tap(f, Button.CONFIRM);
        hold(f, 30, Button.RIGHT);
        double x = f.session().world.player().x;
        tap(f, Button.PAUSE);
        tap(f, Button.DOWN);
        tap(f, Button.DOWN);
        tap(f, Button.CONFIRM);
        assertTrue(host.saved.containsKey("2"));
        assertEquals(Mode.PLAY, f.mode());
        assertEquals("Sparat på plats 2", f.message());
        hold(f, 60, Button.RIGHT);
        tap(f, Button.PAUSE);
        for (int i = 0; i < 5; i++) tap(f, Button.DOWN);
        tap(f, Button.CONFIRM);
        assertEquals(List.of("Nytt spel", "Fortsätt", "Ljud: på", "Redigera", "Avsluta"), labels(f));
        tap(f, Button.DOWN);
        tap(f, Button.CONFIRM);
        assertEquals(List.of("Plats 2", "Tillbaka"), labels(f));
        tap(f, Button.CONFIRM);
        assertEquals(Mode.PLAY, f.mode());
        assertEquals(x, f.session().world.player().x, 1e-9, "läget från sparningen");
    }

    @Test
    void readingAScrollPausesTheGameUntilDismissed() {
        GameFlow f = new GameFlow(new FakeHost());
        tap(f, Button.CONFIRM);
        hold(f, 75, Button.RIGHT);
        tap(f, Button.USE);
        assertEquals(Mode.READING, f.mode());
        assertTrue(f.reading().startsWith("Gallret står öppet"));
        long t = f.session().world.tick;
        hold(f, 20, Button.LEFT);
        assertEquals(t, f.session().world.tick);
        tap(f, Button.USE);
        assertEquals(Mode.PLAY, f.mode());
        assertEquals(1, f.session().world.inventory.journal.size());
    }

    @Test
    void deathLeadsToGameOverAndRetry() {
        GameFlow f = new GameFlow(new FakeHost());
        tap(f, Button.CONFIRM);
        f.session().world.player().actor.health = 1;
        f.session().world.player().z = 3;
        f.session().world.player().airPeakZ = 3;
        f.session().world.player().grounded = false;
        hold(f, 200);
        assertEquals(Mode.GAME_OVER, f.mode());
        assertEquals("Askan tog dig", f.menuTitle());
        tap(f, Button.CONFIRM);
        assertEquals(Mode.PLAY, f.mode());
        assertEquals(20, f.session().world.player().actor.health);
    }

    @Test
    void editModeReturnsToTitle() {
        GameFlow f = new GameFlow(new FakeHost());
        tap(f, Button.DOWN);
        tap(f, Button.DOWN);
        tap(f, Button.CONFIRM);
        assertEquals(Mode.EDIT, f.mode());
        tap(f, Button.PAUSE);
        assertEquals(Mode.TITLE, f.mode());
    }
}
