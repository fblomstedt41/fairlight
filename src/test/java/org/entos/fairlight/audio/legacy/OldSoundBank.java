package org.entos.fairlight.audio.legacy;

import org.entos.fairlight.audio.legacy.OldSynth.Seg;
import org.entos.fairlight.audio.legacy.OldSynth.Wave;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** The game's sounds before the sound rework, kept to compare with on the listening page. Varje ljud har ett namn som händelserna pekar på. */
public final class OldSoundBank {
    private final Map<String, short[]> cues = new TreeMap<>();

    public OldSoundBank() {
        // steg per underlag
        put("step_grass", Seg.noise(70, 0.22, 0.75));
        put("step_dirt", Seg.noise(60, 0.26, 0.6));
        put("step_stone", Seg.noise(45, 0.3, 0.25), Seg.tone(Wave.SINE, 180, 120, 30, 0.12));
        put("step_wood", Seg.tone(Wave.SINE, 150, 90, 60, 0.3), Seg.noise(30, 0.1, 0.5));
        put("step_earth", Seg.noise(80, 0.24, 0.85));
        put("step_ash", Seg.noise(90, 0.18, 0.5));
        // rörelse
        put("jump", Seg.tone(Wave.SINE, 240, 420, 110, 0.3));
        put("land", Seg.noise(80, 0.35, 0.7), Seg.tone(Wave.SINE, 110, 70, 60, 0.25));
        put("land_hard", Seg.noise(160, 0.6, 0.6), Seg.tone(Wave.SINE, 90, 50, 140, 0.45));
        put("climb", Seg.noise(60, 0.2, 0.5), Seg.rest(90), Seg.noise(70, 0.25, 0.5));
        put("scrape", Seg.noise(260, 0.3, 0.8));
        // saker
        put("pickup", Seg.tone(Wave.TRI, 520, 780, 70, 0.3));
        put("drop", Seg.tone(Wave.SINE, 200, 120, 70, 0.3), Seg.noise(40, 0.15, 0.5));
        put("refuse", Seg.tone(Wave.SQUARE, 150, 130, 90, 0.22), Seg.rest(30), Seg.tone(Wave.SQUARE, 120, 100, 120, 0.22));
        put("eat", Seg.noise(60, 0.25, 0.4), Seg.rest(70), Seg.noise(60, 0.25, 0.4), Seg.rest(70), Seg.noise(70, 0.22, 0.4));
        put("well", Seg.noise(350, 0.25, 0.9), Seg.tone(Wave.SINE, 500, 900, 120, 0.15));
        put("scroll", Seg.noise(220, 0.2, 0.3));
        // dörrar och mekanismer
        put("door_open", Seg.tone(Wave.SAW, 90, 140, 260, 0.2), Seg.noise(60, 0.2, 0.6));
        put("door_locked", Seg.tone(Wave.SQUARE, 140, 140, 50, 0.25), Seg.rest(50), Seg.tone(Wave.SQUARE, 140, 140, 50, 0.25));
        put("unlock", Seg.tone(Wave.SQUARE, 700, 700, 40, 0.25), Seg.rest(60), Seg.tone(Wave.SQUARE, 500, 500, 60, 0.25),
            Seg.tone(Wave.SAW, 90, 140, 220, 0.18));
        put("bolt", Seg.noise(50, 0.4, 0.2), Seg.tone(Wave.SQUARE, 200, 150, 90, 0.25));
        put("chain_up", Seg.tone(Wave.SQUARE, 60, 110, 520, 0.2), Seg.noise(520, 0.12, 0.2));
        put("chain_down", Seg.tone(Wave.SQUARE, 110, 55, 380, 0.22), Seg.noise(120, 0.45, 0.5));
        put("plate", Seg.tone(Wave.SQUARE, 300, 300, 30, 0.3), Seg.noise(40, 0.2, 0.3));
        // strid
        put("swing", Seg.noise(120, 0.3, 0.2));
        put("hit_armour", Seg.tone(Wave.SQUARE, 900, 500, 70, 0.3), Seg.noise(60, 0.3, 0.1));
        put("hit_hound", Seg.noise(90, 0.4, 0.6), Seg.tone(Wave.SAW, 500, 300, 80, 0.2));
        put("hit_scale", Seg.tone(Wave.SQUARE, 1400, 1100, 120, 0.3));
        put("hit_dragon", Seg.noise(120, 0.5, 0.5), Seg.tone(Wave.SAW, 160, 90, 180, 0.35));
        put("hurt", Seg.tone(Wave.SAW, 320, 180, 160, 0.35));
        put("notice", Seg.tone(Wave.SQUARE, 500, 500, 50, 0.2), Seg.tone(Wave.SQUARE, 700, 700, 80, 0.2));
        put("guard_fall", Seg.noise(200, 0.4, 0.3), Seg.tone(Wave.SQUARE, 300, 80, 260, 0.25));
        put("yelp", Seg.tone(Wave.SAW, 700, 300, 180, 0.3));
        // draken
        put("dragon_wake", Seg.tone(Wave.SAW, 60, 140, 500, 0.5), Seg.tone(Wave.SAW, 140, 70, 500, 0.5));
        put("dragon_inhale", new Seg(Wave.NOISE, 0, 0, 480, 0.35, 380, 60, 0.6));
        put("dragon_fire", Seg.noise(1400, 0.5, 0.75));
        put("dragon_crouch", Seg.tone(Wave.SAW, 70, 50, 500, 0.4));
        put("dragon_charge", Seg.noise(110, 0.5, 0.8), Seg.rest(60), Seg.noise(110, 0.5, 0.8), Seg.rest(60), Seg.noise(110, 0.5, 0.8));
        put("dragon_thud", Seg.noise(260, 0.7, 0.8), Seg.tone(Wave.SINE, 70, 40, 240, 0.5));
        put("dragon_stunned", Seg.noise(200, 0.7, 0.6), Seg.tone(Wave.SAW, 120, 60, 700, 0.4));
        put("dragon_tail", Seg.noise(260, 0.45, 0.3));
        put("dragon_tail_coil", new Seg(Wave.NOISE, 0, 0, 420, 0.22, 300, 80, 0.25), Seg.tone(Wave.SAW, 55, 75, 300, 0.3));
        put("dragon_claw_raise", Seg.tone(Wave.SAW, 70, 110, 380, 0.4), new Seg(Wave.NOISE, 0, 0, 200, 0.18, 120, 60, 0.4));
        put("dragon_claw", Seg.noise(90, 0.6, 0.85), Seg.tone(Wave.SAW, 160, 60, 220, 0.4));
        put("dragon_rage", Seg.tone(Wave.SAW, 90, 200, 400, 0.55), Seg.tone(Wave.SAW, 200, 80, 700, 0.55));
        put("dragon_death", Seg.tone(Wave.SAW, 180, 40, 1600, 0.5), Seg.noise(600, 0.3, 0.9));
        // musik
        cues.put("music_title", OldSynth.melody(Wave.TRI, 0.28, 220, 400, 262, 400, 330, 400, 294, 400, 262, 400, 247, 400, 220, 800,
            0, 200, 330, 400, 392, 400, 440, 400, 392, 400, 330, 400, 294, 400, 220, 1000));
        cues.put("music_win", OldSynth.melody(Wave.SQUARE, 0.22, 392, 160, 523, 160, 659, 160, 784, 420, 659, 160, 784, 700));
        cues.put("music_gameover", OldSynth.melody(Wave.TRI, 0.3, 330, 300, 294, 300, 262, 300, 220, 900));
        cues.put("music_key", OldSynth.melody(Wave.SQUARE, 0.2, 523, 90, 659, 90, 784, 200));
        // bakgrund per utrymmestyp
        ambience("amb_forest", 0.1, 0.93, 0.5);
        ambience("amb_burnt", 0.09, 0.9, 0.9);
        ambience("amb_field", 0.12, 0.96, 0.3);
        ambience("amb_yard", 0.08, 0.9, 0.6);
        ambience("amb_room", 0.035, 0.97, 0.2);
        ambience("amb_cellar", 0.03, 0.98, 0.15);
        ambience("amb_tower", 0.07, 0.85, 1.1);
    }

    private void put(String name, Seg... segs) { cues.put(name, OldSynth.render(name.hashCode(), segs)); }

    /** Vindbrus som sväller och sjunker, gjort för att spelas runt. */
    private void ambience(String name, double vol, double lowpass, double swellHz) {
        short[] wind = OldSynth.render(name.hashCode(), new Seg(Wave.NOISE, 0, 0, 4400, vol, 200, 200, lowpass));
        for (int i = 0; i < wind.length; i++) {
            double m = 0.65 + 0.35 * Math.sin(2 * Math.PI * swellHz * i / OldSynth.RATE);
            wind[i] = (short) Math.round(wind[i] * m);
        }
        cues.put(name, OldSynth.loopable(wind, 400));
    }

    public short[] get(String name) { return cues.get(name); }

    public Map<String, short[]> all() { return Collections.unmodifiableMap(cues); }
}
