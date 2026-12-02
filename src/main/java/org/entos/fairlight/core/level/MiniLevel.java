package org.entos.fairlight.core.level;

import org.entos.fairlight.core.model.SpaceKind;

/**
 * A small level that tries the whole chain: sword, scroll, barrel on a pressure plate, guard, key,
 * locked door and a goal. Used by tests and as a fallback if the main level is missing.
 */
public final class MiniLevel {
    private MiniLevel() { }

    public static LevelDef def() {
        LevelBuilder b = new LevelBuilder("mini", "Test course");
        b.space("A", "Gatehouse", SpaceKind.ROOM, 0, 6, 6, 12, 0, 2.25, "flagstone");
        b.space("B", "Yard", SpaceKind.COURTYARD, 0, -4, 10, 6, 0, 6, "cobble");
        b.space("C", "Chamber", SpaceKind.ROOM, 10, -4, 15, 1, 0, 2.25, "plank");
        b.autoWalls();
        LevelDef.DoorDef gate = b.door("gate", "A", "B", 2.5, 3.5);
        gate.mechanical = true;
        gate.grille = true;
        b.door("chamber", "B", "C", -2, -1).locked = true;
        b.thing("player", 1.5, 10.5, 0);
        b.thing("sword", 1.5, 9.5, 0);
        b.scroll("s1", "The portcullis stays open as long as the floor plate bears a man's weight.", 4.5, 10.5, 0);
        b.thing("barrel", 4.5, 8.5, 0);
        b.trigger("plate", "PLATE", 3, 8.5, 0, 40, "gate");
        b.thing("bread", 0.6, 7, 0);
        b.enemy("guard1", "guard", 6, 0, 0, 0, 1);
        b.key("Chamber key", "chamber", 8.5, -3, 0);
        b.thing("well", 2, -2, 0);
        b.enemy("goal", "hound", 13.5, -1.5, 0, -1, 0);
        b.def.winBody = "goal";
        return b.def;
    }
}
