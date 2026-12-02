package org.entos.fairlight.editor;

import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.io.LevelIO;
import org.entos.fairlight.testkit.Harness;
import org.entos.fairlight.testkit.MiniRun;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The editor's changes, made the way the mouse makes them but without a window. */
class EditorStateTest {
    /** Builds the test level from an empty map, step by step. */
    static EditorState buildMini() {
        EditorState ed = new EditorState(EditorState.emptyLevel("mini"));
        ed.spaceKind = "ROOM";
        String a = ed.addSpace(0, 6, 6, 12, 0).id;
        String c = ed.addSpace(10, -4, 15, 1, 0).id;
        ed.deleteSpace("A");
        ed.spaceKind = "COURTYARD";
        String b = ed.addSpace(0, -4, 10, 6, 0).id;
        ed.editSpace(ed.def.space(c), "Chamber", "ROOM", "plank", 0, 2.25);

        ed.spaceId = a;
        ed.thingKind = "player";
        ed.placeThing(1.5, 10.5);
        ed.openingKind = "DOOR";
        OpeningDef gate = ed.addOpening(3, 6.2);
        ed.editDoor(gate, "gate", false, true, true, 0);
        ed.thingKind = "sword";
        ed.placeThing(1.5, 9.5);
        ed.thingKind = "scroll";
        ThingDef scroll = ed.placeThing(4.5, 10.5);
        ed.editThing(scroll, "s1", null, "The grille stays open as long as the flagstone bears a man's weight.", null, null, false);
        ed.thingKind = "barrel";
        ed.placeThing(4.5, 8.5);
        ed.triggerType = "PLATE";
        ed.addTrigger(3, 8.5, "gate");
        ed.thingKind = "bread";
        ed.placeThing(0.5, 7);

        ed.spaceId = b;
        ed.openingKind = "LOCKED";
        OpeningDef chamber = ed.addOpening(9.8, -1.5);
        ed.editDoor(chamber, "chamber", true, false, false, 0);
        ed.thingKind = "guard";
        ThingDef guard = ed.placeThing(6, 0);
        ed.editThing(guard, "guard1", null, null, null, null, false);
        ed.thingKind = "key";
        ThingDef key = ed.placeThing(8.5, -3);
        ed.editThing(key, "key.chamber", "Chamber key", null, "chamber", null, false);
        ed.thingKind = "well";
        ed.placeThing(2, -2);

        ed.spaceId = c;
        ed.thingKind = "hound";
        ThingDef goal = ed.placeThing(13.5, -1.5);
        ed.editThing(goal, "goal", null, null, null, null, false);
        ed.setWin("goal");
        return ed;
    }

    @Test
    void aLevelBuiltInTheEditorIsValidStableAndWinnable() {
        EditorState ed = buildMini();
        assertEquals(List.of(), ed.report.errors());
        assertTrue(ed.playable());
        assertEquals(3, ed.def.spaces.size());
        String text = LevelIO.write(ed.def);
        assertEquals(text, LevelIO.write(LevelIO.parse(text)), "a saved map should read back unchanged");
        Harness h = new Harness(ed.playWorld());
        MiniRun.play(h);
        assertTrue(h.world.won, "the level from the editor should be winnable");
    }

    @Test
    void undoAndRedoWalkThroughEveryChange() {
        EditorState ed = buildMini();
        String end = LevelIO.write(ed.def);
        int steps = ed.undoDepth();
        assertTrue(steps > 20, "every change should be undoable: " + steps);
        for (int i = 0; i < steps; i++) assertTrue(ed.undo());
        assertFalse(ed.undo());
        assertEquals(LevelIO.write(EditorState.emptyLevel("mini")), LevelIO.write(ed.def));
        for (int i = 0; i < steps; i++) assertTrue(ed.redo());
        assertFalse(ed.redo());
        assertEquals(end, LevelIO.write(ed.def));
    }

