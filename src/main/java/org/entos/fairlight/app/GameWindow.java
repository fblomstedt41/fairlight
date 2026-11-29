package org.entos.fairlight.app;

import javax.swing.JFrame;
import javax.swing.WindowConstants;
import java.awt.Canvas;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.image.BufferStrategy;
import java.util.function.Consumer;

/** Spelets fönster: en yta på 1280 x 720 bildpunkter med dubbel buffring. */
public final class GameWindow {
    public static final int WIDTH = 1280, HEIGHT = 720;

    private final JFrame frame;
    private final Canvas canvas;
    public final KeyboardInput keyboard = new KeyboardInput();

    public GameWindow(String title) {
        frame = new JFrame(title);
        canvas = new Canvas();
        canvas.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        canvas.setFocusTraversalKeysEnabled(false);
        canvas.setIgnoreRepaint(true);
        canvas.addKeyListener(keyboard);
        canvas.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) { keyboard.releaseAll(); }
        });
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.add(canvas, java.awt.BorderLayout.CENTER);
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    public void show() {
        frame.setVisible(true);
        canvas.createBufferStrategy(2);
        canvas.requestFocus();
    }

    public Canvas canvas() { return canvas; }

    /** Lägger en panel till höger om spelytan. Används av editorn. */
    public void dock(javax.swing.JComponent panel) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            frame.add(panel, java.awt.BorderLayout.EAST);
            frame.pack();
            canvas.requestFocus();
        });
    }

    public void undock(javax.swing.JComponent panel) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            frame.remove(panel);
            frame.pack();
            canvas.requestFocus();
        });
    }

    public JFrame frame() { return frame; }

    /** Ritar en bildruta. painter får en yta på WIDTH x HEIGHT. */
    public void paint(Consumer<Graphics2D> painter) {
        BufferStrategy bs = canvas.getBufferStrategy();
        if (bs == null) return;
        do {
            do {
                Graphics2D g = (Graphics2D) bs.getDrawGraphics();
                try {
                    painter.accept(g);
                } finally {
                    g.dispose();
                }
            } while (bs.contentsRestored());
            bs.show();
        } while (bs.contentsLost());
        java.awt.Toolkit.getDefaultToolkit().sync();
    }

    public void close() { frame.dispose(); }
}
