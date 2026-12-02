package org.entos.fairlight.editor;

import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.SpaceDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The editor's side panel: every button, list and field is tried by clicking and typing in it. */
class EditorPanelTest {
    private int played, saved, changed;

    private EditorPanel panel(EditorState ed) {
        return new EditorPanel(ed, new EditorPanel.Actions() {
            @Override public void play() { played++; }
            @Override public void save() { saved++; }
            @Override public void open() { }
            @Override public void create() { }
            @Override public void changed() { changed++; }
        });
    }

    private static <T extends Component> List<T> all(Container c, Class<T> type) {
        List<T> out = new ArrayList<>();
        for (Component k : c.getComponents()) {
            if (type.isInstance(k)) out.add(type.cast(k));
            if (k instanceof Container sub) out.addAll(all(sub, type));
        }
        return out;
    }

    private static AbstractButton button(Container c, String text) {
        return all(c, AbstractButton.class).stream().filter(b -> text.equals(b.getText())).findFirst()
            .orElseThrow(() -> new AssertionError("no button is called " + text));
    }

    private static JTextField field(Container c, String text) {
        return all(c, JTextField.class).stream().filter(f -> text.equals(f.getText())).findFirst()
            .orElseThrow(() -> new AssertionError("no field contains " + text));
    }

    @SuppressWarnings("unchecked")
    private static JComboBox<String> combo(Container c, String item) {
        for (JComboBox<?> b : all(c, JComboBox.class)) {
            for (int i = 0; i < b.getItemCount(); i++) if (item.equals(b.getItemAt(i))) return (JComboBox<String>) b;
        }
        throw new AssertionError("no list contains " + item);
    }

    private static void select(EditorState ed, EditorPanel p, Object what) {
        ed.selected = what;
        p.refresh();
    }

    @Test
    void toolsListsAndButtons() {
        EditorState ed = EditorStateTest.buildMini();
        EditorPanel p = panel(ed);
        for (EditorState.Tool t : EditorState.Tool.values()) {
            button(p, EditorView.toolName(t)).doClick();
            assertEquals(t, ed.tool);
        }
        combo(p, "FOREST").setSelectedItem("FOREST");
        assertEquals("FOREST", ed.spaceKind);
        combo(p, "stoneblock").setSelectedItem("stoneblock");
        assertEquals("stoneblock", ed.thingKind);
        combo(p, "Barred window").setSelectedItem("Barred window");
        assertEquals("WINDOW", ed.openingKind);
        combo(p, "BASKET").setSelectedItem("BASKET");
        assertEquals("BASKET", ed.triggerType);

        String second = ed.def.spaces.get(1).id;
        JComboBox<String> spaces = combo(p, second + "  " + ed.def.spaces.get(1).name);
        spaces.setSelectedIndex(1);
        assertEquals(second, ed.spaceId);

        int depth = ed.undoDepth();
        button(p, "Undo").doClick();
        assertEquals(depth - 1, ed.undoDepth());
        button(p, "Redo").doClick();
        assertEquals(depth, ed.undoDepth());
        button(p, "Play-test (F5)").doClick();
        button(p, "Save").doClick();
        assertEquals(1, played);
        assertEquals(1, saved);
        assertTrue(changed > 5, "the panel should report every change");
    }

    @Test
    void editingAThingADoorATriggerAndASpace() {
        EditorState ed = EditorStateTest.buildMini();
        EditorPanel p = panel(ed);

        ThingDef scroll = ed.def.thing("s1");
        select(ed, p, scroll);
        field(p, scroll.text).setText("New text on the scroll.");
        button(p, "Apply").doClick();
        assertEquals("New text on the scroll.", scroll.text);

        ThingDef guard = ed.def.thing("guard1");
        select(ed, p, guard);
        button(p, "Make goal").doClick();
        assertEquals("guard1", ed.def.winBody);
        button(p, "Undo").doClick();
        assertEquals("goal", ed.def.winBody);

        OpeningDef gate = null;
        for (LevelDef.WallDef w : ed.def.walls) for (OpeningDef o : w.openings) if (o.door != null && "gate".equals(o.door.name)) gate = o;
        select(ed, p, gate);
        field(p, "gate").setText("port");
        button(p, "Apply").doClick();
        assertEquals("port", gate.door.name);
        assertEquals("port", ed.def.triggers.get(0).door, "the mechanism follows when the door is renamed");
        assertTrue(ed.report.ok(), "the map should be whole after the rename: " + ed.report.errors());

        OpeningDef chamber = null;
        for (LevelDef.WallDef w : ed.def.walls) for (OpeningDef o : w.openings) if (o.door != null && "chamber".equals(o.door.name)) chamber = o;
        select(ed, p, chamber);
        JCheckBox locked = all(p, JCheckBox.class).stream().filter(JCheckBox::isSelected).findFirst().orElseThrow();
        locked.setSelected(false);
        button(p, "Apply").doClick();
        assertFalse(chamber.door.locked);

        LevelDef.TriggerDef plate = ed.def.triggers.get(0);
        select(ed, p, plate);
        field(p, String.valueOf(plate.needKg)).setText("55,5");
        button(p, "Apply").doClick();
        assertEquals(55.5, plate.needKg, 1e-9, "a decimal comma should work");

        SpaceDef space = ed.def.spaces.get(0);
        select(ed, p, space);
        field(p, space.name).setText("Guardroom");
        combo(p, "plank").setSelectedItem("cobble");
        button(p, "Apply").doClick();
        assertEquals("Guardroom", space.name);
        assertEquals("cobble", space.floor);

        button(p, "Delete").doClick();
        assertNull(ed.def.space(space.id), "Delete removes the selected space");
        button(p, "Undo").doClick();
        assertNotNull(ed.def.space(space.id));
    }
}
