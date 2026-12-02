package org.entos.fairlight.audio;

import org.entos.fairlight.audio.dsp.Dsp;
import org.entos.fairlight.audio.dsp.Dsp.Colour;
import org.entos.fairlight.audio.dsp.Dsp.Mode;
import org.entos.fairlight.audio.dsp.Dsp.Pass;
import org.entos.fairlight.audio.dsp.Dsp.Rng;
import org.entos.fairlight.audio.dsp.Dsp.Wave;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import static org.entos.fairlight.audio.dsp.Dsp.*;

/**
 * Every sound in the game, worked out from what makes that sound in the world: a struck iron plate rings with
 * its own uneven overtones, wood knocks with a few short resonances, flesh thuds low, a roar is a throat shaping a
 * rough tone. Many sounds come in several variants so repeats do not sound alike. All are made at start-up,
 * the same every time. See docs/SOUND.md.
 */
public final class SoundBank {
    /** What a sound is, for checking it against what it stands for. */
    public enum Kind { STEP, RING, IRON, WOOD, STONE, FLESH, SCALE, GLASS, SOFT, PAPER, SCRAPE, WHOOSH, VOICE, ROAR, FIRE, MECHANISM, WATER, HEAVY, MUSIC, AMBIENCE }

    public record Info(Kind kind, String what, double db) { }

    private final Map<String, short[][]> cues = new TreeMap<>();
    private final Map<String, Info> info = new LinkedHashMap<>();

    // overtone ratios of struck things
    private static final double[] PLATE = { 1.0, 1.59, 2.14, 2.30, 2.65, 2.92, 3.16, 3.50, 4.15, 4.80 };
    private static final double[] BLADE = { 1.0, 2.756, 5.404, 8.933 };
    private static final double[] ANVIL = { 1.0, 2.0, 2.41, 3.0, 4.18, 5.43 };
    private static final double[] WOODEN = { 1.0, 1.48, 2.32, 3.61, 4.4 };
    private static final double[] GLASSY = { 1.0, 2.32, 4.25, 6.63 };
    private static final double[] GRATE = { 1.0, 1.47, 2.09, 2.56, 3.19, 3.93, 4.51 };
    private static final double[] BELL = { 0.5, 1.0, 1.19, 1.5, 2.0, 2.52, 3.0 };
    private static final double[] LINK = { 1.0, 1.53, 2.27 };

    public SoundBank() {
        steps();
        movement();
        things();
        doors();
        combat();
        dragon();
        music();
        ambience();
    }

    // ---- what is here --------------------------------------------------------------------

    /** The first variant of a sound, or null. */
    public short[] get(String name) {
        short[][] v = cues.get(name);
        return v == null ? null : v[0];
    }

    /** All variants of a sound, or null. */
    public short[][] variants(String name) { return cues.get(name); }

    /** The first variant of every sound, by name. */
    public Map<String, short[]> all() {
        Map<String, short[]> m = new TreeMap<>();
        for (var e : cues.entrySet()) m.put(e.getKey(), e.getValue()[0]);
        return Collections.unmodifiableMap(m);
    }

    public Info info(String name) { return info.get(name); }

    public static int rate() { return RATE; }

    // ---- building ---------------------------------------------------------------------------

    private interface Maker { float[] make(long seed, int variant); }

    /** Makes a sound (and its variants) at a loudness, removes any offset and softens its ends. */
    private void put(String name, Kind kind, String what, int variants, double db, Maker m) {
        short[][] v = new short[variants][];
        for (int i = 0; i < variants; i++) {
            long seed = name.hashCode() * 31L + i * 7919L;
            float[] x = hp(m.make(seed, i), 25);
            // the fade in is short so a blow keeps its edge; it only rounds the very first samples
            v[i] = pcm(fade(level(x, db), 0.4, 6));
        }
        cues.put(name, v);
        info.put(name, new Info(kind, what, db));
    }

    private static double vary(long seed, double spread) { return 1 + (new Rng(seed + 3).next() - 0.5) * 2 * spread; }

    // a low, short body: something heavy meeting something
    private static float[] thump(long seed, double hz, double ms) {
        float[] body = ad(osc(Wave.SINE, ms, glide(hz, hz * 0.7, ms)), 1, ms);
        float[] earth = ad(lp(noise(seed, ms, Colour.BROWN), hz * 3), 0.5, ms * 0.7);
        return mix(body, earth, 0, 0.8);
    }

    // mail and small plates shifting: a few small iron rings touching
    private static float[] mail(long seed, double ms, int count, double gain) {
        return grains(seed, ms, count, ms * 0.7, (r, i) -> gain(modal(seed + 40 + i, 70, modes(r.between(1500, 2500), LINK, 60, 0.6), 0.2, 3500), r.between(0.3, 1) * gain));
    }

    // a sharp tap: noise through a band, very short
    private static float[] tap(long seed, double hz, double q, double ms) {
        return ad(band(noise(seed, ms * 3 + 5, Colour.WHITE), hz, q), 0.2, ms);
    }

    private static float[] grit(long seed, double ms, int count, double lowHz) {
        return grains(seed, ms, count, ms * 0.8, (r, i) -> gain(tap(seed + i * 13, r.between(lowHz, lowHz * 2.2), 2.5, r.between(3, 8)), r.between(0.3, 1)));
    }

    private static float[] wood(long seed, double base, double ms) { return modal(seed, ms, modes(base, WOODEN, ms, 0.6), 2, 2200); }

    private static float[] iron(long seed, double base, double ms) { return modal(seed, ms * 1.15, modes(base, PLATE, ms, 0.35), 0.6, 5200); }

    private static float[] blade(long seed, double base, double ms) { return modal(seed, ms * 1.1, modes(base, BLADE, ms, 0.5), 0.4, 6500); }

    // a breath or a short cry, shaped by vowel formants; voiced adds a throat tone at f0
    private static float[] voice(long seed, double ms, double f0a, double f0b, double[][] vowel, double voiced) {
        float[] tone = osc(Wave.SAW, ms, glide(f0a, f0b, ms));
        float[] air = noise(seed, ms, Colour.PINK);
        float[] src = new float[tone.length];
        for (int i = 0; i < src.length; i++) src[i] = (float) (tone[i] * voiced + air[i] * (1 - voiced) * 1.6);
        return formants(src, vowel);
    }

    private static final double[][] UH = { { 650, 5, 1.0 }, { 1150, 6, 0.6 }, { 2700, 8, 0.25 } };
    private static final double[][] HM = { { 450, 4, 1.0 }, { 1000, 5, 0.4 }, { 2400, 8, 0.15 } };

