package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Catalog.Dragon;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Brain.State;

/** Where the dragon's claw and tail reach, and when it can use them. The blows themselves are in Ai. */
public final class DragonReach {
    private DragonReach() { }

    /** True while the dragon stands with its head up, when it can strike with claw and tail. */
    public static boolean headUp(Brain br) {
        return br.state == State.AIM || br.state == State.INHALE || br.state == State.FIRE || br.state == State.TURN;
    }

    /** The space in front of the body that the claw sweeps. */
    public static Bounds3D clawZone(Body d) {
        Brain br = d.brain;
        int s = br.faceX + br.faceY;
        double near = d.sx / 2 * s, far = (d.sx / 2 + Dragon.CLAW_REACH) * s, half = Dragon.CLAW_HALF_WIDTH;
        double u0 = Math.min(near, far), u1 = Math.max(near, far);
        return br.faceX != 0
            ? new Bounds3D(d.x + u0, d.y - half, d.z, d.x + u1, d.y + half, d.z + Dragon.CLAW_HEIGHT)
            : new Bounds3D(d.x - half, d.y + u0, d.z, d.x + half, d.y + u1, d.z + Dragon.CLAW_HEIGHT);
    }

    public static boolean inClaw(Body d, Body p) { return clawZone(d).intersects(p.bounds(), 1e-6); }

    /** True if the player stands behind the body, within reach of the tail. */
    public static boolean inTail(Body d, Body p) {
        Brain br = d.brain;
        double dx = p.x - d.x, dy = p.y - d.y;
        return dx * br.faceX + dy * br.faceY < -Dragon.TAIL_BEHIND && Math.sqrt(dx * dx + dy * dy) <= Dragon.TAIL_RADIUS + d.sx / 2
            && Math.abs(p.z - d.z) < Dragon.CLAW_HEIGHT;
    }
}
