package org.entos.fairlight.editor;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.SpaceDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.core.model.SpaceKind;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The editor's side panel: tools, what gets placed, and properties of what is selected. */
public final class EditorPanel extends JPanel {
    /** What the panel asks of the outside. */
    public interface Actions {
        void play();
        void save();
        void open();
        void create();
        void changed();
    }

    private final EditorState ed;
    private final Actions actions;
    private final JPanel props = new JPanel();
    private final JComboBox<String> spaces = new JComboBox<>();
    private boolean refreshing;
    private Object shown;
    private static final Map<String, String> OPENINGS = new LinkedHashMap<>();
    private static final Map<String, String> FLOORS = new LinkedHashMap<>();

    static {
        OPENINGS.put("Doorway", "DOORWAY");
        OPENINGS.put("Door", "DOOR");
        OPENINGS.put("Locked door", "LOCKED");
        OPENINGS.put("Barred window", "WINDOW");
        OPENINGS.put("Open side", "OPEN_SIDE");
        for (String f : new String[] { "flagstone", "plank", "cobble", "chapel", "earth", "grass", "dirt", "burnt", "ash" }) FLOORS.put(f, f);
    }

    public EditorPanel(EditorState ed, Actions actions) {
        this.ed = ed;
        this.actions = actions;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setPreferredSize(new Dimension(300, 720));

        add(title("Tool"));
        JPanel tools = new JPanel(new GridLayout(0, 1, 2, 2));
        ButtonGroup group = new ButtonGroup();
        for (EditorState.Tool t : EditorState.Tool.values()) {
            JToggleButton b = new JToggleButton(EditorView.toolName(t), t == ed.tool);
            b.setFocusable(false);
            b.addActionListener(e -> run(() -> ed.tool = t));
            group.add(b);
            tools.add(b);
        }
        add(tools);

        add(title("Space shown"));
        spaces.setFocusable(false);
        spaces.addActionListener(e -> {
            if (refreshing || spaces.getSelectedIndex() < 0) return;
            run(() -> {
                ed.spaceId = ed.def.spaces.get(spaces.getSelectedIndex()).id;
                ed.selected = ed.space();
            });
        });
        add(spaces);

        add(title("New space of kind"));
        add(combo(names(SpaceKind.values()), ed.spaceKind, v -> ed.spaceKind = v));
        add(title("Thing to place"));
        List<String> kinds = new ArrayList<>(List.of("player", "dragon"));
        kinds.addAll(Catalog.enemies().keySet().stream().filter(k -> !k.equals("dragon")).toList());
        kinds.addAll(Catalog.things().keySet());
        add(combo(kinds, ed.thingKind, v -> ed.thingKind = v));
        add(title("Opening"));
        add(combo(new ArrayList<>(OPENINGS.keySet()), "Doorway", v -> ed.openingKind = OPENINGS.get(v)));
        add(title("Mechanism"));
        add(combo(List.of("PLATE", "BASKET"), ed.triggerType, v -> ed.triggerType = v));

        add(title("Time of day shown"));
        javax.swing.JSlider hour = new javax.swing.JSlider(0, 24, 13);
        hour.setMajorTickSpacing(6);
        hour.setPaintTicks(true);
        hour.setPaintLabels(true);
        hour.setFocusable(false);
        hour.setAlignmentX(LEFT_ALIGNMENT);
        hour.addChangeListener(e -> run(() -> ed.previewHour = hour.getValue()));
        add(hour);
        add(button("Clock and weather...", this::dayDialog));

        add(title("Selected"));
        props.setLayout(new GridLayout(0, 2, 4, 3));
        JScrollPane scroll = new JScrollPane(props);
        scroll.setPreferredSize(new Dimension(280, 210));
        add(scroll);

        JPanel buttons = new JPanel(new GridLayout(0, 2, 4, 4));
        buttons.add(button("Undo", () -> run(ed::undo)));
        buttons.add(button("Redo", () -> run(ed::redo)));
        buttons.add(button("Delete", () -> run(ed::deleteSelected)));
        buttons.add(button("Make goal", () -> run(() -> {
            if (ed.selected instanceof ThingDef t && t.name != null) ed.setWin(t.name);
            else ed.status = "Select a named creature first";
        })));
        buttons.add(button("New floor above", () -> run(ed::addFloorAbove)));
        buttons.add(button("Remove floor hole", () -> run(() -> {
            if (ed.space() != null && !ed.space().holes.isEmpty()) {
                ed.removeHole();
            } else {
                ed.status = "This space has no holes in its floor";
            }
        })));
        buttons.add(button("Play-test (F5)", actions::play));
        buttons.add(button("Save", actions::save));
        buttons.add(button("Open", actions::open));
        buttons.add(button("New level", actions::create));
        add(Box.createVerticalStrut(6));
        add(buttons);
        refresh();
    }

