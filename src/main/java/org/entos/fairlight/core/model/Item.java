package org.entos.fairlight.core.model;

/** What makes a body an item with an effect. */
public final class Item {
    public enum Type { KEY, SCROLL, FOOD, SWORD, PLAIN }

    public Type type = Type.PLAIN;
    /** For keys: the name of the door it opens. */
    public String opens;
    /** For scrolls: the text. */
    public String text;
    /** For food and drink: the health it gives. */
    public int heal;
    /** Display name. */
    public String label;

    public Item(Type type, String label) {
        this.type = type;
        this.label = label;
    }
}
