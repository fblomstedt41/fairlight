package org.entos.fairlight.graphics;

import java.util.Queue;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Generic object pool for reusing temporary objects.
 * 
 * Reduces garbage collection overhead by reusing objects instead of
 * creating new ones every frame.
 * 
 * Usage:
 *   ObjectPool<Point> pointPool = new ObjectPool<>(Point::new);
 *   Point p = pointPool.acquire();
 *   // ... use p ...
 *   pointPool.release(p);
 */
public class ObjectPool<T> {
    private final Queue<T> pool;
    private final PoolFactory<T> factory;
    private final int maxSize;
    
    /**
     * Factory interface for creating new objects
     */
    @FunctionalInterface
    public interface PoolFactory<T> {
        T create();
    }
    
    /**
     * Create a new object pool
     * @param factory Factory function to create new objects
     * @param maxSize Maximum pool size (0 = unlimited)
     */
    public ObjectPool(PoolFactory<T> factory, int maxSize) {
        this.pool = new ArrayDeque<>();
        this.factory = factory;
        this.maxSize = maxSize > 0 ? maxSize : Integer.MAX_VALUE;
    }
    
    /**
     * Create a new object pool with unlimited size
     * @param factory Factory function to create new objects
     */
    public ObjectPool(PoolFactory<T> factory) {
        this(factory, 0);
    }
    
    /**
     * Acquire an object from the pool
     * @return An object from the pool, or a new one if pool is empty
     */
    public T acquire() {
        T obj = pool.poll();
        if (obj == null) {
            obj = factory.create();
        }
        return obj;
    }
    
    /**
     * Release an object back to the pool
     * @param obj Object to return to the pool
     */
    public void release(T obj) {
        if (obj != null && pool.size() < maxSize) {
            pool.offer(obj);
        }
    }
    
    /**
     * Release multiple objects back to the pool
     * @param objects List of objects to return to the pool
     */
    public void releaseAll(List<T> objects) {
        if (objects == null) return;
        for (T obj : objects) {
            release(obj);
        }
    }
    
    /**
     * Clear the pool (release all objects)
     */
    public void clear() {
        pool.clear();
    }
    
    /**
     * Get current pool size
     * @return Number of objects in pool
     */
    public int size() {
        return pool.size();
    }
}

