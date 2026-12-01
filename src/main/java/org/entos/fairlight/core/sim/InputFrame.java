package org.entos.fairlight.core.sim;

/** Vilka knappar som hålls nere under ett steg. */
public record InputFrame(int bits) {
    public static final InputFrame NONE = new InputFrame(0);

    public static InputFrame of(Button... buttons) {
        int b = 0;
        for (Button x : buttons) b |= x.bit();
        return new InputFrame(b);
    }

    public boolean has(Button b) { return (bits & b.bit()) != 0; }

    /** Sant om knappen hålls nu men inte hölls i föregående steg. */
    public boolean pressed(Button b, InputFrame previous) { return has(b) && !previous.has(b); }

    public InputFrame with(Button b) { return new InputFrame(bits | b.bit()); }
}