    // a roar: a rough, jittering tone with a subharmonic, through a large throat
    private static float[] roar(long seed, double ms, double f0a, double f0peak, double f0b, double rough) {
        Rng r = new Rng(seed);
        double[] jitter = new double[(int) (ms / 10) + 2];
        for (int i = 0; i < jitter.length; i++) jitter[i] = (r.next() - 0.5) * 0.06;
        double len = ms / 1000;
        java.util.function.DoubleUnaryOperator f0 = t -> {
            double p = t / len, base = p < 0.35 ? f0a + (f0peak - f0a) * (p / 0.35) : f0peak + (f0b - f0peak) * ((p - 0.35) / 0.65);
            int k = (int) (t * 100);
            return base * (1 + jitter[Math.min(jitter.length - 1, k)]);
        };
        float[] main = osc(Wave.SAW, ms, f0), sub = osc(Wave.SAW, ms, t -> f0.applyAsDouble(t) / 2), air = noise(seed + 1, ms, Colour.PINK);
        float[] src = new float[main.length];
        for (int i = 0; i < src.length; i++) src[i] = (float) (main[i] + 0.6 * sub[i] + rough * 1.4 * air[i]);
        float[] throat = formantsGliding(src, ms, new double[][] { { 300, 420, 3, 1.0 }, { 720, 900, 4, 0.8 }, { 1450, 1700, 5, 0.4 }, { 2600, 2600, 6, 0.18 } });
        return lp(warm(ad(throat, ms * 0.12, ms), 2.4), 3600);
    }

    // a great wing beat: air pushed down
    private static float[] wingBeat(long seed, double ms) {
        float[] air = ad(lp(noise(seed, ms, Colour.PINK), 420), ms * 0.25, ms);
        return mix(air, thump(seed + 1, 55, ms * 0.8), 0, 0.5);
    }

    // crackle of burning things
    private static float[] crackle(long seed, double ms, int count) {
        return grains(seed, ms, count, ms * 0.95, (r, i) -> gain(tap(seed + i * 31, r.between(1500, 5500), 1.5, r.between(2, 10)), Math.pow(r.next(), 2)));
    }

    // a smooth random curve between 0 and 1, changing about rateHz times a second
    private static java.util.function.DoubleUnaryOperator drift(long seed, double rateHz) {
        Rng r = new Rng(seed);
        double[] pts = new double[64];
        for (int i = 0; i < pts.length; i++) pts[i] = r.next();
        return t -> {
            double x = t * rateHz, f = x - Math.floor(x);
            int a = (int) Math.floor(x) % pts.length, b = (a + 1) % pts.length;
            double s = f * f * (3 - 2 * f);
            return pts[a] * (1 - s) + pts[b] * s;
        };
    }

    // ---- steps -------------------------------------------------------------------------------

    private void steps() {
        put("step_stone", Kind.STEP, "Leather boot on stone: a heel click, a low knock and a scuff of the toe", 6, -24, (s, v) -> {
            double k = vary(s, 0.06);
            float[] x = gain(tap(s, 1500 * k, 1.1, 14), 0.55);
            x = mix(x, thump(s + 1, 105 * k, 60), 0, 0.8);
            return mix(x, ad(band(noise(s + 2, 60, Colour.PINK), 2300 * k, 0.9), 4, 30), 55, 0.15);
        });
        put("step_cobble", Kind.STEP, "Boot on cobbles: a knock on round stones with a little grit", 6, -24, (s, v) -> {
            double k = vary(s, 0.06);
            float[] x = mix(gain(tap(s, 1700 * k, 1.0, 16), 0.55), thump(s + 1, 95 * k, 65), 0, 0.7);
            return mix(x, grit(s + 2, 50, 4, 1800), 10, 0.2);
        });
        put("step_wood", Kind.STEP, "Boot on floor planks: a hollow knock, now and then a creak", 6, -24, (s, v) -> {
            double k = vary(s, 0.07);
            float[] x = wood(s, 150 * k, 110);
            x = mix(x, thump(s + 1, 90 * k, 70), 0, 0.5);
            if (v == 3) x = mix(x, creak(s + 4, 140, 60, 110), 30, 0.25);
            return mix(x, ad(bp(noise(s + 2, 50, Colour.PINK), 2600, 1), 3, 25), 60, 0.15);
        });
        put("step_grass", Kind.STEP, "Foot through grass: a soft swish of blades and a muffled thud", 6, -26, (s, v) -> {
            double k = vary(s, 0.08);
            float[] swish = ad(filter(noise(s, 160, Colour.PINK), Pass.BAND, glide(900 * k, 2400 * k, 120), 0.7, 0), 15, 110);
            float[] x = mix(swish, thump(s + 1, 75, 55), 0, 0.45);
            return mix(x, grit(s + 2, 60, 3, 3500), 20, 0.12);
        });
        put("step_dirt", Kind.STEP, "Boot on packed dirt and small stones: a dull thud and gravel", 6, -24, (s, v) -> {
            double k = vary(s, 0.07);
            float[] x = ad(lp(noise(s, 90, Colour.BROWN), 650 * k), 1, 75);
            x = mix(x, thump(s + 1, 85 * k, 55), 0, 0.5);
            return mix(x, grit(s + 2, 50, 6, 1500), 5, 0.2);
        });
        put("step_earth", Kind.STEP, "Foot on damp earth in the cellar: a soft, low thud", 6, -25, (s, v) -> {
            double k = vary(s, 0.07);
            float[] x = ad(lp(noise(s, 110, Colour.BROWN), 380 * k), 3, 95);
            return mix(x, thump(s + 1, 70 * k, 70), 0, 0.6);
        });
        put("step_ash", Kind.STEP, "Foot in ash and burnt crust: a crisp crunch over a soft puff", 6, -25, (s, v) -> {
            float[] crunch = grains(s, 90, 14, 70, (r, i) -> gain(hp(tap(s + i * 7, r.between(1200, 2600), 1.2, r.between(1.5, 5)), 900), r.between(0.3, 1)));
            float[] puff = ad(lp(noise(s + 1, 140, Colour.PINK), 1100), 10, 120);
            return mix(mix(crunch, puff, 0, 0.5), thump(s + 2, 70, 50), 0, 0.3);
        });
        put("step_armour", Kind.STEP, "An ash soldier's step: boot on stone and the jingle of mail and plates", 4, -26, (s, v) -> {
            float[] x = mix(gain(tap(s, 1500, 1.0, 14), 0.5), thump(s + 1, 95, 60), 0, 0.8);
            return mix(x, mail(s + 2, 90, 4, 0.5), 8, 0.2);
        });
        put("step_paw", Kind.STEP, "A hound's paw: a soft pad and a click of claws", 4, -30, (s, v) -> {
            float[] pad = ad(lp(noise(s, 50, Colour.BROWN), 500), 1, 35);
            return mix(pad, gain(tap(s + 1, 3600, 2, 4), 0.25), 8, 1);
        });
    }

    // the creak of a hinge or a board: wood that sticks and slips, many little catches in a row
    private static float[] creak(long seed, double ms, double rateA, double rateB) {
        Rng r = new Rng(seed);
        float[] pulses = new float[n(ms)];
        double t = 0;
        while (t < ms / 1000) {
            int i = n(t * 1000);
            if (i < pulses.length) pulses[i] = (float) r.between(0.5, 1.0);
            double rate = rateA + (rateB - rateA) * (t / (ms / 1000));
            t += 1 / (rate * r.between(0.85, 1.15));
        }
        float[] body = formants(pulses, new double[][] { { 640, 9, 1.0 }, { 1380, 12, 0.6 }, { 2600, 14, 0.3 } });
        return ad(body, ms * 0.2, ms);
    }

