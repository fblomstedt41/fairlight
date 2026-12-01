package org.entos.fairlight.render;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pictures of people and hounds per pose, frame, direction and look, drawn once with the foot at the world's
 * origin and copied in wherever the figure stands. The least recently used pictures are dropped first.
 */
public final class FigureCache {
    private static final int LIMIT = 2048;
    private static final Map<String, Sprite> CACHE = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Sprite> e) { return size() > LIMIT; }
    };
    private static volatile boolean enabled = true;

    private FigureCache() { }

    public static synchronized Sprite get(String key) { return enabled ? CACHE.get(key) : null; }

    public static synchronized void put(String key, Sprite s) {
        if (enabled) CACHE.put(key, s);
    }

    /** Turns the cache off, so every figure is drawn from scratch. Used to prove the cache changes nothing. */
    public static synchronized void setEnabled(boolean on) {
        enabled = on;
        CACHE.clear();
    }

    public static synchronized int size() { return CACHE.size(); }
}
