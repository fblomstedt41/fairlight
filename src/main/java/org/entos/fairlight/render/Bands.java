package org.entos.fairlight.render;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Splits work on rows into bands that run on several threads. Each band writes only its own rows,
 * so the result is the same whatever the number of threads.
 */
public final class Bands {
    /** A task for the rows from up to, but not including, to. */
    public interface Task {
        void run(int from, int to);
    }

    private static final int CORES = Runtime.getRuntime().availableProcessors();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(Math.max(1, Math.min(3, CORES - 1)), r -> {
        Thread t = new Thread(r, "render band");
        t.setDaemon(true);
        return t;
    });
    /**
     * One thread by default. Measured in a real window on an M1: with four threads the slowest
     * frames took 30–42 ms, because bands landed on the slow cores, against 6–8 ms on one thread.
     * The property askvinge.threads sets another number.
     */
    private static volatile int threads = Math.max(1, Math.min(4, Integer.getInteger("askvinge.threads", 1)));

    private Bands() { }

    /** The number of threads used. 1 runs everything on the calling thread. */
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
