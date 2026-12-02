package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Orders boxes from back to front. Two boxes that overlap in the picture are compared pairwise:
 * the one that lies wholly behind the other along some axis is drawn first. The pairs are then sorted topologically.
 */
public final class DepthSorter {
    private static final double EPS = 1e-6;

    /** Result: the order, and how many cycles had to be broken with the fallback rule. */
    public record Result(List<DrawItem> order, int unresolvedCycles) { }

    private DepthSorter() { }

    /** True if the boxes overlap in the picture. The three numbers do not change along the line of sight (2, 2, 1). */
    public static boolean overlapOnScreen(Bounds3D a, Bounds3D b) {
        return a.minX() - a.maxY() < b.maxX() - b.minY() - EPS && b.minX() - b.maxY() < a.maxX() - a.minY() - EPS
            && a.minX() - 2 * a.maxZ() < b.maxX() - 2 * b.minZ() - EPS && b.minX() - 2 * b.maxZ() < a.maxX() - 2 * a.minZ() - EPS
            && a.minY() - 2 * a.maxZ() < b.maxY() - 2 * b.minZ() - EPS && b.minY() - 2 * b.maxZ() < a.maxY() - 2 * a.minZ() - EPS;
    }

    /** True if a lies wholly behind b along some axis. */
    public static boolean behind(Bounds3D a, Bounds3D b) {
        return a.maxX() <= b.minX() + EPS || a.maxY() <= b.minY() + EPS || a.maxZ() <= b.minZ() + EPS;
    }

    /** -1 if a should be drawn before b, 1 if after, 0 if the order does not matter. */
    public static int compare(Bounds3D a, Bounds3D b) {
        if (!overlapOnScreen(a, b)) return 0;
        boolean ab = behind(a, b), ba = behind(b, a);
        if (ab && !ba) return -1;
        if (ba && !ab) return 1;
        return Double.compare(key(a), key(b));
    }

    static double key(Bounds3D b) {
        return (b.minX() + b.maxX()) / 2 + (b.minY() + b.maxY()) / 2 + (b.minZ() + b.maxZ());
    }

    public static Result sort(List<DrawItem> items) {
        int n = items.size();
        List<List<Integer>> after = new ArrayList<>(n);
        int[] indegree = new int[n];
        for (int i = 0; i < n; i++) after.add(new ArrayList<>());
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                int c = compare(items.get(i).box(), items.get(j).box());
                if (c < 0) { after.get(i).add(j); indegree[j]++; }
                else if (c > 0) { after.get(j).add(i); indegree[i]++; }
            }
        }
        double[] keys = new double[n];
        for (int i = 0; i < n; i++) keys[i] = key(items.get(i).box());
        PriorityQueue<Integer> ready = new PriorityQueue<>((x, y) -> {
            int c = Double.compare(keys[x], keys[y]);
            return c != 0 ? c : Integer.compare(x, y);
        });
        boolean[] done = new boolean[n];
        for (int i = 0; i < n; i++) if (indegree[i] == 0) ready.add(i);
        List<DrawItem> order = new ArrayList<>(n);
        int cycles = 0;
        while (order.size() < n) {
            if (ready.isEmpty()) {
                // A cycle: take the rearmost one left and count the break.
                int best = -1;
                for (int i = 0; i < n; i++) {
                    if (!done[i] && (best < 0 || keys[i] < keys[best])) best = i;
                }
                cycles++;
                indegree[best] = 0;
                ready.add(best);
            }
            int i = ready.poll();
            if (done[i]) continue;
            done[i] = true;
            order.add(items.get(i));
            for (int j : after.get(i)) {
                if (!done[j] && --indegree[j] == 0) ready.add(j);
            }
        }
        return new Result(order, cycles);
    }
}
