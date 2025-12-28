package org.entos.fairlight.graphics;

import org.entos.fairlight.core.Point3D;
import java.util.List;

/**
 * Abstraction for wall data in rendering layer
 */
public interface RenderableWall {
    Point3D getStart();
    Point3D getEnd();
    double getHeight();
    boolean isSolid();
    String getTexture();
    List<RenderableOpening> getOpenings();
    double getLength();
    boolean isVertical();
    boolean isHorizontal();
}

