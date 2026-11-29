package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;

import java.util.List;

/**
 * Avgör vilket utrymme en låda tillhör. Lådan stannar i sitt utrymme tills mittpunkten
 * är en marginal utanför, så att tillhörigheten inte växlar fram och tillbaka på en tröskel.
 */
public final class Membership {
    private Membership() { }

    public static void update(World world, Rules rules, Body b, List<GameEvent> events) {
        Space current = b.spaceId == null ? null : world.spaces.get(b.spaceId);
        if (current != null
            && current.contains(b.x, b.y, b.z, rules.membershipMargin, rules.membershipMarginZ)) {
            return;
        }
        Space next = world.spaceAt(b.x, b.y, b.z);
        if (next == null || next == current) return;
        String from = b.spaceId;
        b.spaceId = next.id;
        if (from != null) events.add(new GameEvent.SpaceChanged(b.id, from, next.id));
    }
}
