package org.entos.fairlight.audio;

import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the game's events into sounds. With the world at hand it picks the sound by what things are made of,
 * places it between the speakers by where it happens, makes it fainter with distance, and varies its pitch a
 * little. The same sound is not played again within a few ticks.
 */
public final class AudioDirector {
    /** The explicit answer for events that make no sound. */
    public static final String NONE = "";

    private final AudioSink sink;
    private final Map<String, Long> lastPlayed = new HashMap<>();
    private String ambience;
    private Room room;

    public AudioDirector(AudioSink sink) { this.sink = sink; }

    static String stepSound(String surface) {
        return switch (surface) {
            case "grass" -> "step_grass";
            case "dirt" -> "step_dirt";
            case "cobble" -> "step_cobble";
            case "plank", "crate", "table", "longtable", "pew", "stool", "barrel", "flourcrate", "log", "stump", "hatch", "cart" -> "step_wood";
            case "earth" -> "step_earth";
            case "ash", "burnt" -> "step_ash";
            default -> "step_stone";
        };
    }

    static String landSound(String surface) {
        String step = stepSound(surface);
        return step.equals("step_wood") ? "land_wood" : step.equals("step_stone") || step.equals("step_cobble") ? "land_stone" : "land_soft";
    }

    /** The sound of an event without knowing the world, or NONE. playerId decides whose steps are heard. */
    public static String cueFor(GameEvent e, int playerId) { return cueFor(e, playerId, null); }

    /** The sound of an event; with the world, by what things are made of. */
    public static String cueFor(GameEvent e, int playerId, World w) {
        if (e instanceof GameEvent.Jumped) return "jump";
        if (e instanceof GameEvent.Landed l) {
            return l.body() != playerId || l.height() < 0.3 ? NONE : l.height() >= 1.0 ? "land_hard" : landSound(l.surface());
        }
        if (e instanceof GameEvent.Footstep f) {
            if (f.body() == playerId) return stepSound(f.surface());
            String k = kind(w, f.body());
            return "guard".equals(k) || "captain".equals(k) ? "step_armour" : "hound".equals(k) ? "step_paw" : NONE;
        }
        if (e instanceof GameEvent.SpaceChanged) return NONE;
        if (e instanceof GameEvent.Climbed) return "climb";
        if (e instanceof GameEvent.PickedUp p) {
            return switch (kind(w, p.item())) {
                case "key" -> "pickup_key";
                case "bread" -> "pickup_bread";
                case "flask" -> "pickup_flask";
                case "scroll" -> "pickup_scroll";
                case "sword" -> "pickup_sword";
                case "weight", "ingot" -> "pickup_metal";
                case "stool" -> "pickup_wood";
                default -> "pickup";
            };
        }
        if (e instanceof GameEvent.PickupRefused) return "refuse";
        if (e instanceof GameEvent.Dropped d) {
            return switch (kind(w, d.item())) {
                case "key", "sword", "weight", "ingot" -> "drop_metal";
                case "stool" -> "drop_wood";
                case "flask" -> "drop_glass";
                default -> "drop_soft";
            };
        }
        if (e instanceof GameEvent.DropRefused) return "refuse";
        if (e instanceof GameEvent.Pushed p) {
            return switch (kind(w, p.target())) {
                case "stoneblock" -> "scrape_stone";
                case "weight", "ingot", "anvil" -> "scrape_metal";
                default -> "scrape_wood";
            };
        }
        if (e instanceof GameEvent.DoorOpened d) {
            return switch (d.how()) {
                case "key" -> "unlock";
                case "bolt" -> "bolt";
                case "mechanism" -> "chain_up";
                default -> "hatch".equals(kind(w, d.door())) ? "hatch_open" : "door_open";
            };
        }
        if (e instanceof GameEvent.DoorClosed) return "chain_down";
        if (e instanceof GameEvent.DoorLocked) return "door_locked";
        if (e instanceof GameEvent.TriggerChanged) return "plate";
        if (e instanceof GameEvent.ScrollRead) return "scroll";
        if (e instanceof GameEvent.Consumed c) return "flask".equals(kind(w, c.item())) ? "drink" : "eat";
        if (e instanceof GameEvent.WellUsed) return "well";
        if (e instanceof GameEvent.Swing s) {
            String k = kind(w, s.body());
            return "guard".equals(k) || "captain".equals(k) ? "swing_heavy" : "hound".equals(k) ? "swing_hound" : "swing";
        }
        if (e instanceof GameEvent.Hit h) {
            return switch (h.targetKind()) {
                case "player" -> "hurt";
                case "dragon" -> "hit_dragon";
                case "hound" -> "hit_hound";
                default -> "hit_armour";
            };
        }
        if (e instanceof GameEvent.Blocked) return "hit_scale";
        if (e instanceof GameEvent.Struck s) {
            return switch (s.material()) {
                case "metal" -> "strike_metal";
                case "stone" -> "strike_stone";
                default -> "strike_wood";
            };
        }
        if (e instanceof GameEvent.Hurt h) return "fall".equals(h.cause()) ? "hurt" : NONE;
        if (e instanceof GameEvent.Died d) {
            return switch (d.kind()) {
                case "hound" -> "yelp";
                case "guard", "captain" -> "guard_fall";
                default -> NONE;
            };
        }
        if (e instanceof GameEvent.Noticed n) return "hound".equals(kind(w, n.body())) ? "notice_hound" : "notice";
        if (e instanceof GameEvent.Dragon d) {
            return switch (d.what()) {
                case "rest" -> NONE;
                case "flap" -> "dragon_wings";
                default -> "dragon_" + d.what();
            };
        }
        if (e instanceof GameEvent.Won) return "music_win";
        if (e instanceof GameEvent.PlayerDied) return "music_gameover";
        throw new IllegalArgumentException("the event has no sound rule: " + e.getClass().getSimpleName());
    }

