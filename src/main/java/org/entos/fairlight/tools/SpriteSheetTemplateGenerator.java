package org.entos.fairlight.tools;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates a template PNG file for the player sprite sheet with grid and labels
 */
public class SpriteSheetTemplateGenerator {
    
    private static final int SPRITE_WIDTH = 64;
    private static final int SPRITE_HEIGHT = 64;
    private static final int SPRITES_PER_ROW = 8;
    private static final int TOTAL_ROWS = 12;
    private static final int SHEET_WIDTH = SPRITES_PER_ROW * SPRITE_WIDTH;  // 512
    private static final int SHEET_HEIGHT = TOTAL_ROWS * SPRITE_HEIGHT;     // 768
    
    // Color scheme
    private static final Color BACKGROUND = new Color(30, 30, 40);
    private static final Color GRID_LINE = new Color(60, 60, 80);
    private static final Color GRID_BOLD = new Color(100, 100, 120);
    private static final Color TEXT_COLOR = new Color(200, 200, 220);
    private static final Color INDEX_COLOR = new Color(150, 200, 255);
    
    public static void main(String[] args) {
        String outputPath = "src/main/resources/sprites/tiles_player_template.png";
        if (args.length > 0) {
            outputPath = args[0];
        }
        
        System.out.println("Generating sprite sheet template...");
        System.out.println("Output: " + outputPath);
        
        BufferedImage template = createTemplate();
        
        try {
            File outputFile = new File(outputPath);
            outputFile.getParentFile().mkdirs();
            ImageIO.write(template, "PNG", outputFile);
            System.out.println("Template created successfully!");
            System.out.println("Size: " + SHEET_WIDTH + "x" + SHEET_HEIGHT + " pixels");
            System.out.println("Grid: " + SPRITES_PER_ROW + "x" + TOTAL_ROWS + " sprites");
        } catch (IOException e) {
            System.err.println("Failed to save template: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static BufferedImage createTemplate() {
        BufferedImage img = new BufferedImage(SHEET_WIDTH, SHEET_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        
        // Enable anti-aliasing for text
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // Fill background
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, SHEET_WIDTH, SHEET_HEIGHT);
        
        // Draw grid
        drawGrid(g);
        
        // Draw labels
        drawLabels(g);
        
        g.dispose();
        return img;
    }
    
    private static void drawGrid(Graphics2D g) {
        g.setColor(GRID_LINE);
        g.setStroke(new BasicStroke(1));
        
        // Draw vertical lines
        for (int x = 0; x <= SPRITES_PER_ROW; x++) {
            int xPos = x * SPRITE_WIDTH;
            if (x == 0 || x == SPRITES_PER_ROW) {
                g.setColor(GRID_BOLD);
            } else {
                g.setColor(GRID_LINE);
            }
            g.drawLine(xPos, 0, xPos, SHEET_HEIGHT);
        }
        
        // Draw horizontal lines
        for (int y = 0; y <= TOTAL_ROWS; y++) {
            int yPos = y * SPRITE_HEIGHT;
            if (y == 0 || y == TOTAL_ROWS) {
                g.setColor(GRID_BOLD);
            } else {
                g.setColor(GRID_LINE);
            }
            g.drawLine(0, yPos, SHEET_WIDTH, yPos);
        }
    }
    
    private static void drawLabels(Graphics2D g) {
        Font indexFont = new Font("Monospaced", Font.BOLD, 12);
        Font labelFont = new Font("SansSerif", Font.PLAIN, 9);
        
        // Row 0: Idle
        drawSpriteLabel(g, 0, 0, 0, "IDLE", "N", indexFont, labelFont);
        drawSpriteLabel(g, 0, 1, 1, "IDLE", "S", indexFont, labelFont);
        drawSpriteLabel(g, 0, 2, 2, "IDLE", "E", indexFont, labelFont);
        drawSpriteLabel(g, 0, 3, 3, "IDLE", "W", indexFont, labelFont);
        
        // Row 1: Walk North
        drawSpriteLabel(g, 1, 0, 8, "WALK", "N-F0", indexFont, labelFont);
        drawSpriteLabel(g, 1, 1, 9, "WALK", "N-F1", indexFont, labelFont);
        drawSpriteLabel(g, 1, 2, 10, "WALK", "N-F2", indexFont, labelFont);
        
        // Row 2: Walk South
        drawSpriteLabel(g, 2, 0, 16, "WALK", "S-F0", indexFont, labelFont);
        drawSpriteLabel(g, 2, 1, 17, "WALK", "S-F1", indexFont, labelFont);
        drawSpriteLabel(g, 2, 2, 18, "WALK", "S-F2", indexFont, labelFont);
        
        // Row 3: Walk East
        drawSpriteLabel(g, 3, 0, 24, "WALK", "E-F0", indexFont, labelFont);
        drawSpriteLabel(g, 3, 1, 25, "WALK", "E-F1", indexFont, labelFont);
        drawSpriteLabel(g, 3, 2, 26, "WALK", "E-F2", indexFont, labelFont);
        
        // Row 4: Walk West
        drawSpriteLabel(g, 4, 0, 32, "WALK", "W-F0", indexFont, labelFont);
        drawSpriteLabel(g, 4, 1, 33, "WALK", "W-F1", indexFont, labelFont);
        drawSpriteLabel(g, 4, 2, 34, "WALK", "W-F2", indexFont, labelFont);
        
        // Row 5: Run North
        drawSpriteLabel(g, 5, 0, 40, "RUN", "N-F0", indexFont, labelFont);
        drawSpriteLabel(g, 5, 1, 41, "RUN", "N-F1", indexFont, labelFont);
        drawSpriteLabel(g, 5, 2, 42, "RUN", "N-F2", indexFont, labelFont);
        
        // Row 6: Run South
        drawSpriteLabel(g, 6, 0, 48, "RUN", "S-F0", indexFont, labelFont);
        drawSpriteLabel(g, 6, 1, 49, "RUN", "S-F1", indexFont, labelFont);
        drawSpriteLabel(g, 6, 2, 50, "RUN", "S-F2", indexFont, labelFont);
        
        // Row 7: Run East
        drawSpriteLabel(g, 7, 0, 56, "RUN", "E-F0", indexFont, labelFont);
        drawSpriteLabel(g, 7, 1, 57, "RUN", "E-F1", indexFont, labelFont);
        drawSpriteLabel(g, 7, 2, 58, "RUN", "E-F2", indexFont, labelFont);
        
        // Row 8: Run West
        drawSpriteLabel(g, 8, 0, 64, "RUN", "W-F0", indexFont, labelFont);
        drawSpriteLabel(g, 8, 1, 65, "RUN", "W-F1", indexFont, labelFont);
        drawSpriteLabel(g, 8, 2, 66, "RUN", "W-F2", indexFont, labelFont);
        
        // Row 9: Jump
        drawSpriteLabel(g, 9, 0, 72, "JUMP", "N", indexFont, labelFont);
        drawSpriteLabel(g, 9, 1, 73, "JUMP", "S", indexFont, labelFont);
        drawSpriteLabel(g, 9, 2, 74, "JUMP", "E", indexFont, labelFont);
        drawSpriteLabel(g, 9, 3, 75, "JUMP", "W", indexFont, labelFont);
        
        // Row 10: Crouch
        drawSpriteLabel(g, 10, 0, 80, "CROUCH", "N", indexFont, labelFont);
        drawSpriteLabel(g, 10, 1, 81, "CROUCH", "S", indexFont, labelFont);
        drawSpriteLabel(g, 10, 2, 82, "CROUCH", "E", indexFont, labelFont);
        drawSpriteLabel(g, 10, 3, 83, "CROUCH", "W", indexFont, labelFont);
        
        // Row 11: Fall
        drawSpriteLabel(g, 11, 0, 88, "FALL", "N", indexFont, labelFont);
        drawSpriteLabel(g, 11, 1, 89, "FALL", "S", indexFont, labelFont);
        drawSpriteLabel(g, 11, 2, 90, "FALL", "E", indexFont, labelFont);
        drawSpriteLabel(g, 11, 3, 91, "FALL", "W", indexFont, labelFont);
    }
    
    private static void drawSpriteLabel(Graphics2D g, int row, int col, int index, 
                                       String action, String detail, 
                                       Font indexFont, Font labelFont) {
        int x = col * SPRITE_WIDTH;
        int y = row * SPRITE_HEIGHT;
        
        // Draw semi-transparent background for text
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(x + 2, y + 2, SPRITE_WIDTH - 4, 30);
        
        // Draw index number (top-left)
        g.setFont(indexFont);
        g.setColor(INDEX_COLOR);
        String indexStr = String.valueOf(index);
        FontMetrics fm = g.getFontMetrics();
        int indexX = x + 4;
        int indexY = y + 15;
        g.drawString(indexStr, indexX, indexY);
        
        // Draw action label (center-top)
        g.setFont(labelFont);
        g.setColor(TEXT_COLOR);
        FontMetrics labelFm = g.getFontMetrics();
        int actionX = x + (SPRITE_WIDTH - labelFm.stringWidth(action)) / 2;
        int actionY = y + 28;
        g.drawString(action, actionX, actionY);
        
        // Draw detail (center-bottom)
        int detailX = x + (SPRITE_WIDTH - labelFm.stringWidth(detail)) / 2;
        int detailY = y + SPRITE_HEIGHT - 8;
        g.drawString(detail, detailX, detailY);
    }
}

