package org.entos.fairlight.core.model;

/** What makes a body a figure: health and the combat timers. */
public final class Actor {
    public int health;
    public int maxHealth;
    /** True for the player. */
    public boolean player;
    /** Ticks left until the next swing may start. */
    public int attackCooldown;
    /** Ticks into the current swing, or -1. */
    public int attackTick = -1;
    /** Targets already hit by the current swing. */
    public final java.util.Set<Integer> hitThisSwing = new java.util.TreeSet<>();
    /** Ticks left before it can be hurt again. */
    public int invulnerable;
    /** Ticks left stunned after a hit. */
    public int stun;
    /** Ticks left of the current climb, or 0. */
    public int climbTicks;
    public double climbFromZ, climbToZ, climbToX, climbToY;
    /** The body the figure has gripped, or -1. */
    public int gripId = -1;
    /** Knockback after a hit: ticks left and speed. */
    public int kbTicks;
    public double kbVx, kbVy;
    /** True when the Use button has already done something and must be released before it can grip. */
    public boolean useSpent;
    public int pushTicks;
    /** Distance walked since the last footstep event. */
    public double stepDistance;

    public Actor(int health, boolean player) {
        this.health = health;
        this.maxHealth = health;
        this.player = player;
    }
}
