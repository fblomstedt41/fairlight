package org.entos.fairlight.graphics;

/**
 * Abstraction for wall opening data in rendering layer
 */
public interface RenderableOpening {
    double getStart();  // 0.0 to 1.0
    double getEnd();    // 0.0 to 1.0
    double getMinZ();   // Height start
    double getMaxZ();   // Height end
    boolean contains(double normalizedPos, double z);
}

