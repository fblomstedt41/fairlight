package org.entos.fairlight.core.model;

/** Det som gör en låda till ett föremål med verkan. */
public final class Item {
    public enum Type { KEY, SCROLL, FOOD, SWORD, PLAIN }

    public Type type = Type.PLAIN;
    /** För nycklar: namnet på dörren den öppnar. */
    public String opens;
    /** För rullar: texten. */
    public String text;
    /** För mat och dryck: hälsa som ges. */
    public int heal;
    /** Visningsnamn. */
    public String label;

    public Item(Type type, String label) {
        this.type = type;
        this.label = label;
    }
}