    // ---- movement ------------------------------------------------------------------------------

    private void movement() {
        put("jump", Kind.SOFT, "A jump: cloth swishing upward and a short breath out", 2, -24, (s, v) -> {
            float[] cloth = ad(filter(noise(s, 160, Colour.PINK), Pass.BAND, glide(600, 1700, 140), 0.8, 0), 20, 130);
            return mix(cloth, ad(voice(s + 1, 110, 230, 230, UH, 0.15), 10, 80), 0, 0.5);
        });
        for (String surface : new String[] { "stone", "wood", "soft" }) {
            put("land_" + surface, Kind.STEP, "Landing on both feet on " + surface + ": two quick knocks, heavier than a step", 3, -21, (s, v) -> {
                float[] one = surface.equals("wood") ? mix(wood(s, 140, 120), thump(s + 1, 85, 80), 0, 0.6)
                    : surface.equals("soft") ? mix(ad(lp(noise(s, 120, Colour.BROWN), 450), 2, 100), thump(s + 1, 75, 80), 0, 0.6)
                    : mix(gain(tap(s, 1900, 1, 14), 0.5), thump(s + 1, 95, 80), 0, 0.8);
                return mix(one, gain(one, 0.7), 25, 1);
            });
        }
        put("land_hard", Kind.HEAVY, "A hard fall: the whole body hits the ground, gear rattles, a grunt of pain", 2, -16, (s, v) -> {
            float[] x = mix(thump(s, 72, 220), ad(lp(noise(s + 1, 260, Colour.BROWN), 300), 2, 220), 0, 0.8);
            x = mix(x, ad(bp(noise(s + 2, 100, Colour.PINK), 1500, 1), 1, 60), 0, 0.35);
            return mix(x, ad(voice(s + 3, 220, 220, 170, UH, 0.55), 15, 180), 40, 0.4);
        });
        put("climb", Kind.SOFT, "Pulling up over a ledge: two hands slap the stone, cloth rustles, a breath of effort", 2, -21, (s, v) -> {
            float[] slap = ad(band(noise(s, 60, Colour.PINK), 1300, 1), 0.5, 25);
            float[] x = mix(slap, slap, 140, 0.8);
            x = mix(x, ad(lp(filter(noise(s + 1, 320, Colour.PINK), Pass.BAND, glide(900, 1800, 300), 0.8, 0), 3000), 60, 260), 40, 0.35);
            return mix(x, ad(voice(s + 2, 260, 200, 180, HM, 0.4), 40, 220), 60, 0.45);
        });
        put("scrape_wood", Kind.SCRAPE, "A wooden crate or barrel dragged over stone: wood catching and slipping, with grit", 3, -20, (s, v) -> {
            float[] x = creak(s, 420, 45, 70);
            x = mix(x, ad(band(noise(s + 1, 420, Colour.PINK), 1500, 1.2), 60, 380), 0, 0.3);
            return mix(x, ad(lp(noise(s + 2, 420, Colour.BROWN), 300), 40, 380), 0, 0.35);
        });
        put("scrape_stone", Kind.SCRAPE, "A stone block pushed over stone: a low grinding rumble with crumbling grit", 3, -19, (s, v) -> {
            float[] grind = ad(lp(noise(s, 450, Colour.BROWN), 420), 70, 400);
            grind = shape(grind, t -> 0.7 + 0.3 * drift(s + 1, 14).applyAsDouble(t));
            return mix(grind, grit(s + 2, 420, 22, 1800), 20, 0.25);
        });
        put("scrape_metal", Kind.SCRAPE, "Iron dragged over stone: a harsh scrape with a faint squeal", 2, -21, (s, v) -> {
            float[] x = ad(lp(filter(noise(s, 380, Colour.WHITE), Pass.BAND, 3400, 4, 0), 6000), 30, 340);
            x = shape(x, t -> 0.6 + 0.4 * drift(s + 1, 22).applyAsDouble(t));
            return mix(x, ad(osc(Wave.SINE, 380, t -> 2100 + 60 * Math.sin(t * 9)), 80, 300), 0, 0.06);
        });
    }

    // ---- things --------------------------------------------------------------------------------

    private static float[] rustle(long seed, double ms, int count, double lowHz, double highHz) {
        return grains(seed, ms, count, ms * 0.85, (r, i) -> gain(ad(band(noise(seed + i * 17, 40, Colour.WHITE), r.between(lowHz, highHz), 1.4), 2, r.between(10, 30)), r.between(0.3, 1)));
    }

