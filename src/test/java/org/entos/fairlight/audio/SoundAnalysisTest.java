package org.entos.fairlight.audio;

import org.entos.fairlight.audio.SoundBank.Kind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mäter varje ljud och prövar det mot det som låter så i verkligheten. Varje ljud hör till en kategori med
 * gränser för ljushet (spektral tyngdpunkt), efterklingning, längd och bas. Gränserna och skälen till dem står i
 * docs/LJUD.md. Varje variant prövas, inte bara den första.
 */
class SoundAnalysisTest {
    private static final SoundBank BANK = new SoundBank();

    /** Gränser för en kategori: ljushet i Hz, efterklingning till -20 dB i ms, längd i ms, andel bas under 250 Hz. */
    record Limits(double brightLo, double brightHi, double ringLo, double ringHi, double msLo, double msHi, double bassLo, double bassHi, double attackLo, double attackHi) {
        static Limits of(double brightLo, double brightHi) { return new Limits(brightLo, brightHi, 0, 1e9, 0, 1e9, 0, 1, 0, 1e9); }
        Limits ring(double lo, double hi) { return new Limits(brightLo, brightHi, lo, hi, msLo, msHi, bassLo, bassHi, attackLo, attackHi); }
        Limits ms(double lo, double hi) { return new Limits(brightLo, brightHi, ringLo, ringHi, lo, hi, bassLo, bassHi, attackLo, attackHi); }
        Limits bass(double lo, double hi) { return new Limits(brightLo, brightHi, ringLo, ringHi, msLo, msHi, lo, hi, attackLo, attackHi); }
        Limits attack(double lo, double hi) { return new Limits(brightLo, brightHi, ringLo, ringHi, msLo, msHi, bassLo, bassHi, lo, hi); }
    }

    static final Map<Kind, Limits> LIMITS = new EnumMap<>(Kind.class);
    static {
        // a step is a short knock: the heel's click, the body's thud, the surface's own sound; it starts at once
        LIMITS.put(Kind.STEP, Limits.of(200, 3500).ring(0, 80).ms(40, 250).attack(0, 20));
        // steel on steel: many high partials that keep ringing
        LIMITS.put(Kind.RING, Limits.of(1800, 6500).ring(120, 1e9));
        // heavy iron: a darker clunk that still rings a little
        LIMITS.put(Kind.IRON, Limits.of(400, 3200).ring(60, 1e9));
        // wood: a few low resonances that die fast
        LIMITS.put(Kind.WOOD, Limits.of(400, 1800).ring(15, 150));
        // stone does not ring: a hard, short clack
        LIMITS.put(Kind.STONE, Limits.of(600, 3500).ring(0, 120));
        // flesh and fur: low and dull
        LIMITS.put(Kind.FLESH, Limits.of(0, 800).ring(0, 100).bass(0.5, 1));
        LIMITS.put(Kind.SCALE, Limits.of(500, 2500));
        // glass: high, thin partials that ring
        LIMITS.put(Kind.GLASS, Limits.of(2000, 6000).ring(80, 1e9));
        // cloth, bread, a breath: no ring, nothing harsh
        LIMITS.put(Kind.SOFT, Limits.of(300, 3200).ring(0, 80));
        // dry paper crinkles high and never rings
        LIMITS.put(Kind.PAPER, Limits.of(2500, 6000).ring(0, 40));
        LIMITS.put(Kind.SCRAPE, Limits.of(500, 4500).ms(300, 1e9));
        // a blade through air swells and fades: no click at the start, no bass
        LIMITS.put(Kind.WHOOSH, Limits.of(800, 2600).ms(150, 400).attack(40, 1e9).bass(0, 0.1));
        LIMITS.put(Kind.VOICE, Limits.of(300, 2600));
        // a roar comes from a huge throat: dark and long
        LIMITS.put(Kind.ROAR, Limits.of(0, 1400).ms(500, 1e9));
        LIMITS.put(Kind.FIRE, Limits.of(800, 2800).ms(500, 1e9));
        LIMITS.put(Kind.MECHANISM, Limits.of(300, 4500).ms(150, 1e9));
        LIMITS.put(Kind.WATER, Limits.of(500, 2500));
        // something heavy meeting the ground: mostly bass
        LIMITS.put(Kind.HEAVY, Limits.of(0, 1200).bass(0.45, 1));
        LIMITS.put(Kind.MUSIC, Limits.of(0, 1e9).ms(500, 1e9));
        LIMITS.put(Kind.AMBIENCE, Limits.of(0, 1e9).ms(8000, 1e9));
    }

