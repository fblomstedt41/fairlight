package org.entos.fairlight.core.model;

/** An enemy's state. The rules are in core.sim.Ai. */
public final class Brain {
    public enum State { IDLE, ALERT, CHASE, ATTACK, RETURN, DEAD,
                        // the dragon's own states
                        SLEEP, AIM, INHALE, FIRE, REST, TURN, CROUCH, CHARGE, STUNNED,
                        // the dragon's flight: takes off, hovers and picks a line, flies over and burns, lands
                        TAKEOFF, HOVER, STRAFE, LAND }

    public State state = State.IDLE;
    /** Ticks in the current state. */
    public int timer;
    /** Home position and patrol round. */
    public double homeX, homeY;
    public double[] patrol = new double[0];
    public int patrolIndex;
    /** Locked target or direction. */
    public double aimX, aimY;
    public double chargeLeft;
    /** Ticks in a row the movement has been blocked. */
    public int blocked;
    public boolean preferY;
    /** Ticks since the player was last seen. */
    public int lostFor;
    /** The dragon's phase: 0 = asleep, 1 = fire, 2 = rage. */
    public int phase;
    public int subStep;
    /** The dragon's head is a body of its own. */
    public int headId = -1;
    public boolean chargeHit;
    /** 0 if the head lies straight ahead, otherwise +1 or -1 for the side of the body it lies against. */
    public int headSide;
    /** The direction the figure faces for its cone of sight and its blows. */
    public int faceX, faceY = 1;
    public int sidestep;
    public double lastX, lastY;
    /** In phase 2: 0 if the next move after the rest is a burst of fire, 1 if it is another turn. */
    public int afterRest;
    /** Ticks left after the dragon's death until the victory counts. */
    public int deathTimer = -1;
    /** The dragon's claw or tail blow, beside its main state: 0 none, 1 claw, 2 tail. */
    public int limb;
    /** Ticks into the blow; the blow lands when the windup is over. */
    public int limbTimer;
    /** Ticks before the next blow may start. */
    public int limbCool;
    /** The direction a turning dragon has chosen halfway through the turn; 0, 0 while undecided. */
    public int turnX, turnY;
    /** The dragon's flight: the line it flies along (from, to), the ground it rose from, and how far along the line it is. */
    public double flyX0, flyY0, flyX1, flyY1, groundZ, flown;
    /** Rests since waking; in its first phase the dragon flies after every second one. */
    public int rests;
    /** True once a landing has struck the player, so it strikes only once. */
    public boolean landHit;

    public Brain(double homeX, double homeY) {
        this.homeX = homeX;
        this.homeY = homeY;
    }
}
