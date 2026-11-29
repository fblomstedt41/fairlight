package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;

import java.util.ArrayList;
import java.util.List;

/** Det som alltid ska gälla efter ett steg. Ger en lista med brott; tom lista betyder att allt stämmer. */
public final class Invariants {
    private static final double TOL = 1e-4;

    private Invariants() { }

    public static List<String> check(World w, Rules rules) {
        List<String> bad = new ArrayList<>();
        for (Body b : w.bodies.values()) {
            if (!b.alive) continue;
            if (!finite(b.x, b.y, b.z, b.vx, b.vy, b.vz)) bad.add("ogiltigt tal i " + label(b));
            if (b.actor != null && (b.actor.health < 0 || b.actor.health > b.actor.maxHealth)) {
                bad.add("hälsa utanför gränserna i " + label(b) + ": " + b.actor.health);
            }
            if (!b.present() || b.fixed || b.layer == Layer.ITEM) continue;
            if (b.actor != null && b.actor.climbTicks > 0) continue;
            Bounds3D bb = b.bounds();
            for (Piece p : w.statics()) {
                if (bb.intersects(p.box(), TOL)) bad.add(label(b) + " står inuti " + p.part() + " " + p.box());
            }
            for (Body o : w.bodies.values()) {
                if (o.id <= b.id && !o.fixed) continue;
                if (o.actor != null && o.actor.climbTicks > 0) continue;
                if (MoveResolver.blocks(b, o) && bb.intersects(o.bounds(), TOL)) {
                    bad.add(label(b) + " står inuti " + label(o));
                }
            }
        }
        checkInventory(w, rules, bad);
        Body p = w.player();
        if (p != null && p.alive && p.spaceId != null) {
            Space s = w.spaces.get(p.spaceId);
            if (s == null) bad.add("spelaren i okänt utrymme " + p.spaceId);
            else if (!s.contains(p.x, p.y, p.z, rules.membershipMargin + 0.01, rules.membershipMarginZ + 0.01)
                     && w.spaceAt(p.x, p.y, p.z) != null) {
                bad.add("spelaren utanför sitt utrymme " + s.id + " vid " + p.x + ", " + p.y + ", " + p.z);
            }
        }
        return bad;
    }

    private static void checkInventory(World w, Rules rules, List<String> bad) {
        Body p = w.player();
        java.util.Set<Integer> seen = new java.util.TreeSet<>();
        for (int id : w.inventory.slots) {
            if (id < 0) continue;
            Body it = w.bodies.get(id);
            if (it == null) { bad.add("plats pekar på okänd sak " + id); continue; }
            if (!seen.add(id)) bad.add("saken " + label(it) + " ligger på två platser");
            if (p == null || it.heldBy != p.id) bad.add("saken " + label(it) + " ligger på en plats men bärs inte");
            if (it.massKg > rules.pickupMaxKg + TOL) bad.add("bär för tung sak " + label(it));
        }
        for (Body b : w.bodies.values()) {
            if (b.alive && p != null && b.heldBy == p.id && !seen.contains(b.id)) bad.add("saken " + label(b) + " bärs utan plats");
        }
        if (w.inventory.carriedKg(w) > rules.carryMaxKg + TOL) bad.add("bär mer än gränsen: " + w.inventory.carriedKg(w));
    }

    private static boolean finite(double... v) {
        for (double d : v) if (!Double.isFinite(d)) return false;
        return true;
    }

    private static String label(Body b) { return b.kind + "#" + b.id + (b.name != null ? "(" + b.name + ")" : ""); }
}
