package org.entos.fairlight.core.model;

/** Det som gör en låda till en figur: hälsa och stridens klockor. */
public final class Actor {
    public int health;
    public int maxHealth;
    /** Sant för spelaren. */
    public boolean player;
    /** Steg kvar tills nästa hugg får börja. */
    public int attackCooldown;
    /** Steg in i pågående hugg, eller -1. */
    public int attackTick = -1;
    /** Mål som redan träffats av pågående hugg. */
    public final java.util.Set<Integer> hitThisSwing = new java.util.TreeSet<>();
    /** Steg kvar utan att kunna skadas igen. */
    public int invulnerable;
    /** Steg kvar som omtöcknad efter en träff. */
    public int stun;
    /** Steg kvar av pågående klättring, eller 0. */
    public int climbTicks;
    public double climbFromZ, climbToZ, climbToX, climbToY;
    /** Lådan som figuren håller grepp om, eller -1. */
    public int gripId = -1;
    /** Knuff bakåt efter en träff: steg kvar och fart. */
    public int kbTicks;
    public double kbVx, kbVy;
    /** Sant när Använd-knappen redan gjort något och måste släppas innan den kan greppa. */
    public boolean useSpent;
    public int pushTicks;
    /** Steg sedan senaste fotsteg-händelse. */
    public double stepDistance;

    public Actor(int health, boolean player) {
        this.health = health;
        this.maxHealth = health;
        this.player = player;
    }
}