    private void things() {
        put("pickup", Kind.SOFT, "Picking something up: cloth rustles and the thing taps the hand", 3, -22, (s, v) ->
            mix(rustle(s, 160, 7, 1100, 2600), ad(lp(noise(s + 1, 60, Colour.BROWN), 700), 1, 40), 20, 0.8));
        put("pickup_key", Kind.RING, "Picking up a key: small iron clinks against each other", 3, -20, (s, v) -> {
            float[] x = modal(s, 320, modes(3100 * vary(s, 0.04), new double[] { 1, 1.41, 2.73 }, 280, 0.5), 0.2, 7500);
            x = mix(x, modal(s + 1, 300, modes(3700 * vary(s + 5, 0.04), new double[] { 1, 1.41, 2.73 }, 260, 0.5), 0.2, 7500), 45, 0.7);
            return mix(x, modal(s + 2, 280, modes(4300, new double[] { 1, 1.41, 2.73 }, 240, 0.5), 0.2, 7500), 95, 0.5);
        });
        put("pickup_bread", Kind.SOFT, "Picking up bread: the crust crackles and cloth rustles", 2, -23, (s, v) ->
            mix(grains(s, 160, 10, 120, (r, i) -> gain(hp(tap(s + i * 3, r.between(1600, 3500), 1.2, 3), 1200), r.between(0.2, 0.8))),
                ad(lp(noise(s + 1, 150, Colour.PINK), 1500), 10, 120), 0, 0.5));
        put("pickup_flask", Kind.GLASS, "Picking up a flask: a clink of glass and the slosh of what is inside", 2, -20, (s, v) -> {
            float[] glass = modal(s, 420, modes(1900 * vary(s, 0.03), GLASSY, 380, 0.4), 0.3, 6000);
            float[] slosh = ad(shape(lp(noise(s + 1, 320, Colour.PINK), 900), t -> 0.6 + 0.4 * Math.sin(t * 2 * Math.PI * 4)), 40, 280);
            return mix(glass, slosh, 60, 0.45);
        });
        put("pickup_scroll", Kind.PAPER, "Picking up a scroll: dry paper crinkles", 2, -23, (s, v) -> rustle(s, 260, 16, 2200, 4600));
        put("pickup_sword", Kind.RING, "Taking the sword: the blade rings out as it is drawn", 1, -19, (s, v) -> {
            float[] ring = blade(s, 1180, 900);
            float[] draw = ad(lp(filter(noise(s + 1, 320, Colour.WHITE), Pass.BAND, glide(5200, 3200, 300), 2.5, 0), 7000), 20, 280);
            return mix(draw, ring, 200, 0.6);
        });
        put("pickup_metal", Kind.IRON, "Lifting an iron weight or ingot: a heavy clunk that rings a little", 2, -19, (s, v) ->
            mix(iron(s, 380 * vary(s, 0.04), 380), thump(s + 1, 120, 90), 0, 0.6));
        put("pickup_wood", Kind.WOOD, "Lifting a stool: wood knocks against wood", 2, -21, (s, v) -> mix(wood(s, 260 * vary(s, 0.05), 120), rustle(s + 1, 120, 4, 900, 1700), 20, 0.25));
        put("drop_metal", Kind.IRON, "Iron dropped on the floor: a clang and a small bounce", 2, -18, (s, v) -> {
            float[] hit = mix(iron(s, 420 * vary(s, 0.04), 520), thump(s + 1, 90, 90), 0, 0.7);
            return mix(hit, iron(s + 2, 440, 260), 130, 0.35);
        });
        put("drop_wood", Kind.WOOD, "Wood dropped on the floor: a knock and a clatter as it settles", 2, -19, (s, v) -> mix(wood(s, 220, 130), wood(s + 1, 240, 90), 95, 0.45));
        put("drop_glass", Kind.GLASS, "A flask set down: a ring of glass and a soft knock", 2, -21, (s, v) -> mix(modal(s, 380, modes(2000, GLASSY, 340, 0.4), 0.3, 6000), thump(s + 1, 140, 40), 0, 0.4));
        put("drop_soft", Kind.SOFT, "Something soft dropped: a muffled thud and cloth", 2, -23, (s, v) -> mix(ad(lp(noise(s, 120, Colour.BROWN), 500), 2, 90), rustle(s + 1, 120, 5, 1500, 3000), 0, 0.4));
        put("eat", Kind.SOFT, "Eating bread: three crunching bites and chewing", 1, -21, (s, v) -> {
            float[] out = new float[0];
            for (int b = 0; b < 3; b++) {
                final int bb = b;
                float[] bite = grains(s + b, 110, 14, 70, (r, i) -> gain(hp(tap(s + bb * 40 + i, r.between(1500, 3500), 1.2, r.between(2, 6)), 1200), r.next()));
                out = mix(out, bite, b * 260, 1);
                out = mix(out, ad(shape(lp(noise(s + 10 + b, 200, Colour.PINK), 700), t -> 0.5 + 0.5 * Math.sin(t * 2 * Math.PI * 6)), 30, 180), b * 260 + 90, 0.35);
            }
            return out;
        });
        put("drink", Kind.WATER, "Drinking from a flask: three gulps", 1, -21, (s, v) -> {
            float[] out = ad(lp(noise(s, 120, Colour.PINK), 1200), 10, 100);
            for (int g = 0; g < 3; g++) {
                float[] gulp = ad(bp(noise(s + g, 140, Colour.BROWN), 380 - g * 30, 3), 12, 110);
                out = mix(out, gulp, 80 + g * 230, 1.6);
                out = mix(out, gain(tap(s + 20 + g, 900, 2, 6), 0.25), 80 + g * 230 + 60, 1);
            }
            return out;
        });
        put("well", Kind.WATER, "Drawing from the well: the bucket splashes, drops fall, then gulps", 1, -20, (s, v) -> {
            float[] splash = ad(lp(noise(s, 520, Colour.WHITE), 2600), 5, 420);
            float[] drops = grains(s + 1, 700, 9, 600, (r, i) -> gain(ad(osc(Wave.SINE, 45, glide(r.between(700, 1000), r.between(1400, 2000), 40)), 1, 35), r.between(0.2, 0.5)));
            float[] x = mix(splash, drops, 200, 0.5);
            for (int g = 0; g < 2; g++) x = mix(x, ad(bp(noise(s + 5 + g, 140, Colour.BROWN), 360, 3), 12, 110), 900 + g * 250, 1.4);
            return x;
        });
        put("scroll", Kind.PAPER, "Unrolling a scroll: paper rustling open and a tap of its wooden rod", 1, -23, (s, v) ->
            mix(rustle(s, 450, 28, 2000, 4500), wood(s + 1, 420, 70), 380, 0.5));
        put("refuse", Kind.VOICE, "Too heavy to lift: a strained breath and a dull knock of something that will not move", 1, -22, (s, v) ->
            mix(ad(voice(s, 300, 190, 170, HM, 0.5), 40, 260), thump(s + 1, 120, 80), 60, 0.5));
    }

    // ---- doors and mechanisms -----------------------------------------------------------------

    private void doors() {
        put("door_open", Kind.MECHANISM, "A heavy wooden door: the iron latch clicks, the hinge creaks and the door swings with a breath of air", 2, -19, (s, v) -> {
            float[] latch = mix(modal(s, 90, modes(2500, new double[] { 1, 1.6, 2.9 }, 70, 0.5), 0.3, 6000), wood(s + 1, 300, 70), 25, 0.6);
            float[] x = mix(latch, creak(s + 2, 480, 40, 110), 70, 0.7);
            x = mix(x, ad(lp(noise(s + 3, 380, Colour.PINK), 600), 80, 300), 200, 0.2);
            return mix(x, wood(s + 4, 140, 160), 560, 0.35);
        });
        put("hatch_open", Kind.MECHANISM, "A trapdoor heaved open: a short creak and a heavy wooden thud as it falls back", 1, -18, (s, v) ->
            mix(creak(s, 320, 60, 120), mix(wood(s + 1, 120, 220), thump(s + 2, 80, 160), 0, 0.7), 360, 1));
        put("door_locked", Kind.MECHANISM, "A locked door: the latch rattles twice and the door knocks in its frame", 1, -20, (s, v) -> {
            float[] rattle = mix(modal(s, 80, modes(1800, new double[] { 1, 1.6, 2.9 }, 60, 0.5), 0.3, 5000), wood(s + 1, 250, 80), 10, 0.7);
            return mix(mix(rattle, rattle, 95, 0.85), wood(s + 2, 160, 120), 40, 0.4);
        });
        put("unlock", Kind.MECHANISM, "Unlocking: the key scrapes in, the wards click, the lock turns with a clunk and the bolt slides back", 1, -19, (s, v) -> {
            float[] x = ad(lp(filter(noise(s, 140, Colour.WHITE), Pass.BAND, glide(4000, 5200, 130), 3, 0), 7000), 5, 120);
            for (int c = 0; c < 3; c++) x = mix(x, gain(tap(s + 10 + c, 4800 + c * 300, 3, 4), 0.5), 150 + c * 50, 1);
            x = mix(x, mix(iron(s + 1, 700, 160), wood(s + 2, 200, 100), 0, 0.6), 330, 0.9);
            return mix(x, ad(bp(noise(s + 3, 220, Colour.PINK), 1200, 2), 20, 180), 380, 0.5);
        });
        put("bolt", Kind.MECHANISM, "Drawing a heavy iron bolt: it scrapes along and stops with a clunk", 1, -19, (s, v) -> {
            float[] slide = ad(bp(noise(s, 260, Colour.PINK), 900, 2), 20, 230);
            slide = mix(slide, ad(osc(Wave.SINE, 240, t -> 1800 + 80 * t), 40, 200), 0, 0.05);
            return mix(slide, mix(iron(s + 1, 500, 260), wood(s + 2, 180, 100), 0, 0.6), 240, 1);
        });
        put("chain_up", Kind.MECHANISM, "A grille winched up: the chain rattles link by link, the pawl clicks and the winch groans", 1, -19, (s, v) -> {
            float[] chain = grains(s, 1250, 38, 1150, (r, i) -> gain(modal(s + 60 + i, 70, modes(r.between(1600, 3600), LINK, 55, 0.5), 0.2, 5000), r.between(0.3, 0.8)));
            float[] x = chain;
            for (int c = 0; c < 15; c++) x = mix(x, gain(modal(s + 200 + c, 60, modes(3100, new double[] { 1, 2.1 }, 40, 0.5), 0.2, 7000), 0.5), c * 72, 1);
            return mix(x, creak(s + 1, 1100, 18, 30), 50, 0.35);
        });
        put("chain_down", Kind.MECHANISM, "A grille dropping: the chain runs out fast and the iron slams into the ground, ringing", 1, -15, (s, v) -> {
            float[] run = grains(s, 380, 30, 330, (r, i) -> gain(modal(s + 60 + i, 60, modes(r.between(1800, 3800), LINK, 45, 0.5), 0.2, 5000), r.between(0.3, 0.8)));
            float[] slam = mix(modal(s + 1, 1700, modes(150, GRATE, 1400, 0.3), 0.8, 3500), thump(s + 2, 70, 280), 0, 0.8);
            return mix(run, slam, 360, 1.2);
        });
        put("plate", Kind.MECHANISM, "A pressure plate sinks: stone grinds a little and something below clunks", 1, -20, (s, v) ->
            mix(ad(lp(noise(s, 160, Colour.BROWN), 600), 10, 120), mix(wood(s + 1, 220, 120), iron(s + 2, 300, 120), 0, 0.4), 100, 0.9));
    }

