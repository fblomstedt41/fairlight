package org.entos.fairlight.graphics;

import java.awt.Rectangle;

/**
 * Tracks dirty (changed) areas of the screen for optimized rendering.
 * 
 * This system allows partial screen updates instead of full screen rendering
 * every frame, significantly improving performance.
 * 
 * Usage:
 * 1. Mark areas as dirty when objects move/change
 * 2. Check if dirty areas exist before rendering
 * 3. Render only dirty areas
 * 4. Clear dirty areas after rendering
 */
public class DirtyRectangleSystem {
    private Rectangle dirtyRect;
    private boolean fullScreenDirty;
    
    public DirtyRectangleSystem() {
        this.dirtyRect = new Rectangle();
        this.fullScreenDirty = false;
    }
    
    /**
     * Mark an area as dirty (needs to be re-rendered)
     * @param x Screen X coordinate
     * @param y Screen Y coordinate
     * @param width Width of dirty area
     * @param height Height of dirty area
     */
    public void markDirty(int x, int y, int width, int height) {
        if (fullScreenDirty) {
            return; // Already marked as full screen dirty
        }
        
        Rectangle newRect = new Rectangle(x, y, width, height);
        
        if (dirtyRect.isEmpty()) {
            dirtyRect.setBounds(newRect);
        } else {
            dirtyRect.add(newRect);
        }
    }
    
    /**
     * Mark entire screen as dirty (full screen update needed)
     */
    public void markFullScreenDirty() {
        fullScreenDirty = true;
        dirtyRect.setBounds(0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }
    
    /**
     * Check if there are any dirty areas
     * @return true if there are dirty areas to render
     */
    public boolean hasDirtyAreas() {
        return fullScreenDirty || !dirtyRect.isEmpty();
    }
    
    /**
     * Get the dirty rectangle (union of all dirty areas)
     * @return Rectangle containing all dirty areas, or null if nothing is dirty
     */
    public Rectangle getDirtyRect() {
        if (!hasDirtyAreas()) {
            return null;
        }
        return new Rectangle(dirtyRect); // Return copy to prevent external modification
    }
    
    /**
     * Check if a point is within dirty area
     * @param x Screen X coordinate
     * @param y Screen Y coordinate
     * @return true if point is in dirty area
     */
    public boolean isDirty(int x, int y) {
        if (fullScreenDirty) {
            return true;
        }
        return dirtyRect.contains(x, y);
    }
    
    /**
     * Check if a rectangle intersects with dirty area
     * @param x Screen X coordinate
     * @param y Screen Y coordinate
     * @param width Width
     * @param height Height
     * @return true if rectangle intersects dirty area
     */
    public boolean intersectsDirty(int x, int y, int width, int height) {
        if (fullScreenDirty) {
            return true;
        }
        return dirtyRect.intersects(x, y, width, height);
    }
    
    /**
     * Clear all dirty areas (call after rendering)
     */
    public void clear() {
        dirtyRect.setBounds(0, 0, 0, 0);
        fullScreenDirty = false;
    }
    
    /**
     * Expand dirty rectangle to include screen bounds (for safety margin)
     * @param screenWidth Screen width
     * @param screenHeight Screen height
     */
    public void expandToScreenBounds(int screenWidth, int screenHeight) {
        if (fullScreenDirty) {
            dirtyRect.setBounds(0, 0, screenWidth, screenHeight);
            return;
        }
        
        if (!dirtyRect.isEmpty()) {
            // Expand by a small margin to ensure we don't miss edge pixels
            int margin = 10;
            dirtyRect.x = Math.max(0, dirtyRect.x - margin);
            dirtyRect.y = Math.max(0, dirtyRect.y - margin);
            dirtyRect.width = Math.min(screenWidth - dirtyRect.x, dirtyRect.width + margin * 2);
            dirtyRect.height = Math.min(screenHeight - dirtyRect.y, dirtyRect.height + margin * 2);
        }
    }
    
    /**
     * Get whether full screen is dirty
     * @return true if full screen needs update
     */
    public boolean isFullScreenDirty() {
        return fullScreenDirty;
    }
}

