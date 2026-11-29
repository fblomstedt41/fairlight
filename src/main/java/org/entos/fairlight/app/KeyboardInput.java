package org.entos.fairlight.app;

import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.concurrent.atomic.AtomicInteger;

/** Översätter tangenter till spelets knappar. Tillståndet läses trådsäkert en gång per steg. */
public final class KeyboardInput implements KeyListener {
    private final AtomicInteger bits = new AtomicInteger();
    /** Knappar som tryckts sedan förra avläsningen, så att ett snabbt tryck aldrig missas. */
    private final AtomicInteger tapped = new AtomicInteger();

    public static Button map(int keyCode) {
        return switch (keyCode) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> Button.UP;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> Button.DOWN;
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> Button.LEFT;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> Button.RIGHT;
            case KeyEvent.VK_SHIFT -> Button.RUN;
            case KeyEvent.VK_SPACE -> Button.JUMP;
            case KeyEvent.VK_J, KeyEvent.VK_X -> Button.ATTACK;
            case KeyEvent.VK_E -> Button.USE;
            case KeyEvent.VK_Q -> Button.DROP;
            case KeyEvent.VK_R -> Button.EAT;
            case KeyEvent.VK_I, KeyEvent.VK_TAB -> Button.INVENTORY;
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_P -> Button.PAUSE;
            case KeyEvent.VK_ENTER -> Button.CONFIRM;
            case KeyEvent.VK_1 -> Button.SLOT1;
            case KeyEvent.VK_2 -> Button.SLOT2;
            case KeyEvent.VK_3 -> Button.SLOT3;
            case KeyEvent.VK_4 -> Button.SLOT4;
            case KeyEvent.VK_5 -> Button.SLOT5;
            default -> null;
        };
    }

    @Override
    public void keyPressed(KeyEvent e) {
        Button b = map(e.getKeyCode());
        if (b != null) {
            bits.getAndUpdate(v -> v | b.bit());
            tapped.getAndUpdate(v -> v | b.bit());
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        Button b = map(e.getKeyCode());
        if (b != null) bits.getAndUpdate(v -> v & ~b.bit());
    }

    @Override
    public void keyTyped(KeyEvent e) { }

    /** Knapparna för nästa steg: de som hålls nu, plus de som hann tryckas och släppas sedan sist. */
    public InputFrame poll() {
        return new InputFrame(bits.get() | tapped.getAndSet(0));
    }

    public void releaseAll() {
        bits.set(0);
        tapped.set(0);
    }
}