    private static String kind(World w, int id) {
        if (w == null) return "";
        Body b = w.bodies.get(id);
        return b == null ? "" : b.kind;
    }

    public static String ambienceFor(SpaceKind kind, String floor) { return ambienceFor(kind, floor, false); }

    /** The background of a kind of space, by day or at night. */
    public static String ambienceFor(SpaceKind kind, String floor, boolean night) {
        return switch (kind) {
            case FOREST -> "burnt".equals(floor) ? "amb_burnt" : night ? "amb_forest_night" : "amb_forest";
            case FIELD -> "amb_field";
            case COURTYARD, WALLWALK -> night ? "amb_yard_night" : "amb_yard";
            case LOW -> "amb_cellar";
            case TOWER, TOWER_TALL -> "amb_tower";
            default -> "amb_room";
        };
    }

    /** Fewest ticks between two plays of the same sound. */
    static int minGap(String cue) {
        if (cue.startsWith("step_")) return 8;
        if (cue.startsWith("scrape")) return 18;
        if (cue.equals("dragon_fire") || cue.equals("dragon_strafe")) return 60;
        return 3;
    }

    /** Plays the sounds of a step's events, without placing them: every sound in the middle. */
    public void handle(List<GameEvent> events, int playerId, long tick) {
        for (GameEvent e : events) {
            String cue = cueFor(e, playerId);
            if (cue.isEmpty() || !due(cue, tick)) continue;
            sink.play(Sound.of(cue, cue.startsWith("step_") ? 0.6 : 1.0));
        }
    }

    /** Plays the sounds of a step's events in the world: by material, placed, fainter far away, a little varied. */
    public void handle(List<GameEvent> events, World w) {
        Body player = w.player();
        for (GameEvent e : events) {
            String cue = cueFor(e, w.playerId, w);
            if (cue.isEmpty() || !due(cue, w.tick)) continue;
            Body src = source(e, w);
            double pan = 0, vol = cue.startsWith("step_") ? 0.6 : 1.0, wet = -1;
            if (src != null && player != null && src != player) {
                // across the screen is x - y; one tile is about an eighth of the view's half width
                double across = (src.x - src.y) - (player.x - player.y);
                pan = Math.max(-0.85, Math.min(0.85, across / 9));
                double dx = src.x - player.x, dy = src.y - player.y, dz = src.z - player.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                vol /= 1 + Math.max(0, d - 2.5) * 0.18;
                if (src.spaceId != null && !src.spaceId.equals(player.spaceId)) vol *= 0.5;
                if (d > 6) wet = Math.min(0.5, (room == null ? 0.2 : room.wet()) + 0.1);
            }
            sink.play(new Sound(cue, -1, vol, pan, pitch(cue, w.tick, e), wet));
        }
    }

    private boolean due(String cue, long tick) {
        Long last = lastPlayed.get(cue);
        if (last != null && tick - last < minGap(cue) && tick >= last) return false;
        lastPlayed.put(cue, tick);
        return true;
    }

    /** A little pitch variation for blows, steps and swishes, so repeats differ; none for voices, music and the room. */
    private static double pitch(String cue, long tick, GameEvent e) {
        boolean vary = cue.startsWith("step_") || cue.startsWith("land") || cue.startsWith("swing") || cue.startsWith("hit_")
            || cue.startsWith("strike_") || cue.startsWith("drop_") || cue.startsWith("pickup") || cue.startsWith("scrape");
        if (!vary) return 1;
        long h = (tick * 0x9E3779B97F4A7C15L) ^ cue.hashCode() ^ e.hashCode();
        h ^= h >>> 29;
        double u = ((h >>> 11) & 0xffff) / 65535.0;
        return 1 + (u - 0.5) * 0.08;
    }

    /** The body an event happens at, to place its sound. */
    private static Body source(GameEvent e, World w) {
        int id = -1;
        if (e instanceof GameEvent.Footstep f) id = f.body();
        else if (e instanceof GameEvent.Landed l) id = l.body();
        else if (e instanceof GameEvent.Pushed p) id = p.target();
        else if (e instanceof GameEvent.DoorOpened d) id = d.door();
        else if (e instanceof GameEvent.DoorClosed d) id = d.door();
        else if (e instanceof GameEvent.DoorLocked d) id = d.door();
        else if (e instanceof GameEvent.Swing s) id = s.body();
        else if (e instanceof GameEvent.Hit h) id = h.target();
        else if (e instanceof GameEvent.Blocked b) id = b.target();
        else if (e instanceof GameEvent.Struck s) id = s.target() >= 0 ? s.target() : s.attacker();
        else if (e instanceof GameEvent.Died d) id = d.body();
        else if (e instanceof GameEvent.Noticed n) id = n.body();
        else if (e instanceof GameEvent.Dragon) {
            for (Body b : w.bodies.values()) if ("dragon".equals(b.kind)) return b;
        }
        return id < 0 ? null : w.bodies.get(id);
    }

    /** Changes the background when it changes. */
    public void ambience(String cue) {
        if (java.util.Objects.equals(cue, ambience)) return;
        ambience = cue;
        sink.loop(cue);
    }

    /** Changes the room's echo when the kind of space changes. */
    public void room(SpaceKind kind) {
        Room r = Room.of(kind);
        if (r.equals(room)) return;
        room = r;
        sink.room(r);
    }

    public void play(String cue) { sink.play(Sound.of(cue, 1.0)); }
}
