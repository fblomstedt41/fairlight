package org.entos.fairlight.render;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Delar arbete på rader i band som körs på flera trådar. Varje band skriver bara sina egna rader,
 * så resultatet blir detsamma oavsett antal trådar.
 */
public final class Bands {
    /** En uppgift för raderna from till, men inte med, to. */
    public interface Task {
        void run(int from, int to);
    }

    private static final int CORES = Runtime.getRuntime().availableProcessors();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(Math.max(1, Math.min(3, CORES - 1)), r -> {
        Thread t = new Thread(r, "bildband");
        t.setDaemon(true);
        return t;
    });
    /**
     * En tråd som standard. Mätt i ett riktigt fönster på en M1: med fyra trådar tog de långsammaste
     * bildrutorna 30–42 ms, eftersom band hamnade på de långsamma kärnorna, mot 6–8 ms på en tråd.
     * Egenskapen askvinge.threads sätter ett annat antal.
     */
    private static volatile int threads = Math.max(1, Math.min(4, Integer.getInteger("askvinge.threads", 1)));

    private Bands() { }

    /** Antal trådar som används. 1 kör allt på den anropande tråden. */
    public static void setThreads(int n) { threads = Math.max(1, Math.min(4, n)); }

    public static int threads() { return threads; }

    public static void run(int n, Task task) {
        int t = threads;
        if (t <= 1 || n < 64) {
            task.run(0, n);
            return;
        }
        List<Future<?>> jobs = new ArrayList<>(t - 1);
        for (int i = 1; i < t; i++) {
            int from = n * i / t, to = n * (i + 1) / t;
            jobs.add(POOL.submit(() -> task.run(from, to)));
        }
        task.run(0, n / t);
        for (Future<?> f : jobs) {
            try {
                f.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            } catch (ExecutionException e) {
                if (e.getCause() instanceof RuntimeException re) throw re;
                throw new IllegalStateException(e.getCause());
            }
        }
    }
}
