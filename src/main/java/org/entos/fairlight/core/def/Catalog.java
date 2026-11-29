package org.entos.fairlight.core.def;

import org.entos.fairlight.core.model.Item;
import org.entos.fairlight.core.model.Layer;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** Spelets arketyper: mått, vikt och verkan för varje slags sak, och talen för varje slags fiende. */
public final class Catalog {
    /** En sak eller möbel. */
    public record Archetype(String kind, String label, double sx, double sy, double sz, double kg, Layer layer,
                            boolean fixed, Item.Type item, int heal) { }

    /** En fiende. Tider i sekunder. */
    public record Enemy(String kind, String label, double sx, double sy, double sz, double kg, int health, int damage,
                        double speed, double windup, double cooldown, double reach, double notice, double cone,
                        double closeNotice) { }

    private static final Map<String, Archetype> THINGS = new TreeMap<>();
    private static final Map<String, Enemy> ENEMIES = new TreeMap<>();

    private static void thing(String kind, String label, double sx, double sy, double sz, double kg, Layer layer,
                              boolean fixed, Item.Type item, int heal) {
        THINGS.put(kind, new Archetype(kind, label, sx, sy, sz, kg, layer, fixed, item, heal));
    }

    private static void furniture(String kind, String label, double sx, double sy, double sz, double kg) {
        thing(kind, label, sx, sy, sz, kg, Layer.SOLID, false, null, 0);
    }

    private static void fixture(String kind, String label, double sx, double sy, double sz) {
        thing(kind, label, sx, sy, sz, 1000, Layer.SOLID, true, null, 0);
    }

    static {
        // föremål
        thing("sword", "Svärd", 0.2, 0.2, 0.6, 2, Layer.ITEM, false, Item.Type.SWORD, 0);
        thing("key", "Nyckel", 0.2, 0.2, 0.1, 0.2, Layer.ITEM, false, Item.Type.KEY, 0);
        thing("scroll", "Rulle", 0.25, 0.25, 0.1, 0.1, Layer.ITEM, false, Item.Type.SCROLL, 0);
        thing("bread", "Bröd", 0.3, 0.3, 0.15, 0.5, Layer.ITEM, false, Item.Type.FOOD, 5);
        thing("flask", "Dryck", 0.2, 0.2, 0.3, 1, Layer.ITEM, false, Item.Type.FOOD, 8);
        thing("weight", "Järnlod", 0.3, 0.3, 0.3, 8, Layer.ITEM, false, Item.Type.PLAIN, 0);
        thing("ingot", "Järntacka", 0.4, 0.2, 0.2, 9, Layer.ITEM, false, Item.Type.PLAIN, 0);
        // flyttbara möbler
        thing("stool", "Pall", 0.5, 0.5, 0.45, 8, Layer.SOLID, false, Item.Type.PLAIN, 0);
        furniture("table", "Köksbord", 1.5, 1.0, 0.5, 40);
        furniture("crate", "Låda", 1.0, 1.0, 0.5, 40);
        furniture("pew", "Bänk", 1.5, 0.5, 0.5, 45);
        furniture("flourcrate", "Mjöllåda", 1.0, 1.0, 0.6, 50);
        furniture("barrel", "Öltunna", 0.8, 0.8, 0.6, 60);
        furniture("stoneblock", "Stenblock", 1.0, 1.0, 1.0, 90);
        // orubbligt
        fixture("longtable", "Långbord", 1.0, 3.0, 0.5);
        fixture("winetun", "Vinfat", 0.9, 0.8, 0.9);
        fixture("anvil", "Städ", 0.6, 0.4, 0.5);
        fixture("altar", "Altare", 1.5, 0.8, 0.6);
        fixture("cart", "Kärra", 2.0, 1.0, 0.7);
        fixture("bell", "Klocka", 1.0, 1.0, 1.0);
        fixture("menhir", "Rest sten", 1.0, 1.0, 2.0);
        fixture("well", "Brunn", 1.2, 1.2, 0.5);
        fixture("forge", "Ässja", 1.0, 1.0, 0.7);
        fixture("hearth", "Spis", 1.5, 0.6, 0.8);
        fixture("stump", "Stubbe", 0.6, 0.6, 0.4);
        fixture("log", "Fallen stock", 4.0, 0.4, 0.5);
        fixture("rack", "Vapenställ", 1.5, 0.4, 1.0);
        fixture("trunk", "Bränd stam", 0.5, 0.5, 2.0);
        fixture("tree", "Gran", 0.8, 0.8, 2.5);
        fixture("spring", "Källa", 1.0, 1.0, 0.2);
        fixture("basket", "Korg", 0.7, 0.7, 0.4);
        // plattan ligger i golvet och ska inte stå i vägen för det som knuffas upp på den
        thing("plate", "Tryckplatta", 1.0, 1.0, 0.05, 1000, Layer.ITEM, true, null, 0);
        fixture("step", "Trappsteg", 0.5, 1.0, 0.25);
        fixture("torch", "Fackla", 0.2, 0.2, 1.2);
        fixture("niche", "Nisch", 0.5, 0.5, 1.6);
        fixture("hook", "Krok", 0.2, 0.2, 0.6);

        enemy("hound", "Askhund", 0.5, 0.5, 0.5, 25, 4, 1, 3.4, 0.2, 0.7, 0.5, 6, 360, 6);
        enemy("guard", "Askknekt", 0.5, 0.5, 1.1, 80, 8, 2, 2.0, 0.5, 1.2, 0.9, 5, 120, 1.5);
        enemy("captain", "Askhövding", 0.6, 0.6, 1.25, 95, 16, 3, 2.2, 0.6, 1.0, 0.9, 5, 120, 1.5);
        enemy("dragon", "Askvinge", 3.0, 3.0, 2.0, 2000, 60, 3, 7.0, 0, 0, 0, 3, 360, 3);
    }

