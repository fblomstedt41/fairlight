package org.entos.fairlight.ui;

import org.entos.fairlight.entities.Player;
import org.entos.fairlight.inventory.Inventory;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Handles all UI rendering (HUD, menus, inventory)
 */
public class GameUI {
    private Font defaultFont;
    private Font titleFont;
    
    public GameUI() {
        defaultFont = new Font("Arial", Font.PLAIN, 14);
        titleFont = new Font("Arial", Font.BOLD, 24);
    }
    
    public void renderHUD(Graphics2D g, int width, int height, Player player, Inventory inventory, org.entos.fairlight.world.data.Room currentRoom) {
        // Health bar (RPG style)
        renderHealthBar(g, 20, 20, player);
        
        // Room info
        if (currentRoom != null) {
            renderRoomInfo(g, 20, 60, currentRoom);
        }
        
        // Inventory indicator
        renderInventoryIndicator(g, width - 200, 20, inventory);
    }
    
    private void renderHealthBar(Graphics2D g, int x, int y, Player player) {
        int barWidth = 250;
        int barHeight = 28;
        
        // RPG-style health bar with border
        // Outer border (dark)
        g.setColor(new Color(20, 20, 20));
        g.fillRect(x - 2, y - 2, barWidth + 4, barHeight + 4);
        
        // Background (dark red)
        g.setColor(new Color(40, 10, 10));
        g.fillRect(x, y, barWidth, barHeight);
        
        // Health fill with gradient effect
        double healthPercent = (double)player.getHealth() / player.getMaxHealth();
        int fillWidth = (int)(barWidth * healthPercent);
        
        if (fillWidth > 0) {
            // Main health color
            Color healthColor;
            if (healthPercent > 0.6) {
                healthColor = new Color(0, 200, 50); // Green
            } else if (healthPercent > 0.3) {
                healthColor = new Color(255, 200, 0); // Yellow/Orange
            } else {
                healthColor = new Color(200, 0, 0); // Red
            }
            
            // Fill with gradient
            g.setColor(healthColor);
            g.fillRect(x + 2, y + 2, fillWidth - 4, barHeight - 4);
            
            // Highlight on top
            g.setColor(new Color(
                Math.min(255, healthColor.getRed() + 50),
                Math.min(255, healthColor.getGreen() + 50),
                Math.min(255, healthColor.getBlue() + 50)
            ));
            g.fillRect(x + 2, y + 2, fillWidth - 4, 4);
        }
        
        // Inner border (light)
        g.setColor(new Color(150, 150, 150));
        g.drawRect(x + 1, y + 1, barWidth - 2, barHeight - 2);
        
        // Outer border (bright)
        g.setColor(new Color(100, 100, 100));
        g.drawRect(x, y, barWidth, barHeight);
        
        // Text with shadow
        g.setFont(new Font("Arial", Font.BOLD, 14));
        
        // Shadow
        g.setColor(new Color(0, 0, 0, 150));
        String healthText = "LIFE: " + player.getHealth() + "/" + player.getMaxHealth();
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (barWidth - fm.stringWidth(healthText)) / 2;
        g.drawString(healthText, textX + 1, y + barHeight / 2 + 5);
        
        // Main text
        g.setColor(Color.WHITE);
        g.drawString(healthText, textX, y + barHeight / 2 + 4);
    }
    
    private void renderRoomInfo(Graphics2D g, int x, int y, org.entos.fairlight.world.data.Room room) {
        // RPG-style room info panel
        int panelWidth = 300;
        int panelHeight = 50;
        
        // Background with border
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(x - 2, y - 2, panelWidth + 4, panelHeight + 4);
        g.setColor(new Color(40, 40, 60));
        g.fillRect(x, y, panelWidth, panelHeight);
        g.setColor(new Color(100, 100, 120));
        g.drawRect(x, y, panelWidth, panelHeight);
        
        // Room name
        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.setColor(new Color(200, 180, 100)); // Gold color
        String roomName = room.getName() != null ? room.getName() : room.getId();
        g.drawString("LOCATION: " + roomName, x + 10, y + 22);
        
        // Room description (if available from level definition)
        if (room.getFloorLevel() > 0) {
            g.setFont(new Font("Arial", Font.PLAIN, 11));
            g.setColor(new Color(180, 180, 180));
            g.drawString("Floor: " + room.getFloorLevel(), x + 10, y + 38);
        }
    }
    
