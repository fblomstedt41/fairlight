package org.entos.fairlight.tools;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates a template PNG file for 3D objects sprite sheet with grid and labels
 */
public class ObjectSpriteTemplateGenerator {
    
    private static final int SPRITE_WIDTH = 64;
    private static final int SPRITE_HEIGHT = 64;
    private static final int SPRITES_PER_ROW = 8;
    private static final int TOTAL_ROWS = 12;
    private static final int SHEET_WIDTH = SPRITES_PER_ROW * SPRITE_WIDTH;  // 512
    private static final int SHEET_HEIGHT = TOTAL_ROWS * SPRITE_HEIGHT;     // 768
    
    // 3D Object types (96 objects total)
    private static final String[] OBJECTS = {
        // Row 0: Light sources
        "TORCH", "CANDLE", "LANTERN", "BRAZIER", "FIRE_PIT", "GLOWING_ORB", "CRYSTAL_LIGHT", "MAGIC_LAMP",
        // Row 1: Rocks and stones
        "SMALL_ROCK", "MEDIUM_ROCK", "LARGE_BOULDER", "STONE_PILE", "GRAVEL_PILE", "CRYSTAL_SHARD", "GEM_STONE", "PRECIOUS_STONE",
        // Row 2: Nature
        "TREE_SMALL", "TREE_LARGE", "BUSH", "FERN", "FLOWERS", "MUSHROOM", "LOG", "STUMP",
        // Row 3: Containers
        "BARREL", "CRATE", "CHEST_WOOD", "CHEST_METAL", "SACK", "BAG", "BASKET", "POT",
        // Row 4: Furniture
        "TABLE_SMALL", "TABLE_LARGE", "CHAIR", "STOOL", "BED", "BENCH", "CABINET", "WARDROBE",
        // Row 5: Kitchen items
        "PITCHER", "JUG", "BOWL", "PLATE", "CUP", "MUG", "BREAD_LOAF", "APPLE",
        // Row 6: Tools and weapons
        "KEY", "LOCKPICK", "KNIFE", "SWORD", "SHIELD", "HELMET", "AXE", "HAMMER",
        // Row 7: Decorative items
        "FLAG", "BANNER", "TAPESTRY", "PAINTING", "SCROLL", "BOOK", "CANDELABRA", "VASE",
        // Row 8: Special items
        "DIAMOND", "CROSS", "AMULET", "RING", "COIN", "TREASURE_CHEST", "SKULL", "BONE",
        // Row 9: Structures
        "WELL", "FOUNTAIN", "STATUE", "PILLAR", "ARCH", "GATE", "DOOR_WOOD", "DOOR_METAL",
        // Row 10: Wall-mounted
        "SHELF_WALL", "TORCH_WALL", "SIGN", "SHIELD_WALL", "SWORD_WALL", "TROPHY", "MIRROR", "CLOCK",
        // Row 11: Miscellaneous
        "LADDER", "ROPE", "CHAIN", "ANVIL", "FORGE", "BELL", "GONG", "DRUM"
    };
    
    // Color scheme
    private static final Color BACKGROUND = new Color(30, 30, 40);
    private static final Color GRID_LINE = new Color(60, 60, 80);
    private static final Color GRID_BOLD = new Color(100, 100, 120);
    private static final Color TEXT_COLOR = new Color(200, 200, 220);
    private static final Color INDEX_COLOR = new Color(150, 200, 255);
    
    public static void main(String[] args) {
        String outputPath = "src/main/resources/sprites/tiles_objects_template.png";
        if (args.length > 0) {
            outputPath = args[0];
        }
        
        System.out.println("Generating 3D objects template...");
        System.out.println("Output: " + outputPath);
        
        BufferedImage template = createTemplate();
        
        try {
            File outputFile = new File(outputPath);
            outputFile.getParentFile().mkdirs();
            ImageIO.write(template, "PNG", outputFile);
            System.out.println("Template created successfully!");
            System.out.println("Size: " + SHEET_WIDTH + "x" + SHEET_HEIGHT + " pixels");
            System.out.println("Grid: " + SPRITES_PER_ROW + "x" + TOTAL_ROWS + " sprites");
            System.out.println("Total objects: " + OBJECTS.length);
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
        
        for (int i = 0; i < OBJECTS.length; i++) {
            int row = i / SPRITES_PER_ROW;
            int col = i % SPRITES_PER_ROW;
            drawSpriteLabel(g, row, col, i, OBJECTS[i], indexFont, labelFont);
        }
    }
    
    private static void drawSpriteLabel(Graphics2D g, int row, int col, int index, 
                                       String objectName, Font indexFont, Font labelFont) {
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
        
        // Draw object name (center-top)
        g.setFont(labelFont);
        g.setColor(TEXT_COLOR);
        FontMetrics labelFm = g.getFontMetrics();
        
        // Split long names
        String[] words = objectName.split("_");
        int lineHeight = 10;
        int startY = y + 28;
        
        for (int i = 0; i < Math.min(words.length, 2); i++) {
            String word = words[i];
            int wordX = x + (SPRITE_WIDTH - labelFm.stringWidth(word)) / 2;
            int wordY = startY + i * lineHeight;
            g.drawString(word, wordX, wordY);
        }
        
        // Draw remaining text at bottom if needed
        if (words.length > 2) {
            String remaining = words[2];
            if (words.length > 3) remaining += "...";
            int wordX = x + (SPRITE_WIDTH - labelFm.stringWidth(remaining)) / 2;
            int wordY = y + SPRITE_HEIGHT - 8;
            g.drawString(remaining, wordX, wordY);
        }
    }
}

