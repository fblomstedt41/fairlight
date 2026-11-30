package org.entos.fairlight.app;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Spelets fönster: en yta på 1280 x 720 bildpunkter. Spelet ritar varje bildruta i en bild i minnet,
 * och fönstret visar den senast färdiga. Spelslingan behöver då aldrig vänta på skärmen.
 */
public final class GameWindow {
    public static final int WIDTH = 1280, HEIGHT = 720;

    private final JFrame frame;
    private final Surface surface = new Surface();
    private final Object lock = new Object();
    private BufferedImage back = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
    private BufferedImage front = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
    public final KeyboardInput keyboard = new KeyboardInput();

    /** Ytan som visar den senast färdiga bildrutan. */
    private final class Surface extends JPanel {
        Surface() {
            // GameWindow. behövs: en JPanel ärver ImageObserver.WIDTH och HEIGHT, som är 1 och 2
            setPreferredSize(new Dimension(GameWindow.WIDTH, GameWindow.HEIGHT));
            setBackground(Color.BLACK);
            setFocusable(true);
            setFocusTraversalKeysEnabled(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            synchronized (lock) {
                g2.drawImage(front, 0, 0, getWidth(), getHeight(), null);
            }
        }
    }

    public GameWindow(String title) {
        frame = new JFrame(title);
        surface.addKeyListener(keyboard);
        surface.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) { keyboard.releaseAll(); }
        });
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.add(surface, BorderLayout.CENTER);
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    public void show() {
        try {
            SwingUtilities.invokeAndWait(() -> {
                frame.setVisible(true);
                surface.requestFocusInWindow();
            });
        } catch (Exception e) {
            throw new IllegalStateException("the window could not be shown", e);
        }
    }

    /** Ytan som tar emot tangenter och mus. */
    public JComponent surface() { return surface; }

    /** Ritar en bildruta i minnet och visar den. painter får en yta på WIDTH x HEIGHT. */
    public void paint(Consumer<Graphics2D> painter) {
        Graphics2D g = back.createGraphics();
        try {
            painter.accept(g);
        } finally {
            g.dispose();
        }
        synchronized (lock) {
            BufferedImage t = front;
            front = back;
            back = t;
        }
        surface.repaint();
    }

    /** Lägger en panel till höger om spelytan. Används av editorn. */
    public void dock(JComponent panel) {
        SwingUtilities.invokeLater(() -> {
            frame.add(panel, BorderLayout.EAST);
            frame.pack();
            surface.requestFocusInWindow();
        });
    }

    public void undock(JComponent panel) {
        SwingUtilities.invokeLater(() -> {
            frame.remove(panel);
            frame.pack();
            surface.requestFocusInWindow();
        });
    }

    public JFrame frame() { return frame; }

    public void close() { frame.dispose(); }
}
