package org.entos.fairlight.core.model;

/** En fiendes tillstånd. Reglerna ligger i core.sim.Ai. */
public final class Brain {
    public enum State { IDLE, ALERT, CHASE, ATTACK, RETURN, DEAD,
                        // drakens egna tillstånd
                        SLEEP, AIM, INHALE, FIRE, REST, TURN, CROUCH, CHARGE, STUNNED }

    public State state = State.IDLE;
    /** Steg i nuvarande tillstånd. */
    public int timer;
    /** Hemplats och ronding. */
    public double homeX, homeY;
    public double[] patrol = new double[0];
    public int patrolIndex;
    /** Låst mål eller riktning. */
    public double aimX, aimY;
    public double chargeLeft;
    /** Steg i rad som rörelsen varit blockerad. */
    public int blocked;
    public boolean preferY;
    /** Steg sedan figuren senast syntes. */
    public int lostFor;
    /** Drakens skede, 0 = sover, 1 = eld, 2 = raseri. */
    public int phase;
    public int subStep;
    /** Drakens huvud är en egen låda. */
    public int headId = -1;
    public boolean chargeHit;
    /** 0 om huvudet ligger rakt fram, annars +1 eller -1 för den sida det ligger intill kroppen. */
    public int headSide;
    /** Riktning figuren är vänd för sin synkägla och sina hugg. */
    public int faceX, faceY = 1;
    public int sidestep;
    public double lastX, lastY;
    /** I skede 2: 0 om nästa steg efter vilan är en eldstöt, 1 om det är en ny vändning. */
    public int afterRest;
    /** Steg kvar tills segern räknas efter drakens död. */
    public int deathTimer = -1;

    public Brain(double homeX, double homeY) {
        this.homeX = homeX;
        this.homeY = homeY;
    }
}
