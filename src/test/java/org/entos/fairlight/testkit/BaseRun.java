package org.entos.fairlight.testkit;

import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.sim.Button;

/** The test player's route through the whole base map, from the clearing to the fall of the dragon. */
public final class BaseRun {
    private final Harness h;
    private final Bot bot;
    /** When true, a line is printed after each stage. */
    public boolean verbose;

    public BaseRun(Harness h) {
        this.h = h;
        this.bot = new Bot(h);
    }

    private Body p() { return h.player(); }

    private Body named(String name) {
        Body b = h.world.byName(name);
        if (b == null) throw new AssertionError("nothing is named " + name);
        return b;
    }

    /** The nearest thing of a kind lying in the world, measured from a point. */
    private Body nearest(String kind, double x, double y) {
        Body best = null;
        double bd = Double.MAX_VALUE;
        for (Body b : h.world.bodies.values()) {
            if (!b.present() || !kind.equals(b.kind)) continue;
            double d = Math.hypot(b.x - x, b.y - y) + Math.abs(b.z - p().z) * 10;
            if (d < bd) { bd = d; best = b; }
        }
        if (best == null) throw new AssertionError("found no " + kind + " near " + x + ", " + y);
        return best;
    }

    private void stage(String name) {
        if (verbose) {
            System.out.printf("%-28s t=%5.0f s  health %2d  carried %4.1f kg  in %s%n", name, h.world.tick / 60.0,
                p().actor.health, h.world.inventory.carriedKg(h.world), p().spaceId);
        }
        if (p().actor.health <= 0) throw new AssertionError("the test player died during " + name);
    }

    private void fight(String name) {
        Body e = named(name);
        if (!e.alive) return;
        bot.eatUpTo(11);
        bot.fight(e, 2400);
        bot.wait(10);
    }

    private int freeSlots() {
        int n = 0;
        for (int id : h.world.inventory.slots) if (id < 0) n++;
        return n;
    }

    /** Takes a thing not needed to win, if there is plenty of room. */
    private void maybe(Body it) {
        if (freeSlots() >= 3 && it.present()) bot.pickUp(it);
    }

    /** Makes sure at least one slot is free: eats if that helps, otherwise drops something edible. */
    private void makeRoom() {
        if (freeSlots() > 0) return;
        bot.eatUpTo(p().actor.maxHealth);
        if (freeSlots() > 0) return;
        for (int id : h.world.inventory.slots) {
            Body it = h.world.bodies.get(id);
            if (it.item != null && it.item.type == org.entos.fairlight.core.model.Item.Type.FOOD) {
                bot.select(it).tap(Button.DROP).wait(20);
                return;
            }
        }
        throw new AssertionError("every slot is full of things that are needed");
    }

    /** Takes a thing needed to win. */
    private void need(Body it) {
        makeRoom();
        bot.take(it);
    }

    /**
     * Stands at a door and presses Use until it opens. Anything lying nearer than the door is picked up
     * first, just as it would be for a person. Stools picked up on the way are put down behind the figure.
     */
    private void openDoor(String name, double x, double y, Dir8 facing) {
        Body door = named(name);
        bot.walkTo(x, y).face(facing);
        for (int i = 0; i < 6 && !door.door.open; i++) {
            if (freeSlots() == 0) makeRoom();
            bot.tap(Button.USE);
        }
        if (!door.door.open) {
            throw new AssertionError("the door " + name + " did not open from " + p().x + ", " + p().y);
        }
        for (int id : h.world.inventory.slots.clone()) {
            if (id < 0) continue;
            Body it = h.world.bodies.get(id);
            if ("stool".equals(it.kind)) {
                bot.face(Dir8.of(-facing.dx, -facing.dy, facing)).select(it).tap(Button.DROP).wait(10);
                bot.face(facing);
            }
        }
    }

    private void expectSpace(String id) {
        if (!id.equals(p().spaceId)) {
            throw new AssertionError("expected space " + id + " but standing in " + p().spaceId + " at " + p().x + ", " + p().y + ", " + p().z);
        }
    }

    public void play() {
        forestAndGate();
        courtyardAndCellar();
        chapelSmithyHall();
        bellTower();
        wallWalkAndGuardTower();
        fieldAndDragon();
    }

