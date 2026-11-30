package org.entos.fairlight.scene;

import org.entos.fairlight.core.model.DaySettings;
import org.entos.fairlight.core.model.WeatherSettings;
import org.entos.fairlight.core.model.World;

/** Works out the light and sky for a moment from the world clock and weather. Deterministic. */
public final class EnvironmentBuilder {
    /** Key frames over the day: hour, sky top, sky horizon, sky light r, g, b. */
    private static final double[][] KEYS = {
        { 0, 0x070b1c, 0x141a34, 0.14, 0.17, 0.32 },
        { 4.5, 0x070b1c, 0x141a34, 0.14, 0.17, 0.32 },
        { 5.5, 0x1e2550, 0x7a4a5a, 0.22, 0.20, 0.32 },
        { 6.5, 0x3e5a96, 0xe0a070, 0.36, 0.33, 0.40 },
        { 8, 0x4a7cc0, 0xb8d0e0, 0.45, 0.49, 0.58 },
        { 12, 0x4680c4, 0xa8cce6, 0.48, 0.52, 0.60 },
        { 16, 0x4a7ab8, 0xc0d0d8, 0.46, 0.48, 0.55 },
        { 18, 0x3c4c8c, 0xe8a868, 0.40, 0.35, 0.40 },
        { 19.3, 0x262a60, 0xc06850, 0.27, 0.22, 0.32 },
        { 20.5, 0x111633, 0x3a2a48, 0.16, 0.17, 0.32 },
        { 24, 0x070b1c, 0x141a34, 0.14, 0.17, 0.32 } };

    private EnvironmentBuilder() { }

    public static Environment build(World w) { return build(w.day, w.weather, w.tick); }

    public static Environment build(DaySettings day, WeatherSettings weather, long tick) {
        Environment e = new Environment();
        e.tick = tick;
        double hour = day.hour(tick);
        e.hour = hour;
        // continuous game hours, for weather that changes over days
        double hours = Double.isNaN(day.fixedHour()) ? day.startHour() + 24.0 * tick / (Math.max(1, day.realMinutesPerDay()) * 3600)
            : day.fixedHour();
        int i = 0;
        while (i < KEYS.length - 2 && KEYS[i + 1][0] <= hour) i++;
        double[] a = KEYS[i], b = KEYS[i + 1];
        double t = (hour - a[0]) / (b[0] - a[0]);
        e.skyTop = mixRgb((int) a[1], (int) b[1], t);
        e.skyBottom = mixRgb((int) a[2], (int) b[2], t);
        for (int c = 0; c < 3; c++) e.skyLight[c] = (float) (a[3 + c] + (b[3 + c] - a[3 + c]) * t);

        // weather: smooth noise over game hours
        e.cloud = 0;
        e.rain = 0;
        if (weather.rain() > 0 || weather.cloud() > 0) {
            double n1 = Noise.smooth1(hours / 3.0, weather.seed()), n2 = Noise.smooth1(hours / 5.0, weather.seed() * 31 + 7);
            e.rain = clamp((n1 - (1 - weather.rain())) / 0.12);
            e.cloud = Math.max(e.rain, clamp((n2 - (1 - weather.cloud())) / 0.2));
        }
        double wind = 0.4 + 0.6 * Noise.smooth1(hours / 2.0, weather.seed() * 17 + 3);
        e.windX = -0.6 * wind;
        e.windY = 0.35 * wind;

        // sun: rises in the east (+x) at six, stands in the south (+y) at noon, sets in the west at six
        double theta = Math.PI * (hour - 6) / 12;
        double elev = 1.15 * StrictMath.sin(theta);
        if (elev > 0) {
            double ce = StrictMath.cos(elev);
            e.lightDir = new double[] { ce * StrictMath.cos(theta), ce * StrictMath.sin(theta), StrictMath.sin(elev) };
            double k = clamp(elev * 3) * 0.66, warm = clamp(elev / 0.55);
            e.direct = new float[] { (float) k, (float) (k * (0.55 + 0.40 * warm)), (float) (k * (0.32 + 0.54 * warm)) };
            e.shadow = 0.5 * clamp(elev * 4);
        } else {
            // the moon, pale blue; it keeps to the viewer's side of the sky, so the faces we see catch its light all night
            double me = -elev * 0.8, phi = theta - Math.PI;
            double mx = 0.45 + 0.25 * StrictMath.cos(phi), my = 0.45 + 0.25 * StrictMath.sin(phi), mz = Math.max(0.35, StrictMath.sin(me) + 0.2);
            double ml = Math.sqrt(mx * mx + my * my + mz * mz);
            e.lightDir = new double[] { mx / ml, my / ml, mz / ml };
            double k = clamp(-elev * 3) * 0.55;
            e.direct = new float[] { (float) (k * 0.62), (float) (k * 0.74), (float) k };
            e.shadow = 0.45 * clamp(-elev * 3);
            e.stars = hour < 5 || hour > 19.8;
        }
        e.night = clamp((0.30 - lum(e.skyLight)) / 0.18);
        double dim = 1 - 0.30 * e.cloud - 0.15 * e.rain;
        for (int c = 0; c < 3; c++) {
            e.skyLight[c] *= (float) dim;
            e.direct[c] *= (float) (1 - 0.8 * e.cloud);
        }
        e.shadow *= 1 - 0.85 * e.cloud;
        if (e.cloud > 0) {
            e.skyTop = mixRgb(e.skyTop, greyOf(e.skyTop), e.cloud * 0.8);
            e.skyBottom = mixRgb(e.skyBottom, greyOf(e.skyBottom), e.cloud * 0.8);
        }
        // ground mist is thickest at night and dawn
        e.mist = 0.35 + 0.65 * clamp(1 - Math.abs(((hour + 18) % 24) - 6) / 6.0 * 1.2) + 0.3 * e.rain;
        e.mist = Math.min(1, e.mist);
        return e;
    }

    /** Plain daylight, for the editor overview and for pictures without a clock. */
    public static Environment daylight(long tick) {
        Environment e = build(DaySettings.fixed(13), WeatherSettings.CLEAR, tick);
        e.mist = 0;
        return e;
    }

    public static double lum(float[] c) { return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]; }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    private static int greyOf(int rgb) {
        int l = ((rgb >> 16 & 255) * 3 + (rgb >> 8 & 255) * 6 + (rgb & 255)) / 10;
        l = (int) (l * 0.85 + 30);
        return l << 16 | l << 8 | l;
    }

    public static int mixRgb(int a, int b, double t) {
        int r = (int) Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = (int) Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = (int) Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }
}
