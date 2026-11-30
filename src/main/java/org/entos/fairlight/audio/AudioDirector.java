package org.entos.fairlight.audio;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.model.SpaceKind;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Översätter spelets händelser till ljud. Samma ljud spelas inte tätare än en viss takt. */
public final class AudioDirector {
    /** Uttalat svar för händelser som ska vara tysta. */
    public static final String NONE = "";

    private final AudioSink sink;
    private final Map<String, Long> lastPlayed = new HashMap<>();
    private String ambience;

    public AudioDirector(AudioSink sink) { this.sink = sink; }

    static String stepSound(String surface) {
        return switch (surface) {
            case "grass" -> "step_grass";
            case "dirt" -> "step_dirt";
            case "plank", "crate", "table", "longtable", "pew", "stool", "barrel", "flourcrate", "log", "stump" -> "step_wood";
            case "earth" -> "step_earth";
            case "ash", "burnt" -> "step_ash";
            default -> "step_stone";
        };
    }

    /** Ljudet för en händelse, eller NONE om händelsen ska vara tyst. playerId avgör vems steg som hörs. */
    public static String cueFor(GameEvent e, int playerId) {
        if (e instanceof GameEvent.Jumped) return "jump";
        if (e instanceof GameEvent.Landed l) return l.body() != playerId || l.height() < 0.3 ? NONE : l.height() >= 1.0 ? "land_hard" : "land";
        if (e instanceof GameEvent.Footstep f) return f.body() == playerId ? stepSound(f.surface()) : NONE;
        if (e instanceof GameEvent.SpaceChanged) return NONE;
        if (e instanceof GameEvent.Climbed) return "climb";
        if (e instanceof GameEvent.PickedUp) return "pickup";
        if (e instanceof GameEvent.PickupRefused) return "refuse";
        if (e instanceof GameEvent.Dropped) return "drop";
        if (e instanceof GameEvent.DropRefused) return "refuse";
        if (e instanceof GameEvent.Pushed) return "scrape";
        if (e instanceof GameEvent.DoorOpened d) {
            return switch (d.how()) {
                case "key" -> "unlock";
                case "bolt" -> "bolt";
                case "mechanism" -> "chain_up";
                default -> "door_open";
            };
        }
        if (e instanceof GameEvent.DoorClosed) return "chain_down";
        if (e instanceof GameEvent.DoorLocked) return "door_locked";
        if (e instanceof GameEvent.TriggerChanged) return "plate";
        if (e instanceof GameEvent.ScrollRead) return "scroll";
        if (e instanceof GameEvent.Consumed) return "eat";
        if (e instanceof GameEvent.WellUsed) return "well";
        if (e instanceof GameEvent.Swing) return "swing";
        if (e instanceof GameEvent.Hit h) {
            return switch (h.targetKind()) {
                case "player" -> "hurt";
                case "dragon" -> "hit_dragon";
                case "hound" -> "hit_hound";
                default -> "hit_armour";
            };
        }
        if (e instanceof GameEvent.Blocked) return "hit_scale";
        if (e instanceof GameEvent.Hurt h) return "fall".equals(h.cause()) ? "hurt" : NONE;
        if (e instanceof GameEvent.Died d) {
            return switch (d.kind()) {
                case "hound" -> "yelp";
                case "guard", "captain" -> "guard_fall";
                default -> NONE;
            };
        }
        if (e instanceof GameEvent.Noticed) return "notice";
        if (e instanceof GameEvent.Dragon d) return "rest".equals(d.what()) ? NONE : "dragon_" + d.what();
        if (e instanceof GameEvent.Won) return "music_win";
        if (e instanceof GameEvent.PlayerDied) return "music_gameover";
        throw new IllegalArgumentException("the event has no sound rule: " + e.getClass().getSimpleName());
    }

    public static String ambienceFor(SpaceKind kind, String floor) {
        return switch (kind) {
            case FOREST -> "burnt".equals(floor) ? "amb_burnt" : "amb_forest";
            case FIELD -> "amb_field";
            case COURTYARD, WALLWALK -> "amb_yard";
            case LOW -> "amb_cellar";
            case TOWER, TOWER_TALL -> "amb_tower";
            default -> "amb_room";
        };
    }

    /** Minsta antal steg mellan två uppspelningar av samma ljud. */
    static int minGap(String cue) {
        if (cue.startsWith("step_")) return 8;
        if (cue.equals("scrape")) return 18;
        if (cue.equals("dragon_fire")) return 60;
        return 3;
    }

    public void handle(List<GameEvent> events, int playerId, long tick) {
        for (GameEvent e : events) {
            String cue = cueFor(e, playerId);
            if (cue.isEmpty()) continue;
            Long last = lastPlayed.get(cue);
            if (last != null && tick - last < minGap(cue) && tick >= last) continue;
            lastPlayed.put(cue, tick);
            sink.play(cue, cue.startsWith("step_") ? 0.6 : 1.0);
        }
    }

    /** Byter bakgrund när den ändras. */
    public void ambience(String cue) {
        if (java.util.Objects.equals(cue, ambience)) return;
        ambience = cue;
        sink.loop(cue);
    }

    public void play(String cue) { sink.play(cue, 1.0); }
}