    // ---- combat --------------------------------------------------------------------------------

    private static float[] whoosh(long seed, double ms, double low, double high, double q) {
        double len = ms / 1000;
        float[] air = filter(noise(seed, ms, Colour.PINK), Pass.BAND, t -> low + (high - low) * Math.pow(Math.sin(Math.PI * Math.min(1, t / len)), 1.5), q, 0);
        air = lp(air, high * 1.6);
        return shape(air, t -> Math.pow(Math.sin(Math.PI * Math.min(1, t / len)), 1.3));
    }

    private void combat() {
        put("swing", Kind.WHOOSH, "Tyra's sword cutting the air: a quick rising and falling swish", 4, -20, (s, v) -> {
            double k = vary(s, 0.08);
            return mix(whoosh(s, 230, 420 * k, 2100 * k, 1.7), ad(lp(noise(s + 1, 80, Colour.PINK), 1200), 5, 60), 0, 0.2);
        });
        put("swing_heavy", Kind.WHOOSH, "An ash soldier's heavier blow: a deeper, longer swish and a creak of armour", 3, -20, (s, v) -> {
            float[] x = whoosh(s, 320, 300, 1350, 1.6);
            return mix(x, mail(s + 1, 120, 3, 0.6), 0, 0.3);
        });
        put("swing_hound", Kind.VOICE, "A hound lunging: a snarl and the snap of its jaws", 3, -19, (s, v) -> {
            float[] snarl = ad(voice(s, 220, 125, 140, new double[][] { { 500, 4, 1 }, { 1300, 5, 0.5 }, { 2600, 6, 0.2 } }, 0.55), 20, 200);
            snarl = shape(snarl, t -> 0.7 + 0.3 * Math.sin(t * 2 * Math.PI * 28));
            return mix(snarl, mix(tap(s + 1, 1500, 1.5, 10), gain(tap(s + 2, 3200, 2, 4), 0.6), 6, 1), 200, 0.9);
        });
        put("hit_armour", Kind.RING, "Steel striking an iron breastplate: a sharp contact, the plate's clang and the blade's ring, with sparks", 3, -15, (s, v) -> {
            double k = vary(s, 0.05);
            float[] x = gain(hp(tap(s, 6000, 0.8, 3), 3000), 0.35);
            x = mix(x, iron(s + 1, 640 * k, 1100), 0, 0.7);
            x = mix(x, blade(s + 2, 1250 * k, 950), 0, 0.7);
            x = mix(x, grains(s + 3, 60, 6, 40, (r, i) -> gain(hp(tap(s + 20 + i, 7000, 2, 2), 5000), 0.5)), 2, 0.2);
            return mix(x, ad(lp(noise(s + 4, 80, Colour.BROWN), 300), 1, 60), 0, 0.4);
        });
        put("hit_hound", Kind.FLESH, "A blow on a hound: a deep, dull thud in fur and flesh", 3, -16, (s, v) -> {
            float[] x = mix(ad(osc(Wave.SINE, 140, glide(135, 90, 120)), 1, 90), ad(lp(noise(s, 140, Colour.BROWN), 400), 1, 110), 0, 0.8);
            return mix(x, ad(bp(noise(s + 1, 60, Colour.PINK), 850, 0.8), 0.5, 40), 0, 0.3);
        });
        put("hit_dragon", Kind.SCALE, "A blow on the dragon's lowered head: scales crack, the skull thuds and the dragon grunts", 2, -13, (s, v) -> {
            float[] x = gain(tap(s, 1800, 1.5, 20), 0.6);
            x = mix(x, grains(s + 1, 40, 4, 25, (r, i) -> gain(tap(s + 10 + i, r.between(2000, 3200), 2, 5), 0.5)), 0, 0.3);
            x = mix(x, mix(ad(osc(Wave.SINE, 240, glide(80, 55, 220)), 2, 200), ad(lp(noise(s + 2, 220, Colour.BROWN), 250), 1, 180), 0, 0.7), 0, 0.8);
            return mix(x, roar(s + 3, 380, 70, 75, 55, 0.3), 60, 0.3);
        });
        put("hit_scale", Kind.RING, "The sword glancing off the dragon's scaled body: a sharp click, a scrape and the blade's ring", 2, -17, (s, v) -> {
            float[] x = gain(tap(s, 3500, 1.5, 6), 0.7);
            x = mix(x, blade(s + 1, 1250, 420), 0, 0.4);
            return mix(x, ad(lp(filter(noise(s + 2, 160, Colour.WHITE), Pass.BAND, glide(4000, 2500, 140), 3, 0), 6000), 2, 120), 10, 0.3);
        });
        put("hurt", Kind.VOICE, "Tyra is hit: a blow through cloth and leather and a short breath of pain", 3, -16, (s, v) -> {
            float[] x = mix(ad(lp(noise(s, 100, Colour.BROWN), 500), 1, 70), ad(osc(Wave.SINE, 90, glide(150, 110, 80)), 1, 60), 0, 0.6);
            return mix(x, ad(voice(s + 1, 200, 235 * vary(s, 0.05), 190, UH, 0.5), 8, 170), 25, 0.45);
        });
        put("strike_wood", Kind.WOOD, "The sword chopping into wood: a solid knock, the wood's resonance and splinters", 2, -16, (s, v) -> {
            float[] x = mix(gain(tap(s, 1200, 1, 10), 0.6), wood(s + 1, 240 * vary(s, 0.05), 140), 0, 0.8);
            x = mix(x, grains(s + 2, 40, 5, 30, (r, i) -> gain(hp(tap(s + 10 + i, 3500, 2, 3), 2500), 0.4)), 3, 0.2);
            return mix(x, blade(s + 3, 1250, 120), 0, 0.12);
        });
        put("strike_stone", Kind.STONE, "The sword striking stone: a hard clack, grit and a spark", 2, -16, (s, v) -> {
            float[] x = gain(tap(s, 1800, 1.5, 12), 0.9);
            x = mix(x, grit(s + 1, 60, 8, 1500), 2, 0.15);
            x = mix(x, blade(s + 2, 1250, 300), 0, 0.12);
            return mix(x, ad(lp(noise(s + 3, 60, Colour.BROWN), 250), 1, 45), 0, 0.3);
        });
        put("strike_metal", Kind.RING, "The sword striking the anvil: a long, bright clang", 1, -15, (s, v) ->
            mix(mix(gain(tap(s, 6000, 0.8, 3), 0.35), modal(s + 1, 1800, modes(950, ANVIL, 1700, 0.25), 0.5, 5500), 0, 0.8), blade(s + 2, 1250, 600), 0, 0.3));
        put("notice", Kind.VOICE, "An ash soldier notices Tyra: armour rattles as it turns and it lets out a low grunt", 2, -20, (s, v) -> {
            return mix(mail(s, 160, 5, 0.5), ad(voice(s + 1, 240, 110, 100, HM, 0.6), 15, 200), 40, 2.2);
        });
        put("notice_hound", Kind.VOICE, "A hound notices Tyra: a low, rumbling growl", 2, -20, (s, v) ->
            shape(ad(voice(s, 520, 85, 95, new double[][] { { 350, 4, 1 }, { 900, 5, 0.4 }, { 2200, 6, 0.1 } }, 0.5), 60, 450), t -> 0.6 + 0.4 * Math.sin(t * 2 * Math.PI * 22)));
        put("guard_fall", Kind.IRON, "An ash soldier falls apart: plates clatter to the ground one after another and ash hisses", 1, -16, (s, v) -> {
            float[] x = new float[0];
            Rng r = new Rng(s);
            double at = 0;
            for (int h = 0; h < 6; h++) {
                x = mix(x, iron(s + h, r.between(300, 620), 300), at, 1 - h * 0.12);
                at += r.between(50, 110);
            }
            x = mix(x, thump(s + 9, 80, 200), 260, 0.7);
            return mix(x, ad(hp(noise(s + 10, 800, Colour.PINK), 2000), 60, 700), 150, 0.25);
        });
        put("yelp", Kind.VOICE, "A hound dies: a high yelp falling away, a whimper and the body dropping", 2, -17, (s, v) -> {
            float[] cry = ad(formantsGliding(osc(Wave.SAW, 340, glide(900, 380, 300)), 340,
                new double[][] { { 950, 520, 5, 1 }, { 1900, 1250, 6, 0.6 }, { 3000, 2600, 8, 0.2 } }), 10, 300);
            return mix(cry, ad(lp(noise(s, 200, Colour.BROWN), 450), 2, 160), 250, 0.6);
        });
    }

