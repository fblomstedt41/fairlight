package org.entos.fairlight.core.def;

/** The game's numbers in one place. All times in seconds, distances in squares. */
public final class Rules {
    public static final int TICKS_PER_SECOND = 60;
    public static final double DT = 1.0 / TICKS_PER_SECOND;

    public double gravity = 20.8;
    public double walkSpeed = 2.5;
    public double runSpeed = 4.5;
    /** Upward speed of a jump. Gives a jump 0.6 high with the gravity above. */
    public double jumpSpeed = 5.0;
    public double jumpSpeedLoaded = 4.08;
    public double stepHeight = 0.25;
    public double climbHeight = 1.0;
    public double climbHeightLoaded = 0.75;
    public double climbSeconds = 0.5;

    public double pickupMaxKg = 10;
    public double carryMaxKg = 25;
    public double loadedKg = 12.5;
    public double pushMaxKg = 100;
    public double pushSpeedLight = 1.5;
    public double pushSpeedHeavy = 0.8;
    public double pushHeavyFromKg = 50;
    public double reach = 0.6;
    public double reachUp = 1.25;

    public int playerHealth = 20;
    public double attackReach = 0.9;
    public int attackDamage = 2;
    public double attackSeconds = 0.5;
    public double attackHitAt = 0.15;
    public double invulnerableSeconds = 0.8;
    public double knockback = 3.0;

    public double fallSafe = 1.0;
    public double fallDamagePerUnit = 4;
    public double fallFatal = 6.0;
    public int wellHealsTo = 10;

    /** Margin before a body changes space. */
    public double membershipMargin = 0.25;
    public double membershipMarginZ = 0.125;

    public static int ticks(double seconds) {
        return (int) Math.round(seconds * TICKS_PER_SECOND);
    }
}
