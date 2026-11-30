package org.entos.fairlight.render;

import java.util.concurrent.ConcurrentHashMap;

/** Pictures of things that never move, drawn once and kept. Shared and safe across threads. */
public final class SpriteCache {
    private static final int LIMIT = 6000;
    private static final ConcurrentHashMap<String, Sprite> CACHE = new ConcurrentHashMap<>();
    private static volatile boolean enabled = true;

    private SpriteCache() { }

    public static Sprite get(String key) { return enabled ? CACHE.get(key) : null; }

    public static void put(String key, Sprite s) {
        if (!enabled) return;
        if (CACHE.size() > LIMIT) CACHE.clear();
        CACHE.put(key, s);
    }

    /** Turns the cache off, so every picture is drawn from scratch. Used to prove the cache changes nothing. */
    public static void setEnabled(boolean on) {
        enabled = on;
        CACHE.clear();
    }

    public static int size() { return CACHE.size(); }
}