    void forestAndGate() {
        bot.walkTo(15, 50.2).face(Dir8.N).tap(Button.USE);
        if (!h.world.inventory.hasSword) throw new AssertionError("did not get the sword");
        bot.take(named("S1"));
        maybe(nearest("bread", 13.5, 50.5));
        // over the fallen log
        bot.walkTo(15, 48).walkTo(15, 45.5);
        // the hound comes up to the log and can be struck across it
        fight("hound.f2");
        bot.walkTo(15, 45.5);
        h.hold(10, Button.UP);
        h.tap(Button.JUMP, Button.UP);
        h.idle(40);
        if (p().z < 0.4) throw new AssertionError("did not get up on the log, standing at " + p().x + ", " + p().y + ", " + p().z);
        bot.walkTo(15, 43.6);
        stage("forest");
        // gatehouse: the barrel onto the plate
        bot.walkTo(15, 41).walkTo(15, 38.6);
        expectSpace("G");
        bot.take(named("S2")).walkTo(15, 38.6);
        Body barrel = nearest("barrel", 15, 37.7);
        for (int i = 0; i < 400 && barrel.y > 36.85; i++) h.hold(1, Button.UP);
        if (!named("gate").door.open) throw new AssertionError("the portcullis did not rise, barrel at " + barrel.y);
        bot.walkTo(16.3, p().y).walkTo(16.3, 35.55).walkTo(15, 35.55).walkTo(15, 33.8);
        expectSpace("C");
        stage("gatehouse");
    }

    void courtyardAndCellar() {
        fight("guard.c1");
        fight("guard.c2");
        maybe(nearest("bread", p().x, p().y));
        bot.take(named("S3"));
        stage("courtyard");
        // kitchen
        bot.walkTo(19.5, 29).walkTo(22.3, 29);
        expectSpace("K");
        bot.take(named("S4"));
        maybe(nearest("bread", 24.2, 28.6));
        Body flour = nearest("flourcrate", 21.65, 26.75);
        bot.walkTo(23.2, 27.6).walkTo(22.5, 26.75).face(Dir8.W);
        for (int i = 0; i < 600 && flour.x < 23.22; i++) h.hold(1, Button.USE, Button.RIGHT);
        h.idle(2);
        if (flour.x < 23.2) throw new AssertionError("the flour crate could not be pulled aside: " + flour.x);
        bot.walkTo(p().x, 27.7).walkTo(22.4, 27.7).face(Dir8.W).tap(Button.USE);
        if (!named("cellarhatch").door.open) throw new AssertionError("the hatch would not open");
        bot.walkTo(22.4, 25.62).walkTo(21.625, 25.62).straightTo(21.625, 28.7);
        expectSpace("CL");
        fight("hound.cl1");
        fight("hound.cl2");
        maybe(nearest("flask", 25.4, 25.6));
        makeRoom();
        Body cask = named("cask");
        bot.walkTo(23.535, 29.8).walkTo(23.535, 30.3);
        for (int i = 0; i < 600 && cask.y < 32.45; i++) h.hold(1, Button.DOWN);
        bot.walkTo(21.9, p().y).face(Dir8.W).tap(Button.USE);
        Body chapelKey = named("key.chapel");
        if (chapelKey.heldBy != p().id) throw new AssertionError("did not get the chapel key, standing at " + p().x + ", " + p().y);
        bot.walkTo(23.535, p().y).walkTo(23.535, 30.0).walkTo(21.625, 29.2).straightTo(21.625, 25.62).walkTo(22.4, 25.62);
        expectSpace("K");
        stage("cellar");
    }

    void chapelSmithyHall() {
        bot.walkTo(22.4, 29).walkTo(19.5, 29);
        openDoor("chapel", 11.5, 25.45, Dir8.N);
        bot.walkTo(11.5, 24.4);
        expectSpace("CH");
        bot.take(named("S5"));
        makeRoom();
        Body pew = nearest("pew", 11.6, 22.6);
        bot.walkTo(13.2, 24.4).walkTo(13.2, 22.6);
        for (int i = 0; i < 400 && pew.x > 10.41; i++) h.hold(1, Button.LEFT);
        h.tap(Button.JUMP, Button.LEFT);
        h.idle(40);
        h.hold(60, Button.LEFT);
        bot.tap(Button.USE);
        if (named("key.tower").heldBy != p().id) throw new AssertionError("tower key out of reach from " + p().x + ", " + p().y + ", " + p().z);
        h.hold(80, Button.RIGHT);
        bot.walkTo(13.2, 22.6).walkTo(13.2, 24.4).walkTo(11.5, 24.4).walkTo(11.5, 26.2);
        stage("chapel");
        // smithy
        bot.walkTo(19.5, 32.5).walkTo(22, 32.5);
        expectSpace("SM");
        need(nearest("weight", 23, 34.3));
        bot.take(named("S7"));
        maybe(nearest("bread", 22, 34.3));
        bot.walkTo(22, 32.5).walkTo(19.5, 32.5);
        stage("smithy");
        // long hall
        bot.eatUpTo(16);
        bot.walkTo(10.5, 30).walkTo(8.3, 30);
        expectSpace("H");
        fight("captain");
        fight("guard.h");
        bot.take(named("S10"));
        maybe(nearest("flask", 5.4, 31.0));
        bot.eatUpTo(18);
        openDoor("tower", 6.5, 25.45, Dir8.N);
        stage("long hall");
    }