    private void renderInventoryIndicator(Graphics2D g, int x, int y, Inventory inventory) {
        // RPG-style inventory indicator
        int panelWidth = 200;
        int panelHeight = 40;
        
        // Background with border
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(x - 2, y - 2, panelWidth + 4, panelHeight + 4);
        g.setColor(new Color(40, 40, 60));
        g.fillRect(x, y, panelWidth, panelHeight);
        g.setColor(new Color(100, 100, 120));
        g.drawRect(x, y, panelWidth, panelHeight);
        
        // Icon/Text
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.setColor(new Color(200, 180, 100)); // Gold color
        String invText = "INVENTORY: " + inventory.getSize() + "/" + inventory.getMaxSize();
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (panelWidth - fm.stringWidth(invText)) / 2;
        g.drawString(invText, textX, y + 25);
        
        // Hint
        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.setColor(new Color(150, 150, 150));
        g.drawString("Press I", x + (panelWidth - fm.stringWidth("Press I")) / 2, y + 38);
    }
    
    public void renderInventory(Graphics2D g, int width, int height, Inventory inventory) {
        // Semi-transparent background (darker for RPG feel)
        g.setColor(new Color(0, 0, 0, 220));
        g.fillRect(0, 0, width, height);
        
        // RPG-style inventory panel
        int panelWidth = 500;
        int panelHeight = 400;
        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;
        
        // Outer border (dark)
        g.setColor(new Color(20, 20, 20));
        g.fillRect(panelX - 4, panelY - 4, panelWidth + 8, panelHeight + 8);
        
        // Main panel background
        g.setColor(new Color(30, 30, 45));
        g.fillRect(panelX, panelY, panelWidth, panelHeight);
        
        // Inner border (bright)
        g.setColor(new Color(150, 150, 150));
        g.drawRect(panelX + 2, panelY + 2, panelWidth - 4, panelHeight - 4);
        
        // Outer border (medium)
        g.setColor(new Color(100, 100, 120));
        g.drawRect(panelX, panelY, panelWidth, panelHeight);
        
        // Title with shadow
        g.setFont(new Font("Arial", Font.BOLD, 32));
        String title = "INVENTORY";
        FontMetrics fm = g.getFontMetrics();
        int titleX = panelX + (panelWidth - fm.stringWidth(title)) / 2;
        
        // Shadow
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(title, titleX + 2, panelY + 38);
        
        // Main title
        g.setColor(new Color(200, 150, 50)); // Gold
        g.drawString(title, titleX, panelY + 36);
        
        // Items list
        g.setFont(new Font("Arial", Font.PLAIN, 16));
        int itemY = panelY + 80;
        int itemNumber = 1;
        
        if (inventory.getItems().isEmpty()) {
            g.setColor(new Color(150, 150, 150));
            g.drawString("Your inventory is empty", panelX + 30, itemY);
        } else {
            for (var item : inventory.getItems()) {
                // Item number
                g.setColor(new Color(200, 180, 100));
                g.drawString(String.valueOf(itemNumber) + ".", panelX + 30, itemY);
                
                // Item name
                g.setColor(Color.WHITE);
                g.drawString(item.getName(), panelX + 60, itemY);
                
                itemY += 30;
                itemNumber++;
            }
        }
        
        // Stats at bottom
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.setColor(new Color(150, 150, 150));
        String stats = "Items: " + inventory.getSize() + " / " + inventory.getMaxSize();
        int statsX = panelX + (panelWidth - fm.stringWidth(stats)) / 2;
        g.drawString(stats, statsX, panelY + panelHeight - 50);
        
        // Instructions
        g.setColor(new Color(200, 150, 50));
        g.setFont(new Font("Arial", Font.BOLD, 14));
        String instruction = "Press I or ESC to close";
        fm = g.getFontMetrics();
        int instX = panelX + (panelWidth - fm.stringWidth(instruction)) / 2;
        g.drawString(instruction, instX, panelY + panelHeight - 20);
    }
    