    @Test
    void openingsFollowWhenWallsAreRedrawn() {
        EditorState ed = buildMini();
        int doors = ed.doorNames().size();
        ed.spaceKind = "FOREST";
        assertNotNull(ed.addSpace(15, -4, 20, 1, 0));
        assertEquals(doors, ed.doorNames().size(), "a new space should not remove doors");
        assertEquals(List.of(), ed.report.errors().stream().filter(e -> !e.contains("cannot be reached")).toList());
        assertNull(ed.addSpace(1, 1, 4, 4, 0), "an overlapping space should be refused");
        assertNull(ed.addSpace(30, 30, 31, 31, 0), "a space that is too small should be refused");
    }

    @Test
    void theEditorRefusesWhatWouldBreakTheLevel() {
        EditorState ed = buildMini();
        ed.spaceId = ed.def.spaces.get(0).id;
        ed.openingKind = "DOORWAY";
        assertNull(ed.addOpening(3, 9), "too far from a wall");
        assertNull(ed.addOpening(3.2, 6.1), "on top of an existing door");
        ed.selected = ed.def.player();
        ed.deleteSelected();
        assertNotNull(ed.def.player(), "the start position cannot be removed");
        ed.thingKind = "key";
        ThingDef k = ed.placeThing(2, 8);
        ed.editThing(k, "key.x", null, null, "missing", null, false);
        assertFalse(ed.report.ok(), "a key to a missing door should be reported");
        assertFalse(ed.playable());
        ed.undo();
        assertTrue(ed.playable());
    }

    @Test
    void thingsLandOnWhatStandsUnderThem() {
        EditorState ed = new EditorState(EditorState.emptyLevel("t"));
        ed.thingKind = "table";
        ed.placeThing(2, 2);
        ed.thingKind = "bread";
        ThingDef bread = ed.placeThing(2, 2);
        assertEquals(0.5, bread.z, 1e-9, "the bread should land on the table");
        ed.moveThing(bread, 4.5, 4.5);
        assertEquals(0, bread.z, 1e-9, "and on the floor when moved there");
        LevelDef d = ed.def;
        assertEquals(3, d.things.size());
    }

    /** A tower built in the editor: a floor on top and a stair up to it. The test player walks up and down. */
    @Test
    void aTowerBuiltInTheEditorCanBeClimbed() {
        EditorState ed = new EditorState(EditorState.emptyLevel("tower"));
        ed.def.player().x = 1.0;
        ed.def.player().y = 5.45;
        ed.rebuild();
        assertNotNull(ed.addFloorAbove(), ed.status);
        String up = ed.spaceId;
        assertNotEquals("A", up);
        assertEquals(2.5, ed.def.space(up).floorZ, 1e-9);
        assertFalse(ed.addStairs(1, 5, 1, 2), "the stair is built from the floor below");
        ed.spaceId = "A";
        assertFalse(ed.addStairs(1, 2, 1, 0), "too short a run should be refused");
        assertTrue(ed.addStairs(1, 5, 1, 2), ed.status);
        assertEquals(10, ed.def.things.stream().filter(t -> "step".equals(t.kind)).count());
        assertEquals(1, ed.def.space(up).holes.size());
        assertEquals(java.util.List.of(), ed.report.errors());
        assertTrue(ed.report.reachable().contains(up), "the upper floor should be reachable by the stair");

        org.entos.fairlight.testkit.Harness h = new org.entos.fairlight.testkit.Harness(ed.playWorld());
        org.entos.fairlight.testkit.Bot bot = new org.entos.fairlight.testkit.Bot(h);
        bot.straightTo(1.0, 0.5);
        assertEquals(up, h.player().spaceId, "the test player should have gone up");
        assertEquals(2.5, h.player().z, 1e-9);
        bot.straightTo(1.0, 5.45);
        assertEquals("A", h.player().spaceId);
        assertEquals(0, h.player().z, 1e-9);
        assertEquals(20, h.player().actor.health, "the stair should cause no fall damage");

        ed.undo();
        assertEquals(0, ed.def.things.stream().filter(t -> "step".equals(t.kind)).count(), "undo removes the whole stair");
        assertTrue(ed.def.space(up).holes.isEmpty());
    }
}