    private static void enemy(String kind, String label, double sx, double sy, double sz, double kg, int health,
                              int damage, double speed, double windup, double cooldown, double reach, double notice,
                              double cone, double closeNotice) {
        ENEMIES.put(kind, new Enemy(kind, label, sx, sy, sz, kg, health, damage, speed, windup, cooldown, reach,
            notice, cone, closeNotice));
    }

    private Catalog() { }

    public static Archetype thing(String kind) { return THINGS.get(kind); }

    public static Enemy enemy(String kind) { return ENEMIES.get(kind); }

    public static Map<String, Archetype> things() { return Collections.unmodifiableMap(THINGS); }

    public static Map<String, Enemy> enemies() { return Collections.unmodifiableMap(ENEMIES); }

    /** Visningsnamn för en arketyp, eller arketypens eget namn om den saknas här. */
    public static String label(String kind) {
        if ("player".equals(kind)) return "Tyra";
        if ("dragonhead".equals(kind)) return "Askvinge";
        Archetype a = THINGS.get(kind);
        if (a != null) return a.label();
        Enemy e = ENEMIES.get(kind);
        return e != null ? e.label() : kind;
    }

    /** Drakens tal, samlade här så att striden går att väga av på ett ställe. */
    public static final class Dragon {
        public static final double WAKE_RANGE = 3.0;
        public static final double HEAD_OFFSET = 2.5, HEAD_RAISED_Z = 2.0;
        public static final double AIM = 1.5, INHALE = 0.5, FIRE = 1.5, REST = 2.5, REST_SHORT = 1.5;
        public static final double TURN = 1.0, CROUCH = 0.7, STUN = 4.0;
        public static final double FIRE_LENGTH = 7, FIRE_HALF_ANGLE = 15, FIRE_EVERY = 0.5;
        public static final int FIRE_DAMAGE = 3, CHARGE_DAMAGE = 5, TAIL_DAMAGE = 3;
        public static final double CHARGE_SPEED = 7, CHARGE_LENGTH = 10, TAIL_RADIUS = 3;
        public static final double BLOCK_SLIDE = 2.0, COVER_HEIGHT = 1.0;
        public static final int PHASE_TWO_AT = 30;
        public static final double DEATH = 3.0;

        private Dragon() { }
    }
}
