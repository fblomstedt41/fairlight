package org.entos.fairlight.core.def;

import org.entos.fairlight.core.model.Item;
import org.entos.fairlight.core.model.Layer;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** The game's archetypes: size, weight and effect for each kind of thing, and the numbers for each kind of enemy. */
public final class Catalog {
    /** A thing or piece of furniture. */
    public record Archetype(String kind, String label, double sx, double sy, double sz, double kg, Layer layer,
                            boolean fixed, Item.Type item, int heal) { }

    /** An enemy. Times in seconds. */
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
        // items
        thing("sword", "Sword", 0.2, 0.2, 0.6, 2, Layer.ITEM, false, Item.Type.SWORD, 0);
        thing("key", "Key", 0.2, 0.2, 0.1, 0.2, Layer.ITEM, false, Item.Type.KEY, 0);
        thing("scroll", "Scroll", 0.25, 0.25, 0.1, 0.1, Layer.ITEM, false, Item.Type.SCROLL, 0);
        thing("bread", "Bread", 0.3, 0.3, 0.15, 0.5, Layer.ITEM, false, Item.Type.FOOD, 5);
        thing("flask", "Flask", 0.2, 0.2, 0.3, 1, Layer.ITEM, false, Item.Type.FOOD, 8);
        thing("weight", "Iron weight", 0.3, 0.3, 0.3, 8, Layer.ITEM, false, Item.Type.PLAIN, 0);
        thing("ingot", "Iron ingot", 0.4, 0.2, 0.2, 9, Layer.ITEM, false, Item.Type.PLAIN, 0);
        // movable furniture
        thing("stool", "Stool", 0.5, 0.5, 0.45, 8, Layer.SOLID, false, Item.Type.PLAIN, 0);
        furniture("table", "Kitchen table", 1.5, 1.0, 0.5, 40);
        furniture("crate", "Crate", 1.0, 1.0, 0.5, 40);
        furniture("pew", "Pew", 1.5, 0.5, 0.5, 45);
        furniture("flourcrate", "Flour crate", 1.0, 1.0, 0.6, 50);
        furniture("barrel", "Ale barrel", 0.8, 0.8, 0.6, 60);
        furniture("stoneblock", "Stone block", 1.0, 1.0, 1.0, 90);
        // fixed
        fixture("longtable", "Long table", 1.0, 3.0, 0.5);
        fixture("winetun", "Wine tun", 0.9, 0.8, 0.9);
        fixture("anvil", "Anvil", 0.6, 0.4, 0.5);
        fixture("altar", "Altar", 1.5, 0.8, 0.6);
        fixture("cart", "Cart", 2.0, 1.0, 0.7);
        fixture("bell", "Bell", 1.0, 1.0, 1.0);
        fixture("menhir", "Standing stone", 1.0, 1.0, 2.0);
        fixture("well", "Well", 1.2, 1.2, 0.5);
        fixture("forge", "Forge", 1.0, 1.0, 0.7);
        fixture("hearth", "Hearth", 1.5, 0.6, 0.8);
        fixture("stump", "Stump", 0.6, 0.6, 0.4);
        fixture("log", "Fallen log", 4.0, 0.4, 0.5);
        fixture("rack", "Weapon rack", 1.5, 0.4, 1.0);
        fixture("trunk", "Burnt trunk", 0.5, 0.5, 2.0);
        fixture("tree", "Spruce", 0.8, 0.8, 2.5);
        fixture("spring", "Spring", 1.0, 1.0, 0.2);
        fixture("basket", "Basket", 0.7, 0.7, 0.4);
        // the plate lies in the floor and must not block what is pushed onto it
        thing("plate", "Pressure plate", 1.0, 1.0, 0.05, 1000, Layer.ITEM, true, null, 0);
        thing("embers", "Smouldering pit", 0.9, 0.9, 0.03, 1000, Layer.ITEM, true, null, 0);
        fixture("step", "Step", 0.5, 1.0, 0.25);
        fixture("torch", "Torch", 0.2, 0.2, 1.2);
        // light fixtures; a wall torch and a lantern hang high, so figures walk under them
        fixture("walltorch", "Wall torch", 0.25, 0.25, 0.5);
        fixture("brazier", "Brazier", 0.6, 0.6, 0.9);
        fixture("candle", "Candle", 0.2, 0.2, 0.3);
        fixture("lantern", "Lantern", 0.3, 0.3, 0.45);
        fixture("niche", "Niche", 0.5, 0.5, 1.6);
        fixture("hook", "Hook", 0.2, 0.2, 0.6);

        enemy("hound", "Ash hound", 0.5, 0.5, 0.5, 25, 4, 1, 3.4, 0.2, 0.7, 0.5, 6, 360, 6);
        enemy("guard", "Ash soldier", 0.5, 0.5, 1.1, 80, 8, 2, 2.0, 0.5, 1.2, 0.9, 5, 120, 1.5);
        enemy("captain", "Ash captain", 0.6, 0.6, 1.25, 95, 16, 3, 2.2, 0.6, 1.0, 0.9, 5, 120, 1.5);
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

    /** Display name for an archetype, or the archetype's own name if it is not listed here. */
    public static String label(String kind) {
        if ("player".equals(kind)) return "Tyra";
        if ("dragonhead".equals(kind)) return "Askvinge";
        Archetype a = THINGS.get(kind);
        if (a != null) return a.label();
        Enemy e = ENEMIES.get(kind);
        return e != null ? e.label() : kind;
    }

    /** The dragon's numbers, gathered here so the fight can be balanced in one place. */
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
        /** The claw reaches this far in front of the body, this far to each side, and this high. */
        public static final double CLAW_REACH = 2.0, CLAW_HALF_WIDTH = 1.4, CLAW_HEIGHT = 1.5;
        public static final double CLAW_WINDUP = 0.7, CLAW_RECOVER = 0.4, CLAW_COOLDOWN = 1.0, CLAW_PUSH = 1.5;
        public static final int CLAW_DAMAGE = 3;
        /** The tail sweeps whoever stands behind the body's middle by more than this, within TAIL_RADIUS of its side. */
        public static final double TAIL_BEHIND = 1.0;
        public static final double TAIL_WINDUP = 0.8, TAIL_RECOVER = 0.5, TAIL_COOLDOWN = 1.5, TAIL_PUSH = 2.0;
        /** A turning dragon chooses its new direction this far into the turn, so the turn can be seen. */
        public static final double TURN_DECIDE = 0.5;
        public static final double DEATH = 3.0;
        /** Flight: rising, hovering while it picks its line, the pass along it breathing fire, landing, and resting after. */
        public static final double TAKEOFF = 1.0, HOVER = 1.0, LAND = 0.75, REST_FLIGHT = 2.0;
        /** How high it flies, how fast it passes, how far past the player the line runs. */
        public static final double FLY_HEIGHT = 2.6, STRAFE_SPEED = 5, STRAFE_PAST = 4;
        /** The fire from the air meets the ground this far ahead of the head and burns a circle this wide. */
        public static final double STRAFE_AHEAD = 2.2, STRAFE_RADIUS = 1.1, STRAFE_DELAY = 0.2;
        public static final int LAND_DAMAGE = 5;

        private Dragon() { }
    }
}
