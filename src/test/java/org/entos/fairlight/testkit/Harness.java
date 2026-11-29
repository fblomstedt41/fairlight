package org.entos.fairlight.testkit;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.core.sim.Invariants;
import org.entos.fairlight.core.sim.Simulation;

import java.util.ArrayList;
import java.util.List;

/** Kör simuleringen utan fönster, steg för steg, och kontrollerar det som alltid ska gälla. */
public final class Harness {
    public final World world;
    public final Simulation sim;
    public final List<GameEvent> events = new ArrayList<>();
    public final List<InputFrame> recorded = new ArrayList<>();

    public Harness(World world) { this(world, new Rules()); }

    public Harness(World world, Rules rules) {
        this.world = world;
        this.sim = new Simulation(world, rules);
        List<String> bad = Invariants.check(world, rules);
        if (!bad.isEmpty()) throw new AssertionError("Startläget är ogiltigt: " + bad);
    }

    public Body player() { return world.player(); }

    public void step(InputFrame in) {
        recorded.add(in);
        events.addAll(sim.step(in).events());
        List<String> bad = Invariants.check(world, sim.rules);
        if (!bad.isEmpty()) {
            throw new AssertionError("Steg " + world.tick + ": " + String.join("; ", bad));
        }
    }

    public Harness hold(int ticks, Button... buttons) {
        InputFrame in = InputFrame.of(buttons);
        for (int i = 0; i < ticks; i++) step(in);
        return this;
    }

    public Harness idle(int ticks) { return hold(ticks); }

    /** Trycker ned knapparna ett steg och släpper dem ett steg. */
    public Harness tap(Button... buttons) {
        step(InputFrame.of(buttons));
        step(InputFrame.NONE);
        return this;
    }

    public <T extends GameEvent> List<T> all(Class<T> type) {
        List<T> out = new ArrayList<>();
        for (GameEvent e : events) if (type.isInstance(e)) out.add(type.cast(e));
        return out;
    }

    public <T extends GameEvent> int count(Class<T> type) { return all(type).size(); }

    public void clearEvents() { events.clear(); }
}
