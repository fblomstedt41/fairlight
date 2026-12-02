package org.entos.fairlight.core.level;

import org.entos.fairlight.core.level.LevelDef.DoorDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.core.model.SpaceKind;

/**
 * The base level Askvinge: forest, the castle of Korpnäs with its yard, rooms and two towers, and the ash field.
 * The level is written here once and saved as a level file. After that it can be changed in the editor.
 */
public final class BaseLevel {
    private BaseLevel() { }

    public static LevelDef def() {
        LevelBuilder b = new LevelBuilder("askvinge", "Askvinge");

        // ---- spaces ----
        b.space("F1", "The Glade", SpaceKind.FOREST, 11, 47, 19, 53, 0, 6, "grass");
        b.space("F2", "Spruce Path", SpaceKind.FOREST, 11, 39, 19, 47, 0, 6, "dirt");
        b.space("F3", "Spring Grove", SpaceKind.FOREST, 3, 39, 11, 47, 0, 6, "grass");
        b.space("G", "Gatehouse", SpaceKind.ROOM, 13, 35, 17, 39, 0, 2.25, "flagstone");
        b.space("C", "Courtyard", SpaceKind.COURTYARD, 9, 25, 21, 35, 0, 6, "cobble");
        b.space("H", "Long Hall", SpaceKind.HALL, 4, 25, 9, 35, 0, 2.25, "plank");
        b.space("K", "Kitchen", SpaceKind.ROOM, 21, 25, 26, 30, 0, 2.25, "flagstone");
        b.space("CL", "Cellar", SpaceKind.LOW, 21, 25, 26, 33, -1.5, 1.25, "earth");
        b.space("SM", "Smithy", SpaceKind.ROOM, 21, 30, 26, 35, 0, 2.25, "flagstone");
        b.space("CH", "Chapel", SpaceKind.ROOM, 9, 20, 14, 25, 0, 2.25, "chapel");
        b.space("P", "Gate Passage", SpaceKind.CORRIDOR, 14, 20, 16, 25, 0, 2.25, "flagstone");
        b.space("AR", "Armoury", SpaceKind.ROOM, 16, 20, 21, 25, 0, 2.25, "flagstone");
        b.space("W0", "Bell Tower, ground floor", SpaceKind.TOWER, 4, 20, 9, 25, 0, 2.25, "flagstone");
        b.space("W1", "Bell Tower, middle floor", SpaceKind.TOWER, 4, 20, 9, 25, 2.5, 2.25, "plank")
            .holes.add(new double[] { 4.125, 20.125, 5.125, 22.8 });
        b.space("W2", "Bell Chamber", SpaceKind.TOWER_TALL, 4, 20, 9, 25, 5.0, 4.0, "plank")
            .holes.add(new double[] { 4.125, 23.875, 6.8, 24.875 });
        b.space("WW", "Wall Walk", SpaceKind.WALLWALK, 9, 22, 21, 24, 2.5, 4, "flagstone");
        b.space("E1", "Watchtower, upper floor", SpaceKind.TOWER, 21, 20, 26, 25, 2.5, 2.25, "plank")
            .holes.add(new double[] { 22.0, 20.125, 24.5, 21.125 });
        b.space("E0", "Watchtower, ground floor", SpaceKind.TOWER, 21, 20, 26, 25, 0, 2.25, "flagstone");
        b.space("F4", "Burnt Forest", SpaceKind.FOREST, 10, 14, 20, 20, 0, 6, "burnt");
        b.space("FD", "Ash Field", SpaceKind.FIELD, 4, 0, 26, 14, 0, 6, "ash");
        b.autoWalls();
        // atmosphere: ground mist in the forest, ash and embers over the burnt land, dust in the cellar
        for (String id : new String[] { "F1", "F2", "F3" }) b.def.space(id).ambience = "mist";
        b.def.space("F4").ambience = "embers";
        b.def.space("FD").ambience = "ash";
        b.def.space("CL").ambience = "dust";

        // ---- openings ----
        b.openSide("F1", "F2", 13, 17);
        b.openSide("F2", "F3", 42, 44);
        b.doorway("F2", "G", 14.5, 15.5);
        DoorDef gate = b.door("gate", "G", "C", 14.5, 15.5);
        gate.mechanical = true;
        gate.grille = true;
        b.doorway("C", "H", 29.5, 30.5);
        b.doorway("C", "K", 28.5, 29.5);
        b.doorway("C", "SM", 32, 33);
        b.door("chapel", "C", "CH", 11, 12).locked = true;
        DoorDef field = b.door("fieldgate", "C", "P", 14.5, 15.5);
        field.locked = true;
        field.grille = true;
        b.door("armoury", "C", "AR", 18, 19).locked = true;
        b.door("tower", "H", "W0", 6, 7).locked = true;
        b.window(b.between("H", "W0", 4.75, 5.75), 4.75, 5.75, 0.75, 1.75, true);
        b.window(b.between("K", "E0", 23, 24), 23, 24, 0.75, 1.75, true);
        b.door("kitchenbolt", "K", "E0", 24.5, 25.5).boltSide = -1;
        DoorDef grille = b.door("walkgrille", "W1", "WW", 22.5, 23.5);
        grille.mechanical = true;
        grille.grille = true;
        b.doorway("WW", "E1", 22.5, 23.5);
        b.doorway("P", "F4", 14.5, 15.5);
        b.openSide("F4", "FD", 11, 19);
        b.window(b.between("CH", "F4", 11, 12), 11, 12, 0.75, 1.75, true);
        b.window(b.outer("W2", 'N', 6, 7), 6, 7, 1.0, 2.5, true);
        b.window(b.outer("W2", 'W', 22, 23), 22, 23, 1.0, 2.5, true);

        // ---- F1 The Glade: start ----
        b.thing("player", 15, 51.5, 0);
        b.thing("stump", 15, 49.6, 0);
        b.thing("sword", 15, 49.6, 0.4);
        b.scroll("S1", "To whoever finds this: Askvinge has burned the fields north of Korpnäs. The castle folk are gone, "
            + "only their armour still walks. Take the sword. The way to the field goes through the castle.", 16.5, 50.5, 0);
        b.thing("bread", 13.5, 50.5, 0);
        b.thing("tree", 12, 48.5, 0);
        b.thing("tree", 18, 52, 0);

        // ---- F2 Spruce Path ----
        b.box("log", 15, 45, 0, 7.5, 0.4, 0.5);
        b.enemy("hound.f2", "hound", 15, 42, 0, 0, 1);
        b.thing("tree", 12, 41, 0);
        b.thing("tree", 18, 43.5, 0);

        // ---- F3 Spring Grove ----
        b.thing("spring", 5, 43, 0);
        b.thing("flask", 6, 43.4, 0);
        b.enemy("hound.f3a", "hound", 6, 41, 0, 1, 0);
        b.enemy("hound.f3b", "hound", 7.5, 45, 0, 1, 0);
        b.thing("tree", 4.2, 40.2, 0);
        b.thing("tree", 9.5, 46, 0);

        // ---- G Gatehouse ----
        b.thing("barrel", 15, 37.7, 0);
        b.trigger("plate", "PLATE", 15, 36.5, 0, 40, "gate");
        b.scroll("S2", "The portcullis stays open as long as the floor plate bears a man's weight. If you walk alone, "
            + "leave something heavy standing in your place.", 13.6, 38.4, 0);

        // ---- C Courtyard ----
        b.thing("well", 15, 30, 0);
        b.thing("cart", 11.5, 33.5, 0);
        ThingDef rond = b.enemy("guard.c1", "guard", 11, 27, 0, 0, 1);
        rond.patrol = new double[] { 11, 27, 19, 27, 19, 33, 11, 33 };
        b.thing("bread", 0, 0, 0).carriedBy = "guard.c1";
        ThingDef line = b.enemy("guard.c2", "guard", 19, 26.5, 0, 0, 1);
        line.patrol = new double[] { 19, 26.5, 11, 26.5 };
        b.scroll("S3", "The field gate is locked by the warden's order. The key lies in the bottom room of the watchtower. "
            + "That door is bolted from the inside. The only way is over the wall walk.", 16.2, 25.8, 0);

        // ---- H Long Hall ----
        b.thing("longtable", 5.2, 30.5, 0);
        b.thing("stool", 6.3, 29.3, 0);
        b.thing("stool", 6.3, 31.7, 0);
        b.thing("stool", 8.3, 26.2, 0);
        b.thing("stool", 8.3, 33.8, 0);
        b.thing("stool", 4.6, 34.2, 0);
        b.thing("stool", 7.0, 34.3, 0);
        b.enemy("captain", "captain", 6.5, 27, 0, 0, 1);
        b.key("Armoury key", "armoury", 0, 0, 0).carriedBy = "captain";
        b.enemy("guard.h", "guard", 7.5, 32.5, 0, 1, 0);
        b.scroll("S10", "Orders: no one leaves the castle to the north. Whoever the ash takes shall stay at his post. The well "
            + "in the courtyard restores strength, but only by half. Warden Halvard.", 5.4, 30.5, 0.5);
        b.thing("bread", 5.4, 30.0, 0.5);
        b.thing("flask", 5.4, 31.0, 0.5);

        // ---- K Kitchen ----
        b.hatch("cellarhatch", "K", 21.125, 25.25, 22.125, 28.25);
        b.thing("flourcrate", 21.65, 26.75, 0);
        b.thing("table", 24.5, 28.6, 0);
        b.thing("bread", 24.2, 28.6, 0.5);
        b.thing("bread", 24.9, 28.6, 0.5);
        b.thing("hearth", 23.5, 29.5, 0);
        b.scroll("S4", "The chapel key hangs at the far end of the cellar, behind the casks. No one shifts the wine tuns, "
            + "but the ale barrel gives way. The hatch lies under the flour crate.", 23.5, 27, 0);

        // ---- CL Cellar ----
        b.stairs(21.625, 28.1, -1.5, 0, -1, 6, 0.45, 1.0);
        b.thing("winetun", 21.645, 31, -1.5);
        b.thing("winetun", 22.615, 31, -1.5);
        b.named("cask", "barrel", 23.535, 31, -1.5);
        b.thing("winetun", 24.455, 31, -1.5);
        b.thing("winetun", 25.425, 31, -1.5);
        b.thing("hook", 21.3, 32.6, -1.5);
        b.key("Chapel key", "chapel", 21.3, 32.6, -0.9);
        b.enemy("hound.cl1", "hound", 24.5, 26.5, -1.5, -1, 0);
        b.enemy("hound.cl2", "hound", 25, 29.3, -1.5, -1, 0);
        b.thing("flask", 25.4, 25.6, -1.5);

        // ---- SM Smithy ----
        b.thing("anvil", 24, 32.5, 0);
        b.thing("forge", 25.2, 34.2, 0);
        b.thing("weight", 23, 34.3, 0);
        b.thing("bread", 22, 34.3, 0);
        b.scroll("S7", "I cast three heavy things. One weight stands here, the bell-ringer carried one up the tower, and "
            + "the captain locked the ingot in the armoury. He carries that key himself.", 25.2, 31, 0);

        // ---- CH Chapel ----
        b.thing("altar", 11.5, 20.8, 0);
        b.thing("niche", 9.4, 22.6, 0);
        b.key("Tower key", "tower", 9.4, 22.6, 1.6);
        b.thing("pew", 11.6, 22.6, 0);
        b.thing("pew", 11.6, 23.7, 0);
        b.scroll("S5", "The tower key lies in the niche, higher than anyone can reach from the floor. The priest used to "
            + "stand on the pew.", 13, 24.2, 0);

        // ---- P Gate Passage ----
        b.thing("torch", 14.4, 22.5, 0);

        // ---- AR Armoury ----
        b.enemy("guard.ar1", "guard", 17.5, 22, 0, 0, 1);
        b.enemy("guard.ar2", "guard", 19.5, 23, 0, 0, 1);
        b.thing("flask", 0, 0, 0).carriedBy = "guard.ar1";
        b.thing("flask", 0, 0, 0).carriedBy = "guard.ar2";
        b.thing("ingot", 20.3, 20.6, 0);
        b.thing("rack", 18, 20.4, 0);

        // ---- W0, W1, W2 Bell Tower ----
        b.stairs(4.625, 24.3, 0, 0, -1, 10, 0.4, 1.0);
        b.enemy("guard.w0", "guard", 7, 22, 0, 0, 1);
        b.stairs(8.3, 24.375, 2.5, -1, 0, 10, 0.4, 1.0);
        b.trigger("basket", "BASKET", 8.3, 21.5, 2.5, 15, "walkgrille");
        b.scroll("S6", "The basket lifts the grille to the wall walk. It must carry fifteen kilos: weights, ingots, stools, "
            + "anything with weight.", 6.5, 21, 2.5);
        b.thing("bread", 7.2, 20.6, 2.5);
        b.thing("bell", 6.5, 21.5, 5.0);
        b.enemy("guard.w2", "guard", 7.5, 22.8, 5.0, 0, 1);
        b.thing("weight", 8.4, 20.6, 5.0);
        b.thing("flask", 4.6, 20.6, 5.0);
        b.scroll("S8", "No steel bites on the scales of Askvinge. But when its fire runs out it lowers its head to the "
            + "ground to catch its breath. Strike then, and only then. Whoever stands behind stone is not burned.", 5.2, 22.2, 5.0);

        // ---- WW Wall Walk ----
        ThingDef walk = b.enemy("guard.ww", "guard", 15, 23, 2.5, -1, 0);
        walk.patrol = new double[] { 11, 23, 19, 23 };

        // ---- E1, E0 Watchtower ----
        for (int i = 0; i < 5; i++) {
            double top = 2.25 - 0.25 * i;
            b.box("step", 24.5 - 0.4 * (i + 0.5), 20.625, 1.0, 0.4, 1.0, top - 1.0);
        }
        b.thing("table", 22, 23.5, 0);
        b.key("Field gate key", "fieldgate", 22, 23.5, 0.5);
        b.enemy("guard.e0", "guard", 24, 22.5, 0, 0, 1);
        b.thing("crate", 23.4, 24.3, 0);
        b.thing("flask", 25.5, 20.5, 0);

        // ---- F4 Burnt Forest ----
        b.thing("trunk", 11.5, 15.5, 0);
        b.thing("trunk", 18.5, 18.5, 0);
        b.thing("trunk", 17.5, 15, 0);
        b.enemy("hound.f4a", "hound", 13, 17, 0, 0, 1);
        b.enemy("hound.f4b", "hound", 17, 16.5, 0, 0, 1);
        b.thing("bread", 11.2, 19, 0);
        b.scroll("S9", "Do not wake it until you are ready. Push a stone block close to its snout while it sleeps. When it "
            + "rages and charges: stand in front of a standing stone and step aside at the last moment.", 18.8, 19.2, 0);

        // ---- FD Ash Field ----
        b.named("askvinge", "dragon", 15, 6, 0);
        b.thing("menhir", 9, 9, 0);
        b.thing("menhir", 21, 9, 0);
        b.thing("menhir", 8, 3, 0);
        b.thing("menhir", 22, 3, 0);
        b.thing("stoneblock", 12, 12, 0);
        b.thing("stoneblock", 18, 12, 0);
        // ---- light: torches, braziers, candles (added last, so earlier things keep their numbers) ----
        double wt = 1.25;
        b.thing("walltorch", 13.8, 35.25, wt);
        b.thing("walltorch", 16.2, 35.25, wt);
        b.thing("walltorch", 4.25, 27.5, wt);
        b.thing("walltorch", 4.25, 32.5, wt);
        b.thing("walltorch", 22.5, 25.25, wt);
        b.thing("walltorch", 23.0, 30.25, wt);
        b.thing("walltorch", 19.5, 20.25, wt);
        b.thing("walltorch", 7.5, 20.25, wt);
        b.thing("walltorch", 6.0, 20.25, 2.5 + wt);
        b.thing("walltorch", 8.3, 20.25, 5.0 + wt);
        b.thing("walltorch", 25.2, 20.25, wt);
        b.thing("walltorch", 25.2, 20.25, 2.5 + wt);
        b.thing("walltorch", 12, 22.25, 2.5 + 1.1);
        b.thing("walltorch", 18, 22.25, 2.5 + 1.1);
        b.thing("brazier", 9.7, 34.3, 0);
        b.thing("brazier", 20.3, 34.3, 0);
        b.thing("brazier", 9.7, 25.7, 0);
        b.thing("brazier", 20.3, 25.7, 0);
        b.thing("candle", 11.0, 20.8, 0.6);
        b.thing("candle", 12.0, 20.8, 0.6);
        b.thing("candle", 25.425, 31, -0.6);
        b.thing("candle", 21.645, 31, -0.6);
        // smouldering pits in the burnt forest and on the ash field, warm light in the dark
        b.thing("embers", 14.6, 15.4, 0);
        b.thing("embers", 12.4, 18.6, 0);
        b.thing("embers", 18.9, 16.6, 0);
        b.thing("embers", 6.5, 11.5, 0);
        b.thing("embers", 23.5, 11.8, 0);
        b.thing("embers", 15.2, 1.6, 0);
        b.def.winBody = "askvinge";
        return b.def;
    }
}
