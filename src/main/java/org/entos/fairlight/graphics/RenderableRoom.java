package org.entos.fairlight.graphics;

import org.entos.fairlight.core.Bounds3D;
import java.util.List;

/**
 * Abstraction for room data in rendering layer
 * Rendering layer should not depend on World layer directly
 */
public interface RenderableRoom {
    String getId();
    String getName();
    Bounds3D getBounds();
    String getFloorTexture();
    String getWallTexture();
    List<RenderableWall> getWalls();
    int getFloorLevel();
}

