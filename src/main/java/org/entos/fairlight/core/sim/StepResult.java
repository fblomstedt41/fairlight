package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.event.GameEvent;

import java.util.List;

/** The result of a step: what happened. */
public record StepResult(long tick, List<GameEvent> events) { }