    private static SoundAnalysis measure(short[] s) { return SoundAnalysis.of(s, SoundBank.rate()); }

    private static SoundAnalysis of(String name) { return measure(BANK.get(name)); }

    @Test
    void everyKindHasLimits() {
        for (Kind k : Kind.values()) assertTrue(LIMITS.containsKey(k), k.name());
    }

    @Test
    void everyVariantOfEverySoundIsWithinTheLimitsOfItsKind() {
        List<String> wrong = new ArrayList<>();
        for (String name : BANK.all().keySet()) {
            SoundBank.Info in = BANK.info(name);
            assertNotNull(in, name);
            assertFalse(in.what().isBlank(), name + " saknar beskrivning");
            Limits l = LIMITS.get(in.kind());
            short[][] all = BANK.variants(name);
            for (int v = 0; v < all.length; v++) {
                SoundAnalysis a = measure(all[v]);
                String id = name + (all.length > 1 ? "#" + v : "") + " (" + in.kind() + ")";
                if (a.centroidHz() < l.brightLo() || a.centroidHz() > l.brightHi()) {
                    wrong.add(String.format("%s ljushet %.0f Hz, ska vara %.0f-%.0f", id, a.centroidHz(), l.brightLo(), l.brightHi()));
                }
                if (a.decayMs() < l.ringLo() || a.decayMs() > l.ringHi()) {
                    wrong.add(String.format("%s klingar %.0f ms, ska vara %.0f-%.0f", id, a.decayMs(), l.ringLo(), l.ringHi()));
                }
                if (a.ms() < l.msLo() || a.ms() > l.msHi()) wrong.add(String.format("%s är %.0f ms långt, ska vara %.0f-%.0f", id, a.ms(), l.msLo(), l.msHi()));
                if (a.lowShare() < l.bassLo() || a.lowShare() > l.bassHi()) {
                    wrong.add(String.format("%s har %.0f %% bas, ska vara %.0f-%.0f", id, a.lowShare() * 100, l.bassLo() * 100, l.bassHi() * 100));
                }
                if (a.attackMs() < l.attackLo() || a.attackMs() > l.attackHi()) {
                    wrong.add(String.format("%s når toppen efter %.0f ms, ska vara %.0f-%.0f", id, a.attackMs(), l.attackLo(), l.attackHi()));
                }
            }
        }
        assertTrue(wrong.isEmpty(), String.join("\n", wrong));
    }

    @Test
    void everySoundIsAsLoudAsItWasMeantToBe() {
        for (String name : BANK.all().keySet()) {
            for (short[] v : BANK.variants(name)) {
                SoundAnalysis a = measure(v);
                double meant = BANK.info(name).db();
                // a sound whose peak reached the ceiling may stay a little under its level, never over it
                boolean ceiling = a.peakDb() > -1;
                assertTrue(a.loudDb() <= meant + 1.0 && (ceiling || a.loudDb() >= meant - 1.0),
                    String.format("%s låter %.1f dB, ska vara %.1f", name, a.loudDb(), meant));
            }
        }
    }

    @Test
    void variantsDifferButStayAlike() {
        for (String name : BANK.all().keySet()) {
            short[][] all = BANK.variants(name);
            for (int i = 1; i < all.length; i++) {
                assertFalse(java.util.Arrays.equals(all[0], all[i]), name + " variant " + i + " är likadan som den första");
                double a = measure(all[0]).loudDb(), b = measure(all[i]).loudDb();
                assertEquals(a, b, 1.5, name + " variant " + i + " är inte lika stark");
            }
        }
    }

