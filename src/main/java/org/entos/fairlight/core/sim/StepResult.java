package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.event.GameEvent;

import java.util.List;

/** Resultatet av ett steg: det som hände. */
public record StepResult(long tick, List<GameEvent> events) { }
