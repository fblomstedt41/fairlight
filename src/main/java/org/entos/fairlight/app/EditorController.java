package org.entos.fairlight.app;

import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.editor.EditorPanel;
import org.entos.fairlight.editor.EditorState;
import org.entos.fairlight.editor.EditorView;
import org.entos.fairlight.game.GameFlow;
import org.entos.fairlight.io.LevelIO;
import org.entos.fairlight.io.SaveIO;
import org.entos.fairlight.art.PixelArt;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** Connects the editor to the window: mouse, keys, side panel, files and play-testing. */
public final class EditorController implements MouseListener, MouseMotionListener, KeyListener {
    private final GameWindow window;
    private final GameFlow flow;
    private final Consumer<LevelDef> onSaved;
    private final EditorState ed = new EditorState(EditorState.emptyLevel("new"));
    private final EditorView view = new EditorView();
    private EditorPanel panel;
    private Path file;
    private boolean active;
    private boolean playtest;
    private ThingDef dragging;
    private int pressX, pressY;

    public EditorController(GameWindow window, GameFlow flow, Path file, Consumer<LevelDef> onSaved) {
        this.window = window;
        this.flow = flow;
        this.file = file;
        this.onSaved = onSaved;
        window.surface().addMouseListener(this);
        window.surface().addMouseMotionListener(this);
        window.surface().addKeyListener(this);
    }

    public boolean active() { return active; }

    EditorState state() { return ed; }

    EditorView view() { return view; }

    /** Keeps the editor in step with the game's mode. Called every step. */
    public void sync(LevelDef level) {
        GameFlow.Mode mode = flow.mode();
        if (mode == GameFlow.Mode.EDIT && !active) {
            synchronized (ed) {
                if (!playtest) ed.load(LevelIO.parse(LevelIO.write(level)));
                view.frame(ed);
            }
            playtest = false;
            active = true;
            if (panel == null) {
                panel = new EditorPanel(ed, new EditorPanel.Actions() {
                    @Override public void play() { EditorController.this.play(); }
                    @Override public void save() { EditorController.this.save(); }
                    @Override public void open() { EditorController.this.open(); }
                    @Override public void create() { EditorController.this.create(); }
                    @Override public void changed() {
                        synchronized (ed) {
                            view.frame(ed);
                        }
                    }
                });
            }
            window.dock(panel);
            SwingUtilities.invokeLater(panel::refresh);
        } else if (mode != GameFlow.Mode.EDIT && active) {
            active = false;
            if (!playtest) window.undock(panel);
        } else if (playtest && mode == GameFlow.Mode.TITLE) {
            // the play-test was ended from the menu: back to the editor
            flow.edit();
        } else if (!playtest && mode != GameFlow.Mode.EDIT && panel != null && panel.getParent() != null) {
            window.undock(panel);
        }
    }

    public void render(Graphics2D g, PixelArt painter) {
        synchronized (ed) {
            view.draw(g, GameWindow.WIDTH, GameWindow.HEIGHT, ed, painter);
        }
    }

    private void refresh() {
        if (panel != null) SwingUtilities.invokeLater(panel::refresh);
    }

    // ---- panel buttons ----------------------------------------------------

    private void play() {
        synchronized (ed) {
            if (!ed.playable()) {
                ed.status = "The level has errors that must be fixed before it can be play-tested";
                return;
            }
            playtest = true;
            flow.start(ed.playWorld());
        }
        window.surface().requestFocusInWindow();
    }

    private Path defaultFile() {
        String name = ed.def.name == null || ed.def.name.isBlank() ? "level" : ed.def.name.replaceAll("[^a-zA-Z0-9åäöÅÄÖ_-]", "_");
        return SaveIO.defaultDir().resolve("levels").resolve(name + ".json");
    }

    private void save() {
        synchronized (ed) {
            if (!ed.playable()) {
                ed.status = "The level has structural errors and is not saved. Fix the errors listed at the top";
                return;
            }
            try {
                if (file == null) file = defaultFile();
                LevelIO.save(ed.def, file);
                onSaved.accept(LevelIO.parse(LevelIO.write(ed.def)));
                ed.status = "Saved to " + file;
            } catch (IOException e) {
                ed.status = "Could not save: " + e.getMessage();
            }
        }
    }

