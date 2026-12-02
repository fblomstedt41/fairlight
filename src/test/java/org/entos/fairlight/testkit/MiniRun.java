package org.entos.fairlight.testkit;

import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.sim.Button;

/** The test player's route through the test level, from start to win. */
public final class MiniRun {
    private MiniRun() { }

    public static void play(Harness h) {
        Bot bot = new Bot(h);
        Body barrel = null;
        for (Body b : h.world.bodies.values()) if ("barrel".equals(b.kind)) barrel = b;
        bot.walkTo(1.5, 10.2).face(Dir8.N).tap(Button.USE);
        if (!h.world.inventory.hasSword) throw new AssertionError("did not get hold of the sword");
        bot.walkTo(4.5, 10.5).tap(Button.USE);
        bot.walkTo(5.3, 10.5).walkTo(5.3, 8.5);
        for (int i = 0; i < 400 && barrel.x > 3.05; i++) h.hold(1, Button.LEFT);
        Body gate = h.world.byName("gate");
        if (!gate.door.open) throw new AssertionError("the grille did not rise, the barrel stands at " + barrel.x);
        bot.walkTo(4.2, 8.5).walkTo(4.2, 7.2).walkTo(3, 7.2).walkTo(3, 4.5);
        bot.fight(h.world.byName("guard1"), 1500);
        bot.walkTo(8.5, -2.4).face(Dir8.N).tap(Button.USE);
        bot.walkTo(9.4, -1.5).face(Dir8.E).tap(Button.USE);
        bot.walkTo(12, -1.5);
        bot.fight(h.world.byName("goal"), 900);
        h.idle(5);
    }
}
