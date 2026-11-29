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

/** Editorns sidopanel: verktyg, vad som sätts ut, och egenskaper för det som är markerat. */
public final class EditorPanel extends JPanel {
    /** Det panelen ber omvärlden om. */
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
        OPENINGS.put("Dörrhål", "DOORWAY");
        OPENINGS.put("Dörr", "DOOR");
        OPENINGS.put("Låst dörr", "LOCKED");
        OPENINGS.put("Gallerfönster", "WINDOW");
        OPENINGS.put("Öppen sida", "OPEN_SIDE");
        for (String f : new String[] { "flagstone", "plank", "cobble", "chapel", "earth", "grass", "dirt", "burnt", "ash" }) FLOORS.put(f, f);
    }

    public EditorPanel(EditorState ed, Actions actions) {
        this.ed = ed;
        this.actions = actions;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setPreferredSize(new Dimension(300, 720));

        add(title("Verktyg"));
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

        add(title("Utrymme att visa"));
        spaces.setFocusable(false);
        spaces.addActionListener(e -> {
            if (refreshing || spaces.getSelectedIndex() < 0) return;
            run(() -> {
                ed.spaceId = ed.def.spaces.get(spaces.getSelectedIndex()).id;
                ed.selected = ed.space();
            });
        });
        add(spaces);

        add(title("Nytt utrymme av typen"));
        add(combo(names(SpaceKind.values()), ed.spaceKind, v -> ed.spaceKind = v));
        add(title("Sak att sätta ut"));
        List<String> kinds = new ArrayList<>(List.of("player", "dragon"));
        kinds.addAll(Catalog.enemies().keySet().stream().filter(k -> !k.equals("dragon")).toList());
        kinds.addAll(Catalog.things().keySet());
        add(combo(kinds, ed.thingKind, v -> ed.thingKind = v));
        add(title("Öppning"));
        add(combo(new ArrayList<>(OPENINGS.keySet()), "Dörrhål", v -> ed.openingKind = OPENINGS.get(v)));
        add(title("Mekanism"));
        add(combo(List.of("PLATE", "BASKET"), ed.triggerType, v -> ed.triggerType = v));

        add(title("Markerat"));
        props.setLayout(new GridLayout(0, 2, 4, 3));
        JScrollPane scroll = new JScrollPane(props);
        scroll.setPreferredSize(new Dimension(280, 210));
        add(scroll);

        JPanel buttons = new JPanel(new GridLayout(0, 2, 4, 4));
        buttons.add(button("Ångra", () -> run(ed::undo)));
        buttons.add(button("Gör om", () -> run(ed::redo)));
        buttons.add(button("Ta bort", () -> run(ed::deleteSelected)));
        buttons.add(button("Gör till mål", () -> run(() -> {
            if (ed.selected instanceof ThingDef t && t.name != null) ed.setWin(t.name);
            else ed.status = "Markera en namngiven varelse först";
        })));
        buttons.add(button("Ny våning ovanpå", () -> run(ed::addFloorAbove)));
        buttons.add(button("Ta bort golvhål", () -> run(() -> {
            if (ed.space() != null && !ed.space().holes.isEmpty()) {
                ed.removeHole();
            } else {
                ed.status = "Det här utrymmet har inga hål i golvet";
            }
        })));
        buttons.add(button("Provspela (F5)", actions::play));
        buttons.add(button("Spara", actions::save));
        buttons.add(button("Öppna", actions::open));
        buttons.add(button("Ny karta", actions::create));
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

    /** Gör en ändring under editorns lås och uppdaterar sedan panelen. */
    private void run(Runnable r) {
        synchronized (ed) {
            r.run();
        }
        actions.changed();
        refresh();
    }

    /** Läser om panelen från editorns tillstånd. Anropas efter varje ändring. */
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

    private void rebuildProps() {
        props.removeAll();
        Object sel = ed.selected;
        if (sel instanceof ThingDef t) {
            JTextField name = new JTextField(t.name == null ? "" : t.name), label = new JTextField(t.label == null ? "" : t.label);
            JTextField text = new JTextField(t.text == null ? "" : t.text), opens = new JTextField(t.opens == null ? "" : t.opens);
            JTextField carried = new JTextField(t.carriedBy == null ? "" : t.carriedBy);
            JCheckBox turned = new JCheckBox("", t.turned);
            row("Slag", new JLabel(Catalog.label(t.kind)));
            row("Namn", name);
            row("Etikett", label);
            row("Text", text);
            row("Öppnar dörr", opens);
            row("Bärs av", carried);
            row("Vriden", turned);
            row("", button("Verkställ", () -> run(() -> ed.editThing(t, name.getText(), label.getText(), text.getText(),
                opens.getText(), carried.getText(), turned.isSelected()))));
        } else if (sel instanceof OpeningDef o) {
            row("Slag", new JLabel(o.kind));
            if (o.door != null) {
                JTextField name = new JTextField(o.door.name);
                JCheckBox locked = new JCheckBox("", o.door.locked), mech = new JCheckBox("", o.door.mechanical),
                    grille = new JCheckBox("", o.door.grille);
                JComboBox<String> bolt = new JComboBox<>(new String[] { "ingen", "låga sidan", "höga sidan" });
                bolt.setSelectedIndex(o.door.boltSide == 0 ? 0 : o.door.boltSide < 0 ? 1 : 2);
                row("Namn", name);
                row("Låst", locked);
                row("Mekanisk", mech);
                row("Galler", grille);
                row("Regel på", bolt);
                row("", button("Verkställ", () -> run(() -> ed.editDoor(o, name.getText(), locked.isSelected(), mech.isSelected(),
                    grille.isSelected(), bolt.getSelectedIndex() == 0 ? 0 : bolt.getSelectedIndex() == 1 ? -1 : 1))));
            }
        } else if (sel instanceof LevelDef.TriggerDef t) {
            JComboBox<String> door = new JComboBox<>(ed.doorNames().toArray(new String[0]));
            door.setSelectedItem(t.door);
            JTextField need = new JTextField(String.valueOf(t.needKg));
            row("Slag", new JLabel(t.type));
            row("Styr dörr", door);
            row("Vikt i kg", need);
            row("", button("Verkställ", () -> run(() -> ed.editTrigger(t, (String) door.getSelectedItem(), num(need, t.needKg)))));
        } else if (sel instanceof SpaceDef s) {
            JTextField name = new JTextField(s.name), floorZ = new JTextField(String.valueOf(s.floorZ)),
                height = new JTextField(String.valueOf(s.height));
            JComboBox<String> kind = new JComboBox<>(names(SpaceKind.values()).toArray(new String[0]));
            kind.setSelectedItem(s.kind);
            JComboBox<String> floor = new JComboBox<>(FLOORS.keySet().toArray(new String[0]));
            floor.setSelectedItem(s.floor);
            row("Utrymme", new JLabel(s.id));
            row("Namn", name);
            row("Typ", kind);
            row("Golv", floor);
            row("Golvhöjd", floorZ);
            row("Höjd", height);
            row("", button("Verkställ", () -> run(() -> ed.editSpace(s, name.getText(), (String) kind.getSelectedItem(),
                (String) floor.getSelectedItem(), num(floorZ, s.floorZ), num(height, s.height)))));
        } else {
            row("Inget markerat", new JLabel(""));
        }
    }
}