    @Test
    void metalRingsWoodKnocksAndStoneClacks() {
        SoundAnalysis metal = of("strike_metal"), armour = of("hit_armour"), wood = of("strike_wood"), stone = of("strike_stone");
        for (SoundAnalysis ringing : List.of(metal, armour)) {
            assertTrue(ringing.decayMs() >= 3 * wood.decayMs(), "metall ska klinga minst tre gånger så länge som trä: " + ringing + " / " + wood);
            assertTrue(ringing.decayMs() >= 2.5 * stone.decayMs(), "metall ska klinga längre än sten: " + ringing + " / " + stone);
            assertTrue(ringing.centroidHz() > 1.8 * wood.centroidHz(), "metall ska vara ljusare än trä");
            assertTrue(ringing.decayMs() >= 250, "stål mot stål ska ringa i minst en kvarts sekund: " + ringing);
        }
        assertTrue(stone.centroidHz() > wood.centroidHz(), "sten är hårdare och ljusare än trä");
        assertTrue(of("hit_hound").centroidHz() < wood.centroidHz(), "ett hugg i päls är dovare än ett i trä");
        assertTrue(of("drop_metal").decayMs() > of("drop_wood").decayMs() * 2, "järn som tappas klingar, trä gör det inte");
        assertTrue(of("pickup_metal").centroidHz() < of("pickup_key").centroidHz(), "ett tungt järnlod är dovare än en liten nyckel");
        assertTrue(of("swing_heavy").centroidHz() < of("swing").centroidHz(), "vaktens tyngre hugg sveper djupare");
    }

    @Test
    void stepsSoundAfterTheirSurface() {
        double earth = of("step_earth").centroidHz(), wood = of("step_wood").centroidHz(), stone = of("step_stone").centroidHz(), grass = of("step_grass").centroidHz();
        assertTrue(earth < wood && wood < stone, "jord är dovast, sedan trä, sedan sten");
        assertTrue(grass > stone, "gräs prasslar ljusare än en klack mot sten");
        assertTrue(of("step_wood").decayMs() >= of("step_stone").decayMs(), "trägolvet klingar minst lika länge som sten");
        for (String s : List.of("step_stone", "step_cobble", "step_wood", "step_grass", "step_dirt", "step_earth", "step_ash")) {
            assertEquals(-24.5, of(s).loudDb(), 2.0, s + " ska ligga i nivå med de andra stegen");
        }
    }

    @Test
    void loudnessFollowsHowBigTheThingIs() {
        double loudestStep = -99, quietestBlow = 0, loudestSmall = -99, quietestDragon = 0, loudestAmbience = -99;
        for (String name : BANK.all().keySet()) {
            double loud = of(name).loudDb();
            if (name.startsWith("step_") || name.startsWith("land_") && !name.equals("land_hard")) loudestStep = Math.max(loudestStep, loud);
            if (name.startsWith("hit_") || name.startsWith("strike_")) quietestBlow = Math.min(quietestBlow, loud);
            if (name.startsWith("dragon_")) quietestDragon = Math.min(quietestDragon, loud);
            else if (!name.startsWith("amb_") && !name.startsWith("music_")) loudestSmall = Math.max(loudestSmall, loud);
            if (name.startsWith("amb_")) loudestAmbience = Math.max(loudestAmbience, loud);
        }
        assertTrue(loudestStep <= quietestBlow - 3, "steg ska vara tystare än slag: " + loudestStep + " / " + quietestBlow);
        assertTrue(quietestDragon >= loudestSmall - 1.5, "draken är det största i spelet: " + quietestDragon + " / " + loudestSmall);
        assertTrue(loudestAmbience <= loudestStep - 3, "bakgrunden ligger under stegen: " + loudestAmbience);
    }

    @Test
    void ambienceLoopsWithoutASeam() {
        for (String name : BANK.all().keySet()) {
            if (!name.startsWith("amb_")) continue;
            short[] d = BANK.get(name);
            // the jump from the last sample back to the first is no larger than the usual step between samples
            double usual = 0;
            for (int i = 1; i < d.length; i++) usual += Math.abs(d[i] - d[i - 1]);
            usual /= d.length - 1;
            assertTrue(Math.abs(d[0] - d[d.length - 1]) <= usual * 6 + 50, name + " har en skarv där den börjar om");
        }
    }
}
