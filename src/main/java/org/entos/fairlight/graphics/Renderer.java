package org.entos.fairlight.graphics;

import org.entos.fairlight.graphics.viewport.Viewport;

import java.awt.Graphics2D;

/**
 * Interface for renderers
 * Uses RenderableRoom abstraction instead of Room to break dependencies
 */
public interface Renderer {
    /**
     * Render a room using abstraction
     */
    void render(RenderableRoom room, Viewport viewport, Graphics2D g);
}