    private static List<String> names(Enum<?>[] values) {
        List<String> out = new ArrayList<>();
        for (Enum<?> v : values) out.add(v.name());
        return out;
    }

    private static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(6, 0, 2, 0));
        return l;
    }

    private JButton button(String text, Runnable r) {
        JButton b = new JButton(text);
        b.setFocusable(false);
        b.addActionListener(e -> r.run());
        return b;
    }

    private JComboBox<String> combo(List<String> items, String selected, java.util.function.Consumer<String> set) {
        JComboBox<String> c = new JComboBox<>(items.toArray(new String[0]));
        c.setSelectedItem(selected);
        c.setFocusable(false);
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.addActionListener(e -> run(() -> set.accept((String) c.getSelectedItem())));
        return c;
    }

    /** Makes a change under the editor's lock and then updates the panel. */
    private void run(Runnable r) {
        synchronized (ed) {
            r.run();
        }
        actions.changed();
        refresh();
    }

    /** Reloads the panel from the editor's state. Called after every change. */
    public void refresh() {
        refreshing = true;
        synchronized (ed) {
            spaces.removeAllItems();
            int index = -1;
            for (int i = 0; i < ed.def.spaces.size(); i++) {
                SpaceDef s = ed.def.spaces.get(i);
                spaces.addItem(s.id + "  " + s.name);
                if (s.id.equals(ed.spaceId)) index = i;
            }
            spaces.setSelectedIndex(index);
            if (shown != ed.selected) {
                shown = ed.selected;
                rebuildProps();
            }
        }
        refreshing = false;
        revalidate();
        repaint();
    }

    private void row(String label, JComponent c) {
        props.add(new JLabel(label));
        props.add(c);
    }

    private static double num(JTextField f, double fallback) {
        try {
            return Double.parseDouble(f.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** A small dialog for the map's clock and weather. */
    private void dayDialog() {
        LevelDef.DayDef day = ed.def.day;
        LevelDef.WeatherDef wx = ed.def.weather;
        JTextField start = new JTextField(String.valueOf(day.startHour)), minutes = new JTextField(String.valueOf(day.realMinutesPerDay));
        JTextField fixed = new JTextField(day.fixedHour == null ? "" : String.valueOf(day.fixedHour));
        JTextField rain = new JTextField(String.valueOf(wx.rain)), cloud = new JTextField(String.valueOf(wx.cloud));
        JPanel p = new JPanel(new GridLayout(0, 2, 4, 4));
        p.add(new JLabel("Start hour (0-24)"));
        p.add(start);
        p.add(new JLabel("Real minutes per day"));
        p.add(minutes);
        p.add(new JLabel("Fixed hour (empty = clock runs)"));
        p.add(fixed);
        p.add(new JLabel("Share of rain (0-1)"));
        p.add(rain);
        p.add(new JLabel("Share of clouds (0-1)"));
        p.add(cloud);
        int ok = javax.swing.JOptionPane.showConfirmDialog(this, p, "Clock and weather", javax.swing.JOptionPane.OK_CANCEL_OPTION);
        if (ok != javax.swing.JOptionPane.OK_OPTION) return;
        Double fx = fixed.getText().isBlank() ? null : num(fixed, 12);
        run(() -> ed.editDayAndWeather(num(start, day.startHour), num(minutes, day.realMinutesPerDay), fx, num(rain, wx.rain),
            num(cloud, wx.cloud)));
    }

    private void rebuildProps() {
        props.removeAll();
        Object sel = ed.selected;
        if (sel instanceof ThingDef t) {
            JTextField name = new JTextField(t.name == null ? "" : t.name), label = new JTextField(t.label == null ? "" : t.label);
            JTextField text = new JTextField(t.text == null ? "" : t.text), opens = new JTextField(t.opens == null ? "" : t.opens);
            JTextField carried = new JTextField(t.carriedBy == null ? "" : t.carriedBy);
            JCheckBox turned = new JCheckBox("", t.turned);
            row("Kind", new JLabel(Catalog.label(t.kind)));
            row("Name", name);
            row("Label", label);
            row("Text", text);
            row("Opens door", opens);
            row("Carried by", carried);
            row("Turned", turned);
            row("", button("Apply", () -> run(() -> ed.editThing(t, name.getText(), label.getText(), text.getText(),
                opens.getText(), carried.getText(), turned.isSelected()))));
        } else if (sel instanceof OpeningDef o) {
            row("Kind", new JLabel(o.kind));
            if (o.door != null) {
                JTextField name = new JTextField(o.door.name);
                JCheckBox locked = new JCheckBox("", o.door.locked), mech = new JCheckBox("", o.door.mechanical),
                    grille = new JCheckBox("", o.door.grille);
                JComboBox<String> bolt = new JComboBox<>(new String[] { "none", "low side", "high side" });
                bolt.setSelectedIndex(o.door.boltSide == 0 ? 0 : o.door.boltSide < 0 ? 1 : 2);
                row("Name", name);
                row("Locked", locked);
                row("Mechanical", mech);
                row("Grille", grille);
                row("Bolt on", bolt);
                row("", button("Apply", () -> run(() -> ed.editDoor(o, name.getText(), locked.isSelected(), mech.isSelected(),
                    grille.isSelected(), bolt.getSelectedIndex() == 0 ? 0 : bolt.getSelectedIndex() == 1 ? -1 : 1))));
            }
        } else if (sel instanceof LevelDef.TriggerDef t) {
            JComboBox<String> door = new JComboBox<>(ed.doorNames().toArray(new String[0]));
            door.setSelectedItem(t.door);
            JTextField need = new JTextField(String.valueOf(t.needKg));
            row("Kind", new JLabel(t.type));
            row("Controls door", door);
            row("Weight in kg", need);
            row("", button("Apply", () -> run(() -> ed.editTrigger(t, (String) door.getSelectedItem(), num(need, t.needKg)))));
        } else if (sel instanceof SpaceDef s) {
            JTextField name = new JTextField(s.name), floorZ = new JTextField(String.valueOf(s.floorZ)),
                height = new JTextField(String.valueOf(s.height));
            JComboBox<String> kind = new JComboBox<>(names(SpaceKind.values()).toArray(new String[0]));
            kind.setSelectedItem(s.kind);
            JComboBox<String> floor = new JComboBox<>(FLOORS.keySet().toArray(new String[0]));
            floor.setSelectedItem(s.floor);
            row("Space", new JLabel(s.id));
            row("Name", name);
            row("Type", kind);
            row("Floor", floor);
            row("Floor height", floorZ);
            row("Height", height);
            JComboBox<String> amb = new JComboBox<>(new String[] { "none", "mist", "ash", "embers", "dust" });
            amb.setSelectedItem(s.ambience == null ? "none" : s.ambience);
            amb.addActionListener(e -> run(() -> ed.setAmbience(s, (String) amb.getSelectedItem())));
            row("Atmosphere", amb);
            row("", button("Apply", () -> run(() -> ed.editSpace(s, name.getText(), (String) kind.getSelectedItem(),
                (String) floor.getSelectedItem(), num(floorZ, s.floorZ), num(height, s.height)))));
        } else {
            row("Nothing selected", new JLabel(""));
        }
    }
}
