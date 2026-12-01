package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Trigger;
import org.entos.fairlight.core.model.World;

import java.util.List;

/** Mekanismer: vikt på en platta eller i en korg styr en dörr. */
public final class Mechanisms {
    private Mechanisms() { }

    public static double load(World w, Trigger t) {
        double sum = 0;
        for (Body b : w.bodies.values()) {
            if (!b.present() || b.fixed || b.door != null) continue;
            if (b.x >= t.minX && b.x <= t.maxX && b.y >= t.minY && b.y <= t.maxY
                && b.z >= t.z - 0.05 && b.z <= t.z + 1.5) {
                sum += b.massKg;
            }
        }
        return sum;
    }

    public static void update(World w, List<GameEvent> events) {
        for (Trigger t : w.triggers) {
            t.loadKg = load(w, t);
            boolean now = t.latched || t.loadKg >= t.needKg - 1e-9;
            if (now != t.active) {
                t.active = now;
                events.add(new GameEvent.TriggerChanged(t.name, now));
            }
            if (t.type == Trigger.Type.BASKET && now) t.latched = true;
            Body door = w.byName(t.door);
            if (door == null || door.door == null) continue;
            if (now && !door.door.open) {
                door.door.open = true;
                events.add(new GameEvent.DoorOpened(door.id, "mechanism"));
            } else if (!now && door.door.open && doorwayClear(w, door)) {
                door.door.open = false;
                events.add(new GameEvent.DoorClosed(door.id));
            }
        }
    }

    /** Sant om inget står i dörröppningen, så att dörren kan stängas. */
    static boolean doorwayClear(World w, Body door) {
        for (Body b : w.bodies.values()) {
            if (b == door || !b.present() || b.door != null) continue;
            if (b.bounds().intersects(door.bounds(), 1e-6)) return false;
        }
        return true;
    }
}
