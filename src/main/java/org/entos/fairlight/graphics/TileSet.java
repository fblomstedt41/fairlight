package org.entos.fairlight.graphics;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * Tile set definitions inspired by legacy Fairlight project
 */
public class TileSet {
    public final int SPRITE_WIDTH;
    public final int SPRITE_HEIGHT;
    public final int TITLE_HEIGHT; // Height offset for isometric rendering
    public BufferedImage image;
    
    private String path;
    
    // Legacy tile definitions
    public static TileSet floor_grass = new TileSet("/sprites/tiles_01.png", 40, 20, 5);
    public static TileSet floor_wood = new TileSet("/sprites/tiles_02.png", 40, 20, 0);
    public static TileSet wall_brick = new TileSet("/sprites/tiles_wall01.png", 20, 29, 9);
    public static TileSet wall_rock = new TileSet("/sprites/tiles_wall02.png", 20, 29, 9);
    public static TileSet shelf = new TileSet("/sprites/tiles_shelf01.png", 40, 20, 0);
    public static TileSet table = new TileSet("/sprites/tiles_table01.png", 95, 82, 35);
    public static TileSet player = new TileSet("/sprites/tiles_player.png", 52, 113, 97);
    
    public TileSet(String path, int width, int height, int titleHeight) {
        this.path = path;
        this.SPRITE_WIDTH = width;
        this.SPRITE_HEIGHT = height;
        this.TITLE_HEIGHT = titleHeight;
        load();
    }
    
    private void load() {
        try {
            InputStream is = TileSet.class.getResourceAsStream(path);
            if (is == null) {
                image = createPlaceholder(SPRITE_WIDTH, SPRITE_HEIGHT);
                return;
            }
            image = ImageIO.read(is);
        } catch (IOException e) {
            image = createPlaceholder(SPRITE_WIDTH, SPRITE_HEIGHT);
        } catch (Exception e) {
            image = createPlaceholder(SPRITE_WIDTH, SPRITE_HEIGHT);
        }
    }
    
    /**
     * Get a tile from the sprite sheet at specific position
     */
    public BufferedImage getTile(int posX, int posY) {
        if (image == null) return createPlaceholder(SPRITE_WIDTH, SPRITE_HEIGHT);
        
        BufferedImage tile = new BufferedImage(SPRITE_WIDTH, SPRITE_HEIGHT, image.getType());
        java.awt.Graphics2D g2d = tile.createGraphics();
        g2d.drawImage(image,
            0, 0,
            SPRITE_WIDTH, SPRITE_HEIGHT,
            posX * SPRITE_WIDTH, posY * SPRITE_HEIGHT,
            posX * SPRITE_WIDTH + SPRITE_WIDTH, posY * SPRITE_HEIGHT + SPRITE_HEIGHT,
            null);
        g2d.dispose();
        return tile;
    }
    
    private BufferedImage createPlaceholder(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(100, 100, 150));
        g.fillRect(0, 0, width, height);
        g.setColor(java.awt.Color.WHITE);
        g.drawRect(0, 0, width - 1, height - 1);
        g.dispose();
        return img;
    }
}

