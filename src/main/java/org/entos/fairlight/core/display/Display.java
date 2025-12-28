package org.entos.fairlight.core.display;

import org.entos.fairlight.core.config.GameConstants;
import org.entos.fairlight.core.config.RenderingConstants;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferStrategy;

/**
 * Main display window for the game.
 * Handles window creation, buffer strategy, and rendering surface.
 * 
 * Note: This class extends JFrame and must be created on the Event Dispatch Thread (EDT)
 * for proper Swing initialization.
 */
public class Display extends JFrame {
    private Canvas canvas;
    private BufferStrategy bufferStrategy;
    
    public Display(int width, int height, String title) {
        setTitle(title);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        
        canvas = new Canvas();
        canvas.setPreferredSize(new Dimension(width, height));
        canvas.setFocusable(true);
        canvas.setIgnoreRepaint(true); // Prevent Swing from auto-painting
        
        // Add listener to create buffer strategy when canvas is ready
        canvas.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (bufferStrategy == null && canvas.getWidth() > 0 && canvas.getHeight() > 0) {
                    createBufferStrategy();
                }
            }
        });
        
        add(canvas);
        pack();
        
        setLocationRelativeTo(null);
        setVisible(true);
        
        // Ensure canvas has a size
        canvas.setSize(width, height);
        
        // Try to create buffer strategy immediately
        createBufferStrategy();
    }
    
    private void createBufferStrategy() {
        if (bufferStrategy != null) {
            return; // Already created
        }
        
        int attempts = 0;
        while (bufferStrategy == null && attempts < RenderingConstants.BUFFER_STRATEGY_MAX_ATTEMPTS) {
            try {
                if (canvas.getWidth() > 0 && canvas.getHeight() > 0) {
                    canvas.createBufferStrategy(RenderingConstants.BUFFER_STRATEGY_BUFFERS);
                    bufferStrategy = canvas.getBufferStrategy();
                }
                if (bufferStrategy == null) {
                    Thread.sleep(RenderingConstants.BUFFER_STRATEGY_RETRY_DELAY_MS);
                    attempts++;
                }
            } catch (Exception e) {
                try {
                    Thread.sleep(RenderingConstants.BUFFER_STRATEGY_RETRY_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
                attempts++;
            }
        }
        
        // Buffer strategy will be created on first render if still null
    }
    
    public Graphics2D getGraphics() {
        if (bufferStrategy == null) {
            createBufferStrategy();
        }
        return (Graphics2D) bufferStrategy.getDrawGraphics();
    }
    
    public void showBuffer() {
        if (bufferStrategy != null && !bufferStrategy.contentsLost()) {
            bufferStrategy.show();
        }
    }
    
    public Canvas getCanvas() {
        return canvas;
    }
    
    public int getWidth() {
        return canvas.getWidth();
    }
    
    public int getHeight() {
        return canvas.getHeight();
    }
}