    public void renderStartMenu(Graphics2D g, int width, int height, int selectedIndex) {
        // RPG-style background with gradient
        java.awt.GradientPaint gradient = new java.awt.GradientPaint(
            0, 0, new Color(10, 10, 20),
            0, height, new Color(30, 20, 40)
        );
        g.setPaint(gradient);
        g.fillRect(0, 0, width, height);
        
        // Decorative border
        g.setColor(new Color(100, 80, 60));
        g.setStroke(new java.awt.BasicStroke(3));
        g.drawRect(10, 10, width - 20, height - 20);
        g.setStroke(new java.awt.BasicStroke(1));
        
        // Title with shadow and glow effect
        g.setFont(new Font("Arial", Font.BOLD, 64));
        String title = "FAIRLIGHT";
        FontMetrics fm = g.getFontMetrics();
        int titleX = (width - fm.stringWidth(title)) / 2;
        
        // Glow effect (multiple layers)
        for (int i = 3; i > 0; i--) {
            g.setColor(new Color(200, 150, 50, 50 / i));
            g.drawString(title, titleX, 150 + i);
        }
        
        // Shadow
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(title, titleX + 3, 153);
        
        // Main title
        g.setColor(new Color(255, 200, 50)); // Bright gold
        g.drawString(title, titleX, 150);
        
        // Subtitle with shadow
        g.setFont(new Font("Arial", Font.PLAIN, 20));
        g.setColor(new Color(0, 0, 0, 150));
        String subtitle = "ZX Spectrum 48k Clone";
        fm = g.getFontMetrics();
        int subtitleX = (width - fm.stringWidth(subtitle)) / 2;
        g.drawString(subtitle, subtitleX + 1, 201);
        
        g.setColor(new Color(200, 200, 200));
        g.drawString(subtitle, subtitleX, 200);
        
        // RPG-style menu options
        String[] options = {"Start Game", "Quit"};
        int startY = 320;
        int optionSpacing = 70;
        
        for (int i = 0; i < options.length; i++) {
            fm = g.getFontMetrics();
            int optionX = (width - fm.stringWidth(options[i])) / 2;
            int optionY = startY + i * optionSpacing;
            
            if (i == selectedIndex) {
                // Selected option - highlighted with background
                // Background panel
                int panelWidth = fm.stringWidth(options[i]) + 80;
                int panelHeight = 40;
                int panelX = optionX - 40;
                int panelY = optionY - 28;
                
                // Glow effect
                g.setColor(new Color(255, 200, 0, 50));
                g.fillRoundRect(panelX - 5, panelY - 5, panelWidth + 10, panelHeight + 10, 10, 10);
                
                // Background
                g.setColor(new Color(60, 50, 30));
                g.fillRoundRect(panelX, panelY, panelWidth, panelHeight, 8, 8);
                
                // Border
                g.setColor(new Color(255, 200, 0));
                g.setStroke(new java.awt.BasicStroke(2));
                g.drawRoundRect(panelX, panelY, panelWidth, panelHeight, 8, 8);
                g.setStroke(new java.awt.BasicStroke(1));
                
                // Text with glow
                g.setFont(new Font("Arial", Font.BOLD, 28));
                fm = g.getFontMetrics();
                optionX = (width - fm.stringWidth(options[i])) / 2;
                
                // Glow
                for (int j = 2; j > 0; j--) {
                    g.setColor(new Color(255, 200, 0, 100 / j));
                    g.drawString(options[i], optionX, optionY + j);
                }
                
                // Main text
                g.setColor(new Color(255, 220, 100));
                g.drawString(options[i], optionX, optionY);
                
                // Selection arrows
                g.setColor(new Color(255, 200, 0));
                g.drawString("▶", optionX - 35, optionY);
                g.drawString("◀", optionX + fm.stringWidth(options[i]) + 15, optionY);
            } else {
                // Unselected option
                g.setFont(new Font("Arial", Font.PLAIN, 22));
                fm = g.getFontMetrics();
                optionX = (width - fm.stringWidth(options[i])) / 2;
                g.setColor(new Color(150, 150, 150));
                g.drawString(options[i], optionX, optionY);
            }
        }
        
        // Control instructions (Fairlight style)
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(new Color(150, 150, 150));
        
        int instructionY = height - 200;
        String[] instructions = {
            "CONTROLS:",
            "",
            "Movement:",
            "  Arrow Keys  - Walk (North/South/East/West)",
            "  Shift       - Hold to Run",
            "",
            "Actions:",
            "  Space       - Jump",
            "  S           - Crouch (Pick up/Drop items)",
            "  E           - Interact (Open chests, etc.)",
            "",
            "Menu:",
            "  I           - Open Inventory",
            "  ESC         - Pause/Menu/Quit",
            "",
            "Start Menu:",
            "  Arrow Keys  - Navigate",
            "  Enter       - Select"
        };
        
        int lineHeight = 20;
        for (int i = 0; i < instructions.length; i++) {
            String line = instructions[i];
            fm = g.getFontMetrics();
            int lineX = (width - fm.stringWidth(line)) / 2;
            if (i == 0) {
                g.setColor(new Color(200, 150, 50)); // Title color
                g.setFont(new Font("Arial", Font.BOLD, 16));
            } else if (line.isEmpty()) {
                g.setColor(new Color(150, 150, 150));
            } else {
                g.setColor(new Color(180, 180, 180));
            }
            g.drawString(line, lineX, instructionY + i * lineHeight);
        }
    }
    
    public void renderGameOver(Graphics2D g, int width, int height) {
        // Semi-transparent overlay
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRect(0, 0, width, height);
        
        // Game Over text
        g.setFont(new Font("Arial", Font.BOLD, 48));
        g.setColor(Color.RED);
        String text = "GAME OVER";
        FontMetrics fm = g.getFontMetrics();
        int textX = (width - fm.stringWidth(text)) / 2;
        g.drawString(text, textX, height / 2);
        
        // Instructions
        g.setFont(defaultFont);
        g.setColor(Color.WHITE);
        String instruction = "Press ESC to return to menu";
        fm = g.getFontMetrics();
        int instX = (width - fm.stringWidth(instruction)) / 2;
        g.drawString(instruction, instX, height / 2 + 50);
    }
}