    // ---- the dragon --------------------------------------------------------------------------

    private void dragon() {
        put("dragon_wake", Kind.ROAR, "The dragon wakes: a deep growl that rises into a roar, the ground trembling", 1, -11, (s, v) ->
            mix(roar(s, 1300, 50, 85, 60, 0.45), ad(lp(noise(s + 1, 1300, Colour.BROWN), 120), 200, 1100), 0, 0.4));
        put("dragon_rage", Kind.ROAR, "The dragon's fury: a long, harsh roar, louder and higher than its waking", 1, -9, (s, v) ->
            mix(roar(s, 1500, 60, 110, 70, 0.55), ad(lp(noise(s + 1, 1500, Colour.BROWN), 150), 150, 1300), 0, 0.4));
        put("dragon_crouch", Kind.ROAR, "The dragon crouches to charge: a low growl and its scales rustling", 1, -14, (s, v) ->
            mix(roar(s, 700, 45, 52, 48, 0.25), rustle(s + 1, 600, 14, 2000, 3200), 0, 0.25));
        put("dragon_inhale", Kind.FIRE, "The dragon draws breath: a rushing pull of air rising in pitch and a crackle deep in its throat", 1, -12, (s, v) -> {
            float[] pull = filter(noise(s, 540, Colour.PINK), Pass.BAND, glide(300, 1400, 520), 1.2, 0);
            pull = shape(pull, t -> Math.min(1, Math.pow(t / 0.5, 1.6)) * (t > 0.5 ? Math.max(0, 1 - (t - 0.5) / 0.04) : 1));
            float[] crack = grains(s + 1, 520, 14, 400, (r, i) -> gain(tap(s + 10 + i, r.between(700, 1500), 2, 6), Math.pow(i / 14.0, 1.5)));
            return mix(mix(pull, crack, 100, 0.35), ad(lp(noise(s + 2, 540, Colour.BROWN), 120), 300, 300), 0, 0.3);
        });
        put("dragon_fire", Kind.FIRE, "Dragon fire: a deep whoomph and then a roaring torrent of flame, rumbling and crackling", 1, -9, (s, v) -> {
            float[] body = mix(lp(noise(s, 1600, Colour.BROWN), 700), bp(noise(s + 1, 1600, Colour.PINK), 850, 0.7), 0, 0.45);
            var turb = drift(s + 2, 9);
            body = shape(body, t -> 0.65 + 0.35 * turb.applyAsDouble(t));
            body = ad(body, 50, 1600);
            float[] x = mix(body, lp(crackle(s + 3, 1500, 46), 3500), 30, 0.18);
            return mix(x, mix(ad(osc(Wave.SINE, 320, glide(70, 45, 300)), 8, 300), ad(lp(noise(s + 4, 320, Colour.BROWN), 300), 5, 260), 0, 0.8), 0, 0.6);
        });
        put("dragon_charge", Kind.HEAVY, "The dragon charges: four huge footfalls shaking the ground, scales rattling", 1, -11, (s, v) -> {
            float[] x = new float[0];
            for (int f = 0; f < 4; f++) {
                float[] fall = mix(thump(s + f, 50, 230), grit(s + 10 + f, 160, 6, 1200), 20, 0.25);
                x = mix(x, fall, f * 230, 1);
            }
            return mix(x, roar(s + 20, 600, 60, 70, 55, 0.4), 80, 0.35);
        });
        put("dragon_thud", Kind.HEAVY, "The dragon crashes into the edge of the field: a great boom and falling debris", 1, -9, (s, v) -> {
            float[] x = mix(ad(osc(Wave.SINE, 700, glide(45, 30, 600)), 2, 600), ad(lp(noise(s, 600, Colour.BROWN), 200), 1, 500), 0, 0.8);
            x = mix(x, gain(tap(s + 1, 900, 1, 25), 0.5), 0, 1);
            return mix(x, grit(s + 2, 700, 20, 1100), 60, 0.3);
        });
        put("dragon_stunned", Kind.HEAVY, "The dragon runs into a stone: a crash, then a dazed, falling groan", 1, -9, (s, v) -> {
            float[] x = mix(ad(osc(Wave.SINE, 500, glide(55, 35, 450)), 2, 450), ad(lp(noise(s, 450, Colour.BROWN), 250), 1, 380), 0, 0.8);
            x = mix(x, grit(s + 1, 500, 16, 1300), 40, 0.3);
            return mix(x, roar(s + 2, 900, 70, 72, 42, 0.2), 300, 0.5);
        });
        put("dragon_claw_raise", Kind.ROAR, "The dragon draws back its claw: a rising growl and a rustle of scales and leathery wings", 1, -13, (s, v) ->
            mix(roar(s, 600, 60, 80, 75, 0.3), rustle(s + 1, 500, 12, 1800, 3000), 50, 0.3));
        put("dragon_claw", Kind.HEAVY, "The claw rakes down: a heavy swish, three tearing scrapes and the paw hitting the ground", 1, -12, (s, v) -> {
            float[] x = whoosh(s, 260, 200, 750, 1.5);
            for (int c = 0; c < 3; c++) x = mix(x, ad(band(noise(s + 5 + c, 80, Colour.WHITE), 1400, 2), 1, 45), 180 + c * 20, 0.35);
            return mix(x, thump(s + 9, 70, 160), 230, 0.8);
        });
        put("dragon_tail_coil", Kind.SCALE, "The dragon coils its tail: scales rustling faster and faster and a low growl", 1, -14, (s, v) -> {
            float[] rust = grains(s, 720, 30, 680, (r, i) -> gain(ad(band(noise(s + 9 + i, 40, Colour.WHITE), r.between(1100, 2200), 1.5), 2, 25), Math.pow((i + 1) / 30.0, 0.8)));
            return mix(rust, roar(s + 1, 700, 48, 55, 52, 0.2), 0, 0.35);
        });
        put("dragon_tail", Kind.HEAVY, "The tail sweeps: a huge swish ending in a crack and a thud", 1, -11, (s, v) -> {
            float[] x = whoosh(s, 360, 170, 620, 1.5);
            return mix(mix(x, gain(tap(s + 1, 900, 1.2, 30), 0.6), 320, 1), thump(s + 2, 65, 200), 330, 0.9);
        });
        put("dragon_death", Kind.ROAR, "The dragon dies: a long roar sinking away, the body collapsing and embers crackling as it turns to ash", 1, -10, (s, v) -> {
            float[] x = roar(s, 1800, 90, 95, 30, 0.45);
            x = mix(x, ad(lp(noise(s + 1, 1400, Colour.BROWN), 150), 60, 1300), 900, 0.8);
            return mix(x, crackle(s + 2, 1800, 40), 1000, 0.25);
        });
        put("dragon_takeoff", Kind.HEAVY, "The dragon takes off: three great wing beats driving the air down and a swirl of dust", 1, -11, (s, v) -> {
            float[] x = new float[0];
            for (int b = 0; b < 3; b++) x = mix(x, wingBeat(s + b, 360), b * 380, 1 - b * 0.1);
            return mix(x, ad(bp(noise(s + 9, 1200, Colour.PINK), 1200, 0.8), 100, 900), 150, 0.3);
        });
        put("dragon_wings", Kind.HEAVY, "A single deep wing beat while the dragon flies", 2, -14, (s, v) -> wingBeat(s, 360));
        put("dragon_strafe", Kind.FIRE, "The dragon swoops breathing fire: a roar over a torrent of flame", 1, -9, (s, v) -> {
            float[] fire = ad(shape(mix(lp(noise(s, 1700, Colour.BROWN), 700), bp(noise(s + 1, 1700, Colour.PINK), 850, 0.7), 0, 0.45),
                t -> 0.65 + 0.35 * drift(s + 2, 9).applyAsDouble(t)), 60, 1700);
            // the roar's peaks are rounded off so the whole can be as loud as the fire on the ground
            return warm(mix(mix(fire, lp(crackle(s + 3, 1600, 46), 3500), 40, 0.18), roar(s + 4, 900, 70, 100, 65, 0.4), 0, 0.5), 1.6);
        });
        put("dragon_land", Kind.HEAVY, "The dragon lands: its feet strike the ground, wings settle and debris falls", 1, -10, (s, v) -> {
            float[] x = mix(thump(s, 48, 320), thump(s + 1, 52, 280), 60, 0.8);
            x = mix(x, wingBeat(s + 2, 300), 0, 0.5);
            return mix(x, grit(s + 3, 600, 18, 1100), 80, 0.3);
        });
    }

