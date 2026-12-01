package org.entos.fairlight.app;

import org.entos.fairlight.core.def.Rules;

/** Kör spelet i fast takt, 60 steg per sekund, och ritar en bild per varv. */
public final class GameLoop {
    private static final long STEP_NANOS = 1_000_000_000L / Rules.TICKS_PER_SECOND;
    /** Hur många steg som högst tas igen efter ett uppehåll. */
    private static final int MAX_CATCH_UP = 5;

    private final Runnable step;
    private final Runnable render;
    private volatile boolean running;

    public GameLoop(Runnable step, Runnable render) {
        this.step = step;
        this.render = render;
    }

    public void stop() { running = false; }

    /** Kör tills stop anropas. Blockerar den anropande tråden. */
    public void run() {
        running = true;
        long next = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            int steps = 0;
            while (now >= next && steps < MAX_CATCH_UP) {
                step.run();
                next += STEP_NANOS;
                steps++;
            }
            if (now - next > STEP_NANOS * MAX_CATCH_UP) next = now;
            render.run();
            long sleep = next - System.nanoTime();
            if (sleep > 200_000) {
                try {
                    Thread.sleep(sleep / 1_000_000, (int) (sleep % 1_000_000));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}
