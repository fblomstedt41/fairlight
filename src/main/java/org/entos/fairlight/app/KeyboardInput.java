package org.entos.fairlight.app;

import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.concurrent.atomic.AtomicInteger;

/** Translates keys to the game's buttons. The state is read thread-safely once per step. */
public final class KeyboardInput implements KeyListener {
    private final AtomicInteger bits = new AtomicInteger();
    /** Buttons pressed since the last reading, so a quick tap is never missed. */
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

    /** The buttons for the next step: those held now, plus those pressed and released since last time. */
    public InputFrame poll() {
        return new InputFrame(bits.get() | tapped.getAndSet(0));
    }

    public void releaseAll() {
        bits.set(0);
        tapped.set(0);
    }
}
