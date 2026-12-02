package org.entos.fairlight.core.save;

import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Actor;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Inventory;
import org.entos.fairlight.core.model.Trigger;
import org.entos.fairlight.core.model.World;

import java.util.ArrayList;
import java.util.List;

/**
 * A saved state: everything that can change during play. The fixed parts, such as walls and floors,
 * are read from the level again. Used for saving, for comparing two runs and for debugging.
 */
public final class WorldSnapshot {
    public static final int VERSION = 1;

    public String format = "askvinge-save";
    public int version = VERSION;
    public String level;
    public long tick;
    public boolean won;
    public int inputBits;
    public int[] slots;
    public int selected;
    public boolean hasSword;
    public List<String> journal = new ArrayList<>();
    public List<BodyState> bodies = new ArrayList<>();
    public List<TriggerState> triggers = new ArrayList<>();

    public static final class TriggerState {
        public String name;
        public boolean latched, active;
        public double loadKg;
    }

    public static final class BodyState {
        public int id;
        public double x, y, z, vx, vy, vz, airPeakZ;
        public boolean grounded, alive;
        public int supportId, heldBy;
        public String spaceId, surface, facing;
        // door
        public boolean hasDoor, open, locked;
        public int boltSide;
        // figure
        public boolean hasActor;
        public int health, attackCooldown, attackTick, invulnerable, stun, climbTicks, gripId, kbTicks, pushTicks;
        public int[] hitThisSwing;
        public double climbFromZ, climbToZ, climbToX, climbToY, kbVx, kbVy, stepDistance;
        public boolean useSpent;
        // enemy
        public boolean hasBrain;
        public String state;
        public int timer, patrolIndex, blocked, lostFor, phase, subStep, faceX, faceY, sidestep, afterRest, headSide, deathTimer;
        public int limb, limbTimer, limbCool, turnX, turnY, rests;
        public double aimX, aimY, chargeLeft, lastX, lastY, flyX0, flyY0, flyX1, flyY1, groundZ, flown;
        public boolean preferY, chargeHit, landHit;
    }

    public static WorldSnapshot take(World w, int inputBits) {
        WorldSnapshot s = new WorldSnapshot();
        s.level = w.name;
        s.tick = w.tick;
        s.won = w.won;
        s.inputBits = inputBits;
        Inventory inv = w.inventory;
        s.slots = inv.slots.clone();
        s.selected = inv.selected;
        s.hasSword = inv.hasSword;
        s.journal.addAll(inv.journal);
        for (Trigger t : w.triggers) {
            TriggerState ts = new TriggerState();
            ts.name = t.name;
            ts.latched = t.latched;
            ts.active = t.active;
            ts.loadKg = t.loadKg;
            s.triggers.add(ts);
        }
        for (Body b : w.bodies.values()) {
            BodyState o = new BodyState();
            o.id = b.id;
            o.x = b.x; o.y = b.y; o.z = b.z; o.vx = b.vx; o.vy = b.vy; o.vz = b.vz; o.airPeakZ = b.airPeakZ;
            o.grounded = b.grounded; o.alive = b.alive; o.supportId = b.supportId; o.heldBy = b.heldBy;
            o.spaceId = b.spaceId; o.surface = b.surface; o.facing = b.facing.name();
            if (b.door != null) {
                o.hasDoor = true;
                o.open = b.door.open; o.locked = b.door.locked; o.boltSide = b.door.boltSide;
            }
            Actor a = b.actor;
            if (a != null) {
                o.hasActor = true;
                o.health = a.health; o.attackCooldown = a.attackCooldown; o.attackTick = a.attackTick;
                o.invulnerable = a.invulnerable; o.stun = a.stun; o.climbTicks = a.climbTicks; o.gripId = a.gripId;
                o.kbTicks = a.kbTicks; o.pushTicks = a.pushTicks;
                o.hitThisSwing = a.hitThisSwing.stream().mapToInt(Integer::intValue).toArray();
                o.climbFromZ = a.climbFromZ; o.climbToZ = a.climbToZ; o.climbToX = a.climbToX; o.climbToY = a.climbToY;
                o.kbVx = a.kbVx; o.kbVy = a.kbVy; o.stepDistance = a.stepDistance; o.useSpent = a.useSpent;
            }
            Brain br = b.brain;
            if (br != null) {
                o.hasBrain = true;
                o.state = br.state.name(); o.timer = br.timer; o.patrolIndex = br.patrolIndex; o.blocked = br.blocked;
                o.lostFor = br.lostFor; o.phase = br.phase; o.subStep = br.subStep; o.faceX = br.faceX; o.faceY = br.faceY;
                o.sidestep = br.sidestep; o.afterRest = br.afterRest; o.headSide = br.headSide; o.deathTimer = br.deathTimer;
                o.aimX = br.aimX; o.aimY = br.aimY; o.chargeLeft = br.chargeLeft; o.lastX = br.lastX; o.lastY = br.lastY;
                o.preferY = br.preferY; o.chargeHit = br.chargeHit;
                o.limb = br.limb; o.limbTimer = br.limbTimer; o.limbCool = br.limbCool; o.turnX = br.turnX; o.turnY = br.turnY;
                o.flyX0 = br.flyX0; o.flyY0 = br.flyY0; o.flyX1 = br.flyX1; o.flyY1 = br.flyY1; o.groundZ = br.groundZ; o.flown = br.flown;
                o.rests = br.rests; o.landHit = br.landHit;
            }
            s.bodies.add(o);
        }
        return s;
    }

