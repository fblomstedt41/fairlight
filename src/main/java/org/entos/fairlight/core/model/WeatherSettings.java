package org.entos.fairlight.core.model;

/**
 * How often it rains and how cloudy it gets outdoors. The actual weather at a given hour is
 * smooth noise over game hours from the seed, so it is the same in every replay.
 *
 * @param seed  noise seed
 * @param rain  share of time it rains, 0..1
 * @param cloud share of time it is overcast, 0..1
 */
public record WeatherSettings(long seed, double rain, double cloud) {
    public static final WeatherSettings DEFAULT = new WeatherSettings(7, 0.3, 0.4);
    public static final WeatherSettings CLEAR = new WeatherSettings(0, 0, 0);
}
