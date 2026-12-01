package org.entos.fairlight.audio;

import org.entos.fairlight.core.model.SpaceKind;

/** How a space sounds: how long its echo lasts (seconds to fade by 60 dB), how dull it is (0..1), and how much of it is heard. */
public record Room(double seconds, double damp, double wet) {
    public static final Room OUTSIDE = new Room(0.6, 0.6, 0.06);

    /** Small stone rooms ring short and hard, the hall longer, the cellar dull, the towers echo; outdoors is dry. */
    public static Room of(SpaceKind kind) {
        return switch (kind) {
            case ROOM -> new Room(0.9, 0.35, 0.22);
            case CORRIDOR -> new Room(1.0, 0.3, 0.25);
            case HALL -> new Room(1.6, 0.4, 0.28);
            case LOW -> new Room(0.8, 0.7, 0.2);
            case TOWER -> new Room(1.4, 0.3, 0.3);
            case TOWER_TALL -> new Room(2.0, 0.3, 0.34);
            case WALLWALK, COURTYARD -> new Room(0.9, 0.5, 0.1);
            default -> OUTSIDE;
        };
    }
}