    void bellTower() {
        bot.walkTo(6.5, 24.4);
        expectSpace("W0");
        fight("guard.w0");
        bot.walkTo(6.5, 24.6).walkTo(4.625, 24.6).straightTo(4.625, 20.5).straightTo(6.2, 20.5);
        expectSpace("W1");
        bot.take(named("S6"));
        Body weight1 = null;
        for (int id : h.world.inventory.slots) {
            if (id >= 0 && "weight".equals(h.world.bodies.get(id).kind)) weight1 = h.world.bodies.get(id);
        }
        if (weight1 == null) throw new AssertionError("carrying no weight");
        bot.walkTo(7.6, 21.5).face(Dir8.E).select(weight1).tap(Button.DROP).wait(30);
        if (h.world.triggers.get(1).loadKg < 7.9) throw new AssertionError("the weight did not land in the basket");
        bot.walkTo(8.6, 23.6).walkTo(8.6, 24.375).straightTo(4.5, 24.375).straightTo(4.5, 23.3);
        expectSpace("W2");
        fight("guard.w2");
        Body weight2 = nearest("weight", 8.4, 20.6);
        need(weight2);
        bot.take(named("S8"));
        maybe(nearest("flask", 4.6, 20.6));
        bot.eatUpTo(16);
        bot.walkTo(4.5, 23.3).straightTo(4.5, 24.375).straightTo(8.6, 24.375).walkTo(8.6, 23.6);
        expectSpace("W1");
        bot.walkTo(7.6, 21.5).face(Dir8.E).select(weight2).tap(Button.DROP).wait(30);
        if (!named("walkgrille").door.open) {
            throw new AssertionError("the wall-walk grille did not rise, the basket holds " + h.world.triggers.get(1).loadKg);
        }
        stage("bell tower");
    }

    void wallWalkAndGuardTower() {
        bot.walkTo(8.3, 23).walkTo(10.2, 23);
        expectSpace("WW");
        fight("guard.ww");
        bot.walkTo(p().x, 23).walkTo(22.2, 23);
        expectSpace("E1");
        bot.walkTo(25, 23).walkTo(25, 20.625);
        h.hold(110, Button.LEFT);
        h.idle(40);
        expectSpace("E0");
        stage("down into the guard tower");
        fight("guard.e0");
        need(named("key.fieldgate"));
        maybe(nearest("flask", 25.5, 20.5));
        openDoor("kitchenbolt", 25, 24.55, Dir8.S);
        bot.walkTo(25, 26.5);
        expectSpace("K");
        stage("guard tower");
    }

    void fieldAndDragon() {
        bot.walkTo(22.3, 27.7).walkTo(22.3, 29).walkTo(19.5, 29).walkTo(15.8, 31.5);
        // the well if health is low
        if (p().actor.health < 10) {
            bot.walkTo(15, 31.2).face(Dir8.N).tap(Button.USE);
        }
        bot.eatUpTo(18);
        bot.walkTo(17, 27);
        openDoor("fieldgate", 15, 25.45, Dir8.N);
        bot.walkTo(15, 22);
        expectSpace("P");
        bot.walkTo(15, 19);
        expectSpace("F4");
        fight("hound.f4a");
        fight("hound.f4b");
        bot.take(named("S9"));
        maybe(nearest("bread", 11.2, 19));
        bot.eatUpTo(20);
        stage("burnt forest");
        bot.walkTo(15, 18).walkTo(15, 12.8);
        expectSpace("FD");
        Body dragon = named("askvinge");
        if (!new DragonTactics(h, dragon).fight(60 * 60 * 8)) {
            throw new AssertionError("the dragon was not defeated, health left " + dragon.actor.health);
        }
        stage("dragon");
        h.idle(200);
    }
}
