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

/** Editorns sidopanel: varje knapp, lista och fält prövas genom att klicka och skriva i den. */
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
            .orElseThrow(() -> new AssertionError("ingen knapp heter " + text));
    }

    private static JTextField field(Container c, String text) {
        return all(c, JTextField.class).stream().filter(f -> text.equals(f.getText())).findFirst()
            .orElseThrow(() -> new AssertionError("inget fält innehåller " + text));
    }

    @SuppressWarnings("unchecked")
    private static JComboBox<String> combo(Container c, String item) {
        for (JComboBox<?> b : all(c, JComboBox.class)) {
            for (int i = 0; i < b.getItemCount(); i++) if (item.equals(b.getItemAt(i))) return (JComboBox<String>) b;
        }
        throw new AssertionError("ingen lista innehåller " + item);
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
        combo(p, "Gallerfönster").setSelectedItem("Gallerfönster");
        assertEquals("WINDOW", ed.openingKind);
        combo(p, "BASKET").setSelectedItem("BASKET");
        assertEquals("BASKET", ed.triggerType);

        String second = ed.def.spaces.get(1).id;
        JComboBox<String> spaces = combo(p, second + "  " + ed.def.spaces.get(1).name);
        spaces.setSelectedIndex(1);
        assertEquals(second, ed.spaceId);

        int depth = ed.undoDepth();
        button(p, "Ångra").doClick();
        assertEquals(depth - 1, ed.undoDepth());
        button(p, "Gör om").doClick();
        assertEquals(depth, ed.undoDepth());
        button(p, "Provspela (F5)").doClick();
        button(p, "Spara").doClick();
        assertEquals(1, played);
        assertEquals(1, saved);
        assertTrue(changed > 5, "panelen ska meddela varje ändring");
    }

    @Test
    void editingAThingADoorATriggerAndASpace() {
        EditorState ed = EditorStateTest.buildMini();
        EditorPanel p = panel(ed);

        ThingDef scroll = ed.def.thing("s1");
        select(ed, p, scroll);
        field(p, scroll.text).setText("Ny text på rullen.");
        button(p, "Verkställ").doClick();
        assertEquals("Ny text på rullen.", scroll.text);

        ThingDef guard = ed.def.thing("guard1");
        select(ed, p, guard);
        button(p, "Gör till mål").doClick();
        assertEquals("guard1", ed.def.winBody);
        button(p, "Ångra").doClick();
        assertEquals("goal", ed.def.winBody);

        OpeningDef gate = null;
        for (LevelDef.WallDef w : ed.def.walls) for (OpeningDef o : w.openings) if (o.door != null && "gate".equals(o.door.name)) gate = o;
        select(ed, p, gate);
        field(p, "gate").setText("port");
        button(p, "Verkställ").doClick();
        assertEquals("port", gate.door.name);
        assertEquals("port", ed.def.triggers.get(0).door, "mekanismen följer med när dörren byter namn");
        assertTrue(ed.report.ok(), "kartan ska vara hel efter namnbytet: " + ed.report.errors());

        OpeningDef chamber = null;
        for (LevelDef.WallDef w : ed.def.walls) for (OpeningDef o : w.openings) if (o.door != null && "chamber".equals(o.door.name)) chamber = o;
        select(ed, p, chamber);
        JCheckBox locked = all(p, JCheckBox.class).stream().filter(JCheckBox::isSelected).findFirst().orElseThrow();
        locked.setSelected(false);
        button(p, "Verkställ").doClick();
        assertFalse(chamber.door.locked);

        LevelDef.TriggerDef plate = ed.def.triggers.get(0);
        select(ed, p, plate);
        field(p, String.valueOf(plate.needKg)).setText("55,5");
        button(p, "Verkställ").doClick();
        assertEquals(55.5, plate.needKg, 1e-9, "decimalkomma ska fungera");

        SpaceDef space = ed.def.spaces.get(0);
        select(ed, p, space);
        field(p, space.name).setText("Vakten");
        combo(p, "plank").setSelectedItem("cobble");
        button(p, "Verkställ").doClick();
        assertEquals("Vakten", space.name);
        assertEquals("cobble", space.floor);

        button(p, "Ta bort").doClick();
        assertNull(ed.def.space(space.id), "Ta bort tar bort det markerade utrymmet");
        button(p, "Ångra").doClick();
        assertNotNull(ed.def.space(space.id));
    }
}