    private void open() {
        Path dir = SaveIO.defaultDir().resolve("levels");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
            // the chooser opens anyway, in the home directory
        }
        JFileChooser chooser = new JFileChooser(dir.toFile());
        if (chooser.showOpenDialog(window.frame()) != JFileChooser.APPROVE_OPTION) return;
        synchronized (ed) {
            try {
                Path chosen = chooser.getSelectedFile().toPath();
                ed.load(LevelIO.load(chosen));
                file = chosen;
                view.frame(ed);
                ed.status = "Opened " + chosen;
            } catch (IOException | RuntimeException e) {
                ed.status = "Could not open: " + e.getMessage();
            }
        }
        refresh();
        window.surface().requestFocusInWindow();
    }

    private void create() {
        String name = JOptionPane.showInputDialog(window.frame(), "Name of the new level:", "new-level");
        if (name == null || name.isBlank()) return;
        synchronized (ed) {
            ed.load(EditorState.emptyLevel(name.trim()));
            file = null;
            view.frame(ed);
            ed.status = "New level: " + name.trim();
        }
        refresh();
        window.surface().requestFocusInWindow();
    }

    // ---- mouse ------------------------------------------------------------

    @Override
    public void mousePressed(MouseEvent e) {
        if (!active) return;
        window.surface().requestFocusInWindow();
        pressX = e.getX();
        pressY = e.getY();
        synchronized (ed) {
            double[] p = view.toWorld(ed, e.getX(), e.getY(), GameWindow.WIDTH, GameWindow.HEIGHT);
            switch (ed.tool) {
                case SELECT -> {
                    ThingDef t = view.pick(ed, e.getX(), e.getY(), GameWindow.WIDTH, GameWindow.HEIGHT);
                    if (t != null) {
                        ed.selected = t;
                        dragging = t;
                    } else {
                        OpeningDef o = ed.openingNear(p[0], p[1]);
                        LevelDef.TriggerDef trig = null;
                        for (LevelDef.TriggerDef x : ed.def.triggers) {
                            if (Math.abs(x.x - p[0]) < 0.5 && Math.abs(x.y - p[1]) < 0.5) trig = x;
                        }
                        ed.selected = trig != null ? trig : o != null ? o : ed.space();
                    }
                }
                case SPACE -> view.rubber = new double[] { Math.round(p[0]), Math.round(p[1]), Math.round(p[0]), Math.round(p[1]) };
                case STAIRS -> view.rubber = new double[] { p[0], p[1], p[0], p[1] };
                case OPENING -> {
                    OpeningDef o = ed.openingNear(p[0], p[1]);
                    if (o != null) ed.selected = o;
                    else ed.addOpening(p[0], p[1]);
                }
                case THING -> ed.placeThing(p[0], p[1]);
                case TRIGGER -> {
                    List<String> doors = ed.doorNames();
                    if (doors.isEmpty()) ed.status = "Place a door first; the mechanism needs something to control";
                    else ed.addTrigger(p[0], p[1], doors.get(doors.size() - 1));
                }
            }
        }
        refresh();
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (!active) return;
        synchronized (ed) {
            if (view.rubber != null) {
                double[] p = view.toWorld(ed, e.getX(), e.getY(), GameWindow.WIDTH, GameWindow.HEIGHT);
                boolean stairs = ed.tool == EditorState.Tool.STAIRS;
                view.rubber[2] = stairs ? p[0] : Math.round(p[0]);
                view.rubber[3] = stairs ? p[1] : Math.round(p[1]);
            }
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (!active) return;
        synchronized (ed) {
            double[] p = view.toWorld(ed, e.getX(), e.getY(), GameWindow.WIDTH, GameWindow.HEIGHT);
            if (view.rubber != null) {
                double[] r = view.rubber;
                view.rubber = null;
                if (ed.tool == EditorState.Tool.STAIRS) {
                    ed.addStairs(r[0], r[1], p[0], p[1]);
                } else if (ed.addSpace(r[0], r[1], r[2], r[3], ed.space() == null ? 0 : ed.space().floorZ) != null) {
                    view.frame(ed);
                }
            } else if (dragging != null && Math.hypot(e.getX() - pressX, e.getY() - pressY) > 6) {
                ed.moveThing(dragging, p[0], p[1]);
            }
            dragging = null;
        }
        refresh();
    }

    @Override public void mouseClicked(MouseEvent e) { }
    @Override public void mouseEntered(MouseEvent e) { }
    @Override public void mouseExited(MouseEvent e) { }
    @Override public void mouseMoved(MouseEvent e) { }

    // ---- keys -------------------------------------------------------------

    @Override
    public void keyPressed(KeyEvent e) {
        if (playtest && !active && e.getKeyCode() == KeyEvent.VK_F5) {
            flow.edit();
            return;
        }
        if (!active) return;
        boolean ctrl = e.isControlDown() || e.isMetaDown();
        synchronized (ed) {
            switch (e.getKeyCode()) {
                case KeyEvent.VK_DELETE, KeyEvent.VK_BACK_SPACE -> ed.deleteSelected();
                case KeyEvent.VK_Z -> {
                    if (ctrl) ed.undo();
                }
                case KeyEvent.VK_Y -> {
                    if (ctrl) ed.redo();
                }
                case KeyEvent.VK_PAGE_DOWN, KeyEvent.VK_PAGE_UP -> {
                    int n = ed.def.spaces.size(), i = ed.def.spaces.indexOf(ed.space());
                    i = (i + (e.getKeyCode() == KeyEvent.VK_PAGE_DOWN ? 1 : n - 1)) % n;
                    ed.spaceId = ed.def.spaces.get(i).id;
                    ed.selected = null;
                }
                default -> { }
            }
            view.frame(ed);
        }
        if (e.getKeyCode() == KeyEvent.VK_F5) play();
        if (ctrl && e.getKeyCode() == KeyEvent.VK_S) save();
        refresh();
    }

    @Override public void keyReleased(KeyEvent e) { }
    @Override public void keyTyped(KeyEvent e) { }
}
