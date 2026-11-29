package org.entos.fairlight.game;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.WorldFactory;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.save.WorldSnapshot;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;

import java.util.ArrayList;
import java.util.List;

/**
 * Spelets lägen: titel, spel, paus, inventory, läsning, förlust, seger och redigering.
 * Styrs enbart av knappar, så testerna kan gå igenom varje läge utan fönster.
 */
public final class GameFlow {
    public enum Mode { TITLE, PLAY, PAUSE, INVENTORY, READING, GAME_OVER, WON, EDIT }

    /** Det GameFlow behöver av omvärlden: kartan, sparade spel och ljudet. */
    public interface Host {
        LevelDef level();
        /** Sparade platser som finns, nyast först. */
        List<String> saves();
        WorldSnapshot load(String slot);
        void save(String slot, WorldSnapshot snapshot);
        void quit();
        boolean sound();
        void setSound(boolean on);
    }

    public record MenuItem(String label, Runnable action) { }

    public static final String AUTO = "auto";
    private static final int DEATH_DELAY = 90;

    private final Host host;
    private final Rules rules;
    private Mode mode = Mode.TITLE;
    private Session session;
    private InputFrame prev = InputFrame.NONE;
    /** Knapparna i det steg som pågår. Ett spel som startas eller återupptas ärver dem, så att
     *  knappen som valde i menyn inte också gör något i spelet. */
    private InputFrame current = InputFrame.NONE;
    private final List<MenuItem> menu = new ArrayList<>();
    private String menuTitle = "";
    private int menuIndex;
    private String reading = "";
    private String message = "";
    private int messageTicks;
    private int deathTimer = -1;
    private int journalScroll;
    private final List<GameEvent> events = new ArrayList<>();

    public GameFlow(Host host) { this(host, new Rules()); }

    public GameFlow(Host host, Rules rules) {
        this.host = host;
        this.rules = rules;
        titleMenu();
    }

    public Mode mode() { return mode; }
    public Session session() { return session; }
    public List<MenuItem> menu() { return menu; }
    public String menuTitle() { return menuTitle; }
    public int menuIndex() { return menuIndex; }
    public String reading() { return reading; }
    public String message() { return messageTicks > 0 ? message : ""; }
    public int journalScroll() { return journalScroll; }
    /** Händelserna från det senaste steget, för ljud och effekter. */
    public List<GameEvent> events() { return events; }

    // ---- menyer -----------------------------------------------------------

    private void setMenu(String title, List<MenuItem> items) {
        menuTitle = title;
        menu.clear();
        menu.addAll(items);
        menuIndex = 0;
    }

