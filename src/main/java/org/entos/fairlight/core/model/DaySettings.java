package org.entos.fairlight.core.model;

/**
 * The in-game clock. The hour is derived from the world tick, so saved games and replays
 * get the right time without storing it.
 *
 * @param startHour         hour of day at tick 0
 * @param realMinutesPerDay how many real minutes a whole in-game day takes
 * @param fixedHour         a fixed hour, or NaN for a running clock
 */
public record DaySettings(double startHour, double realMinutesPerDay, double fixedHour) {
    public static final DaySettings DEFAULT = new DaySettings(15, 72, Double.NaN);

    public static DaySettings fixed(double hour) { return new DaySettings(hour, 72, hour); }

    /** Hour of day in [0, 24) at a given tick (60 ticks per second). */
    public double hour(long tick) {
        if (!Double.isNaN(fixedHour)) return ((fixedHour % 24) + 24) % 24;
        double ticksPerDay = Math.max(1, realMinutesPerDay) * 60 * 60;
        double h = startHour + 24.0 * tick / ticksPerDay;
        return ((h % 24) + 24) % 24;
    }
}
