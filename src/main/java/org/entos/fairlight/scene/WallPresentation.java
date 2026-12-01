package org.entos.fairlight.scene;

import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.Wall;

/** Hur en vägg ska visas sedd från ett visst utrymme. */
public enum WallPresentation {
    /** Bakre vägg: ritas hel. */
    FAR,
    /** Främre vägg: antyds med sockel och dörrkarmar. */
    NEAR,
    /** Hör inte till utrymmet. */
    NONE;

    private static final double EPS = 1e-6;

    public static WallPresentation of(Wall w, Space s) {
        if (w.baseZ >= s.zMax() - EPS || w.topZ() <= s.floorZ + EPS) return NONE;
        double lo = w.alongX ? s.minX : s.minY, hi = w.alongX ? s.maxX : s.maxY;
        if (w.to <= lo + EPS || w.from >= hi - EPS) return NONE;
        double far = w.alongX ? s.minY : s.minX, near = w.alongX ? s.maxY : s.maxX;
        if (Math.abs(w.at - far) < EPS) return FAR;
        if (Math.abs(w.at - near) < EPS) return NEAR;
        return NONE;
    }
}