    /** Applies the saved state to a newly built world from the same level. */
    public void applyTo(World w) {
        if (bodies.size() != w.bodies.size()) {
            throw new IllegalStateException("the saved game does not fit the level: " + bodies.size() + " things against "
                + w.bodies.size());
        }
        w.tick = tick;
        w.won = won;
        Inventory inv = w.inventory;
        System.arraycopy(slots, 0, inv.slots, 0, Math.min(slots.length, inv.slots.length));
        inv.selected = selected;
        inv.hasSword = hasSword;
        inv.journal.clear();
        inv.journal.addAll(journal);
        for (TriggerState ts : triggers) {
            for (Trigger t : w.triggers) {
                if (t.name.equals(ts.name)) {
                    t.latched = ts.latched;
                    t.active = ts.active;
                    t.loadKg = ts.loadKg;
                }
            }
        }
        for (BodyState o : bodies) {
            Body b = w.bodies.get(o.id);
            if (b == null) throw new IllegalStateException("the saved game names a thing that is missing: " + o.id);
            b.x = o.x; b.y = o.y; b.z = o.z; b.vx = o.vx; b.vy = o.vy; b.vz = o.vz; b.airPeakZ = o.airPeakZ;
            b.grounded = o.grounded; b.alive = o.alive; b.supportId = o.supportId; b.heldBy = o.heldBy;
            b.spaceId = o.spaceId; b.surface = o.surface; b.facing = Dir8.valueOf(o.facing);
            if (b.door != null && o.hasDoor) {
                b.door.open = o.open; b.door.locked = o.locked; b.door.boltSide = o.boltSide;
            }
            Actor a = b.actor;
            if (a != null && o.hasActor) {
                a.health = o.health; a.attackCooldown = o.attackCooldown; a.attackTick = o.attackTick;
                a.invulnerable = o.invulnerable; a.stun = o.stun; a.climbTicks = o.climbTicks; a.gripId = o.gripId;
                a.kbTicks = o.kbTicks; a.pushTicks = o.pushTicks;
                a.hitThisSwing.clear();
                if (o.hitThisSwing != null) for (int id : o.hitThisSwing) a.hitThisSwing.add(id);
                a.climbFromZ = o.climbFromZ; a.climbToZ = o.climbToZ; a.climbToX = o.climbToX; a.climbToY = o.climbToY;
                a.kbVx = o.kbVx; a.kbVy = o.kbVy; a.stepDistance = o.stepDistance; a.useSpent = o.useSpent;
            }
            Brain br = b.brain;
            if (br != null && o.hasBrain) {
                br.state = Brain.State.valueOf(o.state); br.timer = o.timer; br.patrolIndex = o.patrolIndex;
                br.blocked = o.blocked; br.lostFor = o.lostFor; br.phase = o.phase; br.subStep = o.subStep;
                br.faceX = o.faceX; br.faceY = o.faceY; br.sidestep = o.sidestep; br.afterRest = o.afterRest;
                br.headSide = o.headSide; br.deathTimer = o.deathTimer; br.aimX = o.aimX; br.aimY = o.aimY;
                br.chargeLeft = o.chargeLeft; br.lastX = o.lastX; br.lastY = o.lastY; br.preferY = o.preferY;
                br.chargeHit = o.chargeHit;
                br.limb = o.limb; br.limbTimer = o.limbTimer; br.limbCool = o.limbCool; br.turnX = o.turnX; br.turnY = o.turnY;
                br.flyX0 = o.flyX0; br.flyY0 = o.flyY0; br.flyX1 = o.flyX1; br.flyY1 = o.flyY1; br.groundZ = o.groundZ; br.flown = o.flown;
                br.rests = o.rests; br.landHit = o.landHit;
            }
        }
    }

    /** A string that is equal for two worlds only if everything that can change is equal. */
    public String fingerprint() {
        StringBuilder sb = new StringBuilder();
        sb.append(tick).append('|').append(won).append('|').append(java.util.Arrays.toString(slots)).append('|')
            .append(selected).append(hasSword).append(journal.size());
        for (TriggerState t : triggers) sb.append('|').append(t.name).append(t.latched).append(t.active).append(t.loadKg);
        for (BodyState o : bodies) {
            sb.append('\n').append(o.id).append(',').append(Double.doubleToLongBits(o.x)).append(',')
                .append(Double.doubleToLongBits(o.y)).append(',').append(Double.doubleToLongBits(o.z)).append(',')
                .append(Double.doubleToLongBits(o.vz)).append(',').append(o.alive).append(o.grounded).append(o.heldBy)
                .append(',').append(o.spaceId).append(',').append(o.facing).append(',').append(o.open).append(o.locked)
                .append(',').append(o.health).append(',').append(o.attackTick).append(',').append(o.invulnerable)
                .append(',').append(o.state).append(',').append(o.timer).append(',').append(o.phase)
                .append(',').append(o.limb).append(',').append(o.limbTimer).append(',').append(o.limbCool)
                .append(',').append(Double.doubleToLongBits(o.flown)).append(',').append(o.rests);
        }
        return sb.toString();
    }
}