    private void titleMenu() {
        mode = Mode.TITLE;
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("Nytt spel", this::newGame));
        if (!host.saves().isEmpty()) items.add(new MenuItem("Fortsätt", this::continueMenu));
        items.add(new MenuItem(soundLabel(), this::toggleSound));
        items.add(new MenuItem("Redigera", () -> mode = Mode.EDIT));
        items.add(new MenuItem("Avsluta", host::quit));
        setMenu("ASKVINGE", items);
    }

    private String soundLabel() { return host.sound() ? "Ljud: på" : "Ljud: av"; }

    private void toggleSound() {
        host.setSound(!host.sound());
        int keep = menuIndex;
        if (mode == Mode.TITLE) titleMenu(); else pauseMenu();
        menuIndex = Math.min(keep, menu.size() - 1);
    }

    private static String slotLabel(String slot) {
        return AUTO.equals(slot) ? "Senaste automatiska" : "Plats " + slot;
    }

    private void continueMenu() {
        List<MenuItem> items = new ArrayList<>();
        for (String slot : host.saves()) items.add(new MenuItem(slotLabel(slot), () -> loadGame(slot)));
        items.add(new MenuItem("Tillbaka", this::titleMenu));
        setMenu("Fortsätt", items);
    }

    private void pauseMenu() {
        mode = Mode.PAUSE;
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("Fortsätt", this::resume));
        for (String slot : List.of("1", "2", "3")) {
            items.add(new MenuItem("Spara på plats " + slot, () -> {
                saveTo(slot);
                resume();
                say("Sparat på plats " + slot);
            }));
        }
        items.add(new MenuItem(soundLabel(), this::toggleSound));
        items.add(new MenuItem("Till menyn", this::titleMenu));
        setMenu("Paus", items);
    }

    private void gameOverMenu() {
        mode = Mode.GAME_OVER;
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("Försök igen", () -> {
            if (host.saves().contains(AUTO)) loadGame(AUTO); else newGame();
        }));
        items.add(new MenuItem("Till menyn", this::titleMenu));
        setMenu("Askan tog dig", items);
    }

    private void wonMenu() {
        mode = Mode.WON;
        setMenu("Askvinge är fallen", List.of(new MenuItem("Till menyn", this::titleMenu)));
    }

    // ---- spel -------------------------------------------------------------

    public void newGame() { start(WorldFactory.build(host.level(), rules)); }

    /** Startar ett spel från en färdig värld. Används av editorns provspelning och av tester. */
    public void start(World world) {
        session = new Session(world, rules);
        deathTimer = -1;
        mode = Mode.PLAY;
        session.sim.setPreviousInput(current);
    }

    /** Går till redigeringsläget, till exempel efter en provspelning. */
    public void edit() {
        mode = Mode.EDIT;
        session = null;
    }

    private void loadGame(String slot) {
        try {
            WorldSnapshot snap = host.load(slot);
            World world = WorldFactory.build(host.level(), rules);
            snap.applyTo(world);
            session = new Session(world, rules);
            deathTimer = -1;
            mode = world.won ? Mode.WON : Mode.PLAY;
            session.sim.setPreviousInput(current);
        } catch (RuntimeException e) {
            titleMenu();
            say("Det sparade spelet gick inte att läsa");
        }
    }

    private void saveTo(String slot) {
        if (session == null) return;
        host.save(slot, WorldSnapshot.take(session.world, session.sim.previousInput().bits()));
    }

    private void resume() {
        mode = Mode.PLAY;
        session.sim.setPreviousInput(current);
    }

    private void say(String text) {
        message = text;
        messageTicks = 150;
    }

    /** Ett steg om 1/60 sekund. */
    public void step(InputFrame in) {
        current = in;
        events.clear();
        if (messageTicks > 0) messageTicks--;
        switch (mode) {
            case TITLE, PAUSE, GAME_OVER, WON -> {
                if (mode == Mode.PAUSE && pressed(in, Button.PAUSE)) resume();
                else menuStep(in);
            }
            case PLAY -> play(in);
            case INVENTORY -> {
                if (pressed(in, Button.INVENTORY) || pressed(in, Button.PAUSE)) resume();
                else {
                    int n = session.world.inventory.slots.length;
                    if (pressed(in, Button.RIGHT)) session.world.inventory.selected = (session.world.inventory.selected + 1) % n;
                    if (pressed(in, Button.LEFT)) session.world.inventory.selected = (session.world.inventory.selected + n - 1) % n;
                    Button[] slots = { Button.SLOT1, Button.SLOT2, Button.SLOT3, Button.SLOT4, Button.SLOT5 };
                    for (int i = 0; i < slots.length && i < n; i++) if (pressed(in, slots[i])) session.world.inventory.selected = i;
                    int max = Math.max(0, session.world.inventory.journal.size() - 1);
                    if (pressed(in, Button.DOWN)) journalScroll = Math.min(max, journalScroll + 1);
                    if (pressed(in, Button.UP)) journalScroll = Math.max(0, journalScroll - 1);
                }
            }
            case READING -> {
                if (pressed(in, Button.CONFIRM) || pressed(in, Button.USE) || pressed(in, Button.PAUSE)
                    || pressed(in, Button.JUMP)) resume();
            }
            case EDIT -> {
                if (pressed(in, Button.PAUSE)) titleMenu();
            }
        }
        prev = in;
    }

    /**
     * Ett steg ur en inspelning. Spelet går vidare utan att stanna för rullar och utan att spara,
     * men seger och förlust visas som vanligt.
     */
    public void replayStep(InputFrame in) {
        events.clear();
        if (session == null || mode != Mode.PLAY) return;
        events.addAll(session.step(in).events());
        for (GameEvent e : events) {
            if (e instanceof GameEvent.Won) wonMenu();
            else if (e instanceof GameEvent.PlayerDied) deathTimer = DEATH_DELAY;
        }
        if (deathTimer > 0 && --deathTimer == 0) gameOverMenu();
    }

    private boolean pressed(InputFrame in, Button b) { return in.pressed(b, prev); }

    private void menuStep(InputFrame in) {
        if (menu.isEmpty()) return;
        if (pressed(in, Button.DOWN)) menuIndex = (menuIndex + 1) % menu.size();
        if (pressed(in, Button.UP)) menuIndex = (menuIndex + menu.size() - 1) % menu.size();
        if (pressed(in, Button.CONFIRM) || pressed(in, Button.USE) || pressed(in, Button.JUMP)) {
            menu.get(menuIndex).action().run();
        }
    }

    private void play(InputFrame in) {
        if (deathTimer < 0) {
            if (pressed(in, Button.PAUSE)) {
                pauseMenu();
                return;
            }
            if (pressed(in, Button.INVENTORY)) {
                mode = Mode.INVENTORY;
                journalScroll = Math.max(0, session.world.inventory.journal.size() - 1);
                return;
            }
        }
        events.addAll(session.step(deathTimer >= 0 ? InputFrame.NONE : in).events());
        int playerId = session.world.playerId;
        for (GameEvent e : events) {
            if (e instanceof GameEvent.ScrollRead r) {
                reading = r.text();
                mode = Mode.READING;
            } else if (e instanceof GameEvent.PickupRefused r) {
                say(capital(r.reason()));
            } else if (e instanceof GameEvent.DropRefused) {
                say("Här går den inte att ställa");
            } else if (e instanceof GameEvent.DoorLocked) {
                say("Den går inte att öppna");
            } else if (e instanceof GameEvent.DoorOpened d && "key".equals(d.how())) {
                say("Nyckeln passar. Dörren är öppen");
            } else if (e instanceof GameEvent.WellUsed w) {
                say(w.healed() > 0 ? "Vattnet ger kraften åter" : "Brunnen ger inte mer än så");
            } else if (e instanceof GameEvent.PlayerDied) {
                deathTimer = DEATH_DELAY;
            } else if (e instanceof GameEvent.Won) {
                wonMenu();
            } else if (e instanceof GameEvent.SpaceChanged s && s.body() == playerId && deathTimer < 0) {
                saveTo(AUTO);
            }
        }
        if (deathTimer > 0 && --deathTimer == 0) gameOverMenu();
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