    // ---- music ---------------------------------------------------------------------------------

    /** A plucked string (Karplus and Strong): a burst of noise circling through a short, damped delay. */
    private static float[] pluck(long seed, double hz, double ms, double bright) {
        int period = Math.max(2, (int) Math.round(RATE / hz));
        float[] out = new float[n(ms)];
        float[] ring = noise(seed, 1000.0 * period / RATE + 1, Colour.WHITE);
        float[] buf = java.util.Arrays.copyOf(lp(ring, 2000 + 4000 * bright), period);
        int at = 0;
        for (int i = 0; i < out.length; i++) {
            int next = (at + 1) % period;
            float v = buf[at];
            out[i] = v;
            buf[at] = (float) ((v + buf[next]) * 0.5 * 0.996);
            at = next;
        }
        return fade(ad(out, 2, ms), 1, 30);
    }

    private static float[] bell(long seed, double hz, double ms) { return modal(seed, ms, modes(hz, BELL, ms, 0.3), 0.3, 6000); }

    private static float[] melody(long seed, double[] pairs, boolean bells, double bright) {
        float[] out = new float[0];
        double at = 0;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            double f = pairs[i], ms = pairs[i + 1];
            if (f > 0) {
                float[] note = bells ? bell(seed + i, f, Math.max(500, ms * 2.5)) : pluck(seed + i, f, Math.max(400, ms * 2.2), bright);
                out = mix(out, note, at, 1);
            }
            at += ms;
        }
        return out;
    }

    private static float[] drone(double ms, double... hz) {
        float[] out = new float[n(ms)];
        for (double f : hz) out = mix(out, osc(Wave.SINE, ms, t -> f), 0, 0.5 / hz.length);
        return ad(out, ms * 0.25, ms);
    }

    private void music() {
        double[] title = { 220, 400, 262, 400, 330, 400, 294, 400, 262, 400, 247, 400, 220, 800, 0, 200, 330, 400, 392, 400, 440, 400, 392, 400,
            330, 400, 294, 400, 220, 1000 };
        put("music_title", Kind.MUSIC, "The title tune on a plucked lute over a soft drone", 1, -18, (s, v) ->
            mix(melody(s, title, false, 0.4), drone(7600, 110, 164.8), 0, 0.6));
        put("music_win", Kind.MUSIC, "Victory: a bright plucked fanfare, the last notes ringing as bells", 1, -16, (s, v) ->
            mix(melody(s, new double[] { 392, 160, 523, 160, 659, 160, 784, 420, 659, 160, 784, 700 }, false, 0.8),
                melody(s + 1, new double[] { 0, 900, 784, 160, 1568, 700 }, true, 0), 0, 0.4));
        put("music_gameover", Kind.MUSIC, "Defeat: slow low notes on the lute over a fading drone", 1, -18, (s, v) ->
            mix(melody(s, new double[] { 330, 300, 294, 300, 262, 300, 220, 900 }, false, 0.2), drone(2400, 110), 0, 0.5));
        put("music_key", Kind.MUSIC, "A key fits: three small bells", 1, -20, (s, v) -> melody(s, new double[] { 1046, 90, 1318, 90, 1568, 200 }, true, 0));
    }

    // ---- ambience ------------------------------------------------------------------------------

    private static float[] wind(long seed, double ms, double hz, double gust, double gustRate) {
        float[] w = filter(noise(seed, ms, Colour.PINK), Pass.BAND, hz, 0.5);
        var d = drift(seed + 1, gustRate);
        return shape(w, t -> 1 - gust + gust * d.applyAsDouble(t));
    }

    private static float[] chirp(long seed, double ms, double lo, double hi) {
        return ad(shape(osc(Wave.SINE, ms, glide(lo, hi, ms)), t -> 0.7 + 0.3 * Math.sin(t * 2 * Math.PI * 60)), 3, ms);
    }

    private void amb(String name, String what, double db, Maker m) {
        put(name, Kind.AMBIENCE, what, 1, db, (s, v) -> loop(m.make(s, v), 500));
    }

    private void ambience() {
        double len = 9000;
        amb("amb_forest", "Forest by day: wind in the firs, leaves rustling, birds now and then", -30, (s, v) -> {
            float[] x = mix(wind(s, len, 450, 0.5, 0.25), hp(wind(s + 1, len, 3200, 0.6, 0.3), 2500), 0, 0.3);
            Rng r = new Rng(s + 2);
            for (int b = 0; b < 7; b++) {
                double at = r.between(300, len - 900), lo = r.between(2800, 3600);
                for (int c = 0; c < 2 + (b % 3); c++) x = mix(x, chirp(s + 10 + b * 5 + c, r.between(50, 90), lo, lo * r.between(1.15, 1.45)), at + c * 110, 0.15);
            }
            return x;
        });
        amb("amb_forest_night", "Forest at night: a soft wind, crickets and an owl far off", -32, (s, v) -> {
            float[] x = wind(s, len, 380, 0.4, 0.2);
            for (int c = 0; c < 2; c++) {
                double hz = 4300 + c * 350, offset = c * 0.27;
                float[] cr = shape(osc(Wave.SINE, len, t -> hz), t -> {
                    double phase = (t + offset) % 0.7;
                    return phase < 0.22 ? 0.5 + 0.5 * Math.sin(2 * Math.PI * 32 * t) : 0;
                });
                x = mix(x, cr, 0, 0.05);
            }
            for (int h = 0; h < 2; h++) {
                float[] hoot = ad(formants(osc(Wave.SAW, 420, glide(390, 350, 420)), new double[][] { { 380, 6, 1 }, { 760, 8, 0.2 } }), 40, 380);
                x = mix(x, hoot, 3800 + h * 520, 0.2);
            }
            return x;
        });
        amb("amb_burnt", "The burnt forest: wind through dead trunks and the crackle of embers", -30, (s, v) ->
            mix(mix(wind(s, len, 420, 0.55, 0.3), crackle(s + 1, len, 60), 0, 0.25), ad(lp(noise(s + 2, len, Colour.BROWN), 120), 1000, len), 0, 0.15));
        amb("amb_field", "The ash field: gusting wind over open ground, embers ticking", -29, (s, v) ->
            mix(wind(s, len, 320, 0.7, 0.18), crackle(s + 1, len, 30), 0, 0.15));
        amb("amb_yard", "The courtyard by day: wind over the walls and crows calling far off", -31, (s, v) -> {
            float[] x = wind(s, len, 500, 0.45, 0.22);
            for (int c = 0; c < 3; c++) {
                float[] caw = ad(formants(mix(osc(Wave.SAW, 260, glide(420, 360, 260)), noise(s + 10 + c, 260, Colour.WHITE), 0, 0.6),
                    new double[][] { { 1100, 4, 1 }, { 2200, 5, 0.4 } }), 20, 230);
                x = mix(x, caw, 1800 + c * 2600, 0.12);
            }
            return x;
        });
        amb("amb_yard_night", "The courtyard at night: wind over the walls and an owl", -32, (s, v) -> {
            float[] x = wind(s, len, 450, 0.4, 0.2);
            float[] hoot = ad(formants(osc(Wave.SAW, 420, glide(390, 350, 420)), new double[][] { { 380, 6, 1 }, { 760, 8, 0.2 } }), 40, 380);
            return mix(mix(x, hoot, 2600, 0.18), hoot, 3100, 0.18);
        });
        amb("amb_room", "A stone room: the low hush of still air and a drip now and then", -36, (s, v) -> {
            float[] x = lp(noise(s, len, Colour.BROWN), 220);
            for (double at : new double[] { 2600, 7100 }) x = mix(x, ad(osc(Wave.SINE, 30, glide(1500, 2600, 25)), 1, 25), at, 0.25);
            return x;
        });
        amb("amb_cellar", "The cellar: a deep, damp hush, water dripping, a board creaking", -36, (s, v) -> {
            float[] x = lp(noise(s, len, Colour.BROWN), 160);
            for (double at : new double[] { 1300, 3200, 5900, 8100 }) x = mix(x, ad(osc(Wave.SINE, 30, glide(1300, 2300, 25)), 1, 25), at, 0.3);
            return mix(x, creak(s + 1, 400, 30, 50), 4600, 0.08);
        });
        amb("amb_tower", "A tower: wind whistling through the slits", -30, (s, v) -> {
            float[] base = wind(s, len, 500, 0.5, 0.3);
            float[] whistle = mix(filter(noise(s + 1, len, Colour.PINK), Pass.BAND, t -> 650 * (1 + 0.04 * Math.sin(t * 0.9)), 9, 0),
                filter(noise(s + 2, len, Colour.PINK), Pass.BAND, t -> 980 * (1 + 0.05 * Math.sin(t * 0.7 + 1)), 11, 0), 0, 0.7);
            var gust = drift(s + 3, 0.25);
            return mix(base, shape(whistle, t -> 0.3 + 0.7 * gust.applyAsDouble(t)), 0, 1.4);
        });
    }
}
