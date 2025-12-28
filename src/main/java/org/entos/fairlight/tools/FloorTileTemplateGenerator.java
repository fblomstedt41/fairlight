package org.entos.fairlight.tools;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates a template PNG file for floor tiles sprite sheet with grid and labels
 */
public class FloorTileTemplateGenerator {
    
    private static final int TILE_WIDTH = 40;
    private static final int TILE_HEIGHT = 20;
    private static final int TILES_PER_ROW = 8;
    private static final int TOTAL_ROWS = 4;
    private static final int SHEET_WIDTH = TILES_PER_ROW * TILE_WIDTH;  // 320
    private static final int SHEET_HEIGHT = TOTAL_ROWS * TILE_HEIGHT;   // 80
    
    // Floor tile types
    private static final String[] FLOOR_TILES = {
        "GREEN_GRASS", "DARK_GRASS", "BROWN_GRASS", "LIGHT_GRASS",
        "STONE", "COBBLESTONE", "GRAVEL", "DIRT",
        "PLANK_WOOD", "DARK_WOOD", "MOSS", "SAND",
        "WATER", "LAVA", "ICE", "SNOW",
        "BRICK_RED", "BRICK_GRAY", "MARBLE", "TILES",
        "CARPET_RED", "CARPET_BLUE", "CARPET_GREEN", "CARPET_GOLD",
        "METAL", "RUSTY_METAL", "GRID", "VOID",
        "MUD", "CLAY", "ROCK", "CRYSTAL"
    };
    
    // Color scheme
    private static final Color BACKGROUND = new Color(30, 30, 40);
    private static final Color GRID_LINE = new Color(60, 60, 80);
    private static final Color GRID_BOLD = new Color(100, 100, 120);
    private static final Color TEXT_COLOR = new Color(200, 200, 220);
    private static final Color INDEX_COLOR = new Color(150, 200, 255);
    
    public static void main(String[] args) {
        String outputPath = "src/main/resources/sprites/tiles_floor_template.png";
        if (args.length > 0) {
            outputPath = args[0];
        }
        
        System.out.println("Generating floor tiles template...");
        System.out.println("Output: " + outputPath);
        
        BufferedImage template = createTemplate();
        
        try {
            File outputFile = new File(outputPath);
            outputFile.getParentFile().mkdirs();
            ImageIO.write(template, "PNG", outputFile);
            System.out.println("Template created successfully!");
            System.out.println("Size: " + SHEET_WIDTH + "x" + SHEET_HEIGHT + " pixels");
            System.out.println("Grid: " + TILES_PER_ROW + "x" + TOTAL_ROWS + " tiles");
            System.out.println("Total tiles: " + FLOOR_TILES.length);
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
        for (int x = 0; x <= TILES_PER_ROW; x++) {
            int xPos = x * TILE_WIDTH;
            if (x == 0 || x == TILES_PER_ROW) {
                g.setColor(GRID_BOLD);
            } else {
                g.setColor(GRID_LINE);
            }
            g.drawLine(xPos, 0, xPos, SHEET_HEIGHT);
        }
        
        // Draw horizontal lines
        for (int y = 0; y <= TOTAL_ROWS; y++) {
            int yPos = y * TILE_HEIGHT;
            if (y == 0 || y == TOTAL_ROWS) {
                g.setColor(GRID_BOLD);
            } else {
                g.setColor(GRID_LINE);
            }
            g.drawLine(0, yPos, SHEET_WIDTH, yPos);
        }
    }
    
    private static void drawLabels(Graphics2D g) {
        Font indexFont = new Font("Monospaced", Font.BOLD, 10);
        Font labelFont = new Font("SansSerif", Font.PLAIN, 7);
        
        for (int i = 0; i < FLOOR_TILES.length; i++) {
            int row = i / TILES_PER_ROW;
            int col = i % TILES_PER_ROW;
            drawTileLabel(g, row, col, i, FLOOR_TILES[i], indexFont, labelFont);
        }
    }
    
    private static void drawTileLabel(Graphics2D g, int row, int col, int index, 
                                     String tileName, Font indexFont, Font labelFont) {
        int x = col * TILE_WIDTH;
        int y = row * TILE_HEIGHT;
        
        // Draw semi-transparent background for text
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRect(x + 1, y + 1, TILE_WIDTH - 2, TILE_HEIGHT - 2);
        
        // Draw index number (top-left)
        g.setFont(indexFont);
        g.setColor(INDEX_COLOR);
        String indexStr = String.valueOf(index);
        FontMetrics fm = g.getFontMetrics();
        int indexX = x + 2;
        int indexY = y + 12;
        g.drawString(indexStr, indexX, indexY);
        
        // Draw tile name (center, wrapped if needed)
        g.setFont(labelFont);
        g.setColor(TEXT_COLOR);
        FontMetrics labelFm = g.getFontMetrics();
        
        // Split long names
        String[] words = tileName.split("_");
        int lineHeight = 8;
        int startY = y + TILE_HEIGHT / 2 - (words.length - 1) * lineHeight / 2;
        
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            int wordX = x + (TILE_WIDTH - labelFm.stringWidth(word)) / 2;
            int wordY = startY + i * lineHeight;
            g.drawString(word, wordX, wordY);
        }
    }
}

