package org.entos.fairlight.core.event;

/** Something that happened during a step. The core hands these out; sound, effects and tests read them. */
public sealed interface GameEvent {
    record Jumped(int body) implements GameEvent { }
    record Landed(int body, double height, String surface) implements GameEvent { }
    record Footstep(int body, String surface) implements GameEvent { }
    record SpaceChanged(int body, String from, String to) implements GameEvent { }
    record Climbed(int body) implements GameEvent { }
    record PickedUp(int body, int item) implements GameEvent { }
    record PickupRefused(int body, String reason) implements GameEvent { }
    record Dropped(int body, int item) implements GameEvent { }
    record DropRefused(int body) implements GameEvent { }
    record Pushed(int body, int target, String surface) implements GameEvent { }
    record DoorOpened(int door, String how) implements GameEvent { }
    record DoorClosed(int door) implements GameEvent { }
    record DoorLocked(int door) implements GameEvent { }
    record TriggerChanged(String trigger, boolean active) implements GameEvent { }
    record ScrollRead(int item, String text) implements GameEvent { }
    record Consumed(int body, int item, int healed) implements GameEvent { }
    record WellUsed(int body, int healed) implements GameEvent { }
    record Swing(int body) implements GameEvent { }
    record Hit(int attacker, int target, int damage, String targetKind) implements GameEvent { }
    record Blocked(int attacker, int target) implements GameEvent { }
    /** The sword struck something that is not a creature: target is its body, or -1 for a wall; material is wood, stone or metal. */
    record Struck(int attacker, int target, String material) implements GameEvent { }
    record Hurt(int body, int damage, String cause) implements GameEvent { }
    record Died(int body, String kind) implements GameEvent { }
    record Noticed(int body) implements GameEvent { }
    record Dragon(String what) implements GameEvent { }
    record Won() implements GameEvent { }
    record PlayerDied() implements GameEvent { }
}
