package org.entos.fairlight.art;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

/** The game's colours per material and archetype. Unknown keys get a fixed colour derived from the name. */
public final class Palette {
    private static final Map<String, Integer> BASE = new HashMap<>();

    static {
        // floors
        put("flagstone", 0x74747e); put("plank", 0x8c6b45); put("grass", 0x4d7a3c); put("dirt", 0x7b634a);
        put("burnt", 0x3f3833); put("ash", 0x8f8b84); put("cobble", 0x7a776c); put("chapel", 0x7f7686);
        put("earth", 0x5b4a3b);
        // walls
        put("ashlar", 0x90909a); put("treeline", 0x2f5a34); put("burnttrees", 0x4a3f38); put("haze", 0x9a9690);
        put("parapet", 0x86868f); put("frame", 0x6a4a2c);
        // doors
        put("door", 0x7a5532); put("grille", 0x3d3d44); put("portcullis", 0x34343a); put("hatch", 0x6e4f30);
        // figures
        put("player", 0xc9a24b); put("guard", 0x5c6470); put("captain", 0x7a4a4a); put("hound", 0x3a3534);
        put("dragon", 0x7a2f2a); put("dragonhead", 0x8e3a30);
        // things
        put("barrel", 0x7d5a36); put("crate", 0x9a7646); put("flourcrate", 0xb59a6a); put("table", 0x84603a);
        put("longtable", 0x7a5834); put("stool", 0x93703f); put("pew", 0x6f5030); put("stoneblock", 0x9c9a94);
        put("menhir", 0x7f7d78); put("anvil", 0x3c3c42); put("altar", 0xb0aca4); put("cart", 0x6d5233);
        put("bell", 0xb08a3a); put("well", 0x6e6e76); put("winetun", 0x5a3a2a); put("step", 0x82828c);
        put("key", 0xe0c040); put("scroll", 0xe8dcb0); put("bread", 0xc89a54); put("flask", 0x5a8fb0);
        put("weight", 0x4a4a52); put("ingot", 0x5a5a64); put("sword", 0xc8ccd4); put("stump", 0x6b5236);
        put("log", 0x5e4a30); put("plate", 0x5a5a60); put("basket", 0xa8854a); put("forge", 0x4a3a34);
        put("torch", 0xe08a30); put("rack", 0x5e4630); put("trunk", 0x3a302a); put("spring", 0x5a90a8);
        put("hearth", 0x55403a); put("ashpile", 0x77736d);
    }

    private Palette() { }

    private static void put(String k, int rgb) { BASE.put(k, rgb); }

    public static int base(String key) {
        Integer c = BASE.get(key);
        if (c != null) return c;
        int h = key == null ? 7 : key.hashCode();
        int r = 90 + Math.floorMod(h, 90), g = 90 + Math.floorMod(h / 97, 90), b = 90 + Math.floorMod(h / 9409, 90);
        return r << 16 | g << 8 | b;
    }

    private static final Map<Long, Color> SHADES = new java.util.concurrent.ConcurrentHashMap<>();

    public static Color shade(int rgb, double f) {
        long key = ((long) (rgb & 0xffffff) << 16) | Math.round(Math.max(0, Math.min(8, f)) * 1000);
        return SHADES.computeIfAbsent(key, k -> {
            int r = clamp((int) Math.round((rgb >> 16 & 255) * f));
            int g = clamp((int) Math.round((rgb >> 8 & 255) * f));
            int b = clamp((int) Math.round((rgb & 255) * f));
            return new Color(r, g, b);
        });
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
}
