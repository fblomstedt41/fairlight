package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Ordnar lådor bakifrån och framåt. Två lådor som överlappar på bilden jämförs parvis:
 * den som ligger helt bakom den andra på något led ritas först. Paren sorteras sedan topologiskt.
 */
public final class DepthSorter {
    private static final double EPS = 1e-6;

    /** Resultat: ordningen, och hur många ringar som fick brytas med nödregeln. */
    public record Result(List<DrawItem> order, int unresolvedCycles) { }

    private DepthSorter() { }

    /** Sant om lådornas bilder överlappar. De tre talen är oförändrade längs siktlinjen (2, 2, 1). */
    public static boolean overlapOnScreen(Bounds3D a, Bounds3D b) {
        return a.minX() - a.maxY() < b.maxX() - b.minY() - EPS && b.minX() - b.maxY() < a.maxX() - a.minY() - EPS
            && a.minX() - 2 * a.maxZ() < b.maxX() - 2 * b.minZ() - EPS && b.minX() - 2 * b.maxZ() < a.maxX() - 2 * a.minZ() - EPS
            && a.minY() - 2 * a.maxZ() < b.maxY() - 2 * b.minZ() - EPS && b.minY() - 2 * b.maxZ() < a.maxY() - 2 * a.minZ() - EPS;
    }

    /** Sant om a ligger helt bakom b på något led. */
    public static boolean behind(Bounds3D a, Bounds3D b) {
        return a.maxX() <= b.minX() + EPS || a.maxY() <= b.minY() + EPS || a.maxZ() <= b.minZ() + EPS;
    }

    /** -1 om a ska ritas före b, 1 om efter, 0 om ordningen inte spelar någon roll. */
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
                // En ring: ta den bakersta kvarvarande och räkna brottet.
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
