package org.entos.fairlight.app;

import org.entos.fairlight.art.Icons;
import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.audio.AudioDirector;
import org.entos.fairlight.audio.AudioSink;
import org.entos.fairlight.audio.JavaSoundSink;
import org.entos.fairlight.audio.NullSink;
import org.entos.fairlight.audio.SoundBank;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.save.WorldSnapshot;
import org.entos.fairlight.core.sim.Button;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.game.GameFlow;
import org.entos.fairlight.io.SaveIO;
import org.entos.fairlight.render.FrameComposer;
import org.entos.fairlight.render.ui.Ui;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Det körande programmet: fönster, spellägen, editor, ljud och spelslinga. */
final class Game {
    final GameWindow window;
    final GameFlow flow;
    final EditorController editor;
    final AudioSink sink;
    final AudioDirector audio;
    final Problems problems = new Problems();
    final GameLoop loop;
    private final LevelDef[] level = new LevelDef[1];
    private final FrameComposer composer = new FrameComposer();
    private final PixelArt art = new PixelArt();
    private final Icons icons = new Icons();
    private final List<InputFrame> replay = new ArrayList<>();
    private int replayAt;
    private int replaySpeed = 1;
    private volatile List<InputFrame> pendingReplay;
    private volatile int pendingSpeed;
    private boolean quit;
    private boolean sound;

    // mätvärden, lästa av självtestet
    volatile long ticks, frames, paintNanos;
    /** Tid per bildruta i mikrosekunder, de senaste 4096. */
    final int[] frameMicros = new int[4096];
    volatile long started;

    Game(LevelDef startLevel, Path levelFile, boolean mute) {
        level[0] = startLevel;
        sound = !mute;
        AudioSink s;
        try {
            s = new JavaSoundSink(new SoundBank());
        } catch (Exception | LinkageError e) {
            System.err.println("No sound: " + e.getMessage());
            s = new NullSink();
        }
        sink = s;
        sink.setMuted(mute);
        audio = new AudioDirector(sink);
        window = new GameWindow("Askvinge");
        SaveIO saves = new SaveIO(SaveIO.defaultDir());
        flow = new GameFlow(new GameFlow.Host() {
            @Override public LevelDef level() { return level[0]; }

            @Override public List<String> saves() {
                List<String> out = new ArrayList<>();
                for (String slot : List.of(SaveIO.AUTO, "1", "2", "3")) if (saves.exists(slot)) out.add(slot);
                out.sort(Comparator.comparingLong((String slot) -> saves.modified(slot)).reversed());
                return out;
            }

            @Override public WorldSnapshot load(String slot) {
                try {
                    return saves.load(slot);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }

            @Override public void save(String slot, WorldSnapshot snapshot) {
                try {
                    saves.save(slot, snapshot);
                } catch (IOException e) {
                    System.err.println("Could not save: " + e.getMessage());
                }
            }

            @Override public void quit() { quit = true; }
            @Override public boolean sound() { return sound; }

            @Override public void setSound(boolean on) {
                sound = on;
                sink.setMuted(!on);
            }
        });
        editor = new EditorController(window, flow, levelFile, saved -> level[0] = saved);
        loop = new GameLoop(this::safeTick, this::safeRender);
    }

    LevelDef level() { return level[0]; }

    boolean audioDevice() { return sink instanceof JavaSoundSink; }

    /** Startar en inspelning från början av kartan. Säkert att anropa från vilken tråd som helst. */
    void playReplay(List<InputFrame> frames, int speed) {
        pendingSpeed = Math.max(1, speed);
        pendingReplay = frames;
    }

    boolean replaying() { return replayAt < replay.size(); }

    /** Kör spelet tills det avslutas. */
    void run() {
        audio.play("music_title");
        window.show();
        started = System.nanoTime();
        loop.run();
    }

    void stop() { quit = true; }

    /** Every space the player has stood in during a played recording, in order, step by step. */
    final java.util.Set<String> replaySpaces = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<>());

    void close() {
        sink.close();
        window.close();
    }

    private void safeTick() {
        try {
            tick();
        } catch (RuntimeException e) {
            problems.report("spelsteget", e);
        }
        if (quit) loop.stop();
    }

    private void safeRender() {
        long t0 = System.nanoTime();
        try {
            window.paint(this::paint);
        } catch (RuntimeException e) {
            problems.report("ritningen", e);
        }
        long dt = System.nanoTime() - t0;
        paintNanos += dt;
        frameMicros[(int) (frames % frameMicros.length)] = (int) Math.min(Integer.MAX_VALUE, dt / 1000);
        frames++;
    }

    private void tick() {
        List<InputFrame> pending = pendingReplay;
        if (pending != null) {
            pendingReplay = null;
            replay.clear();
            replay.addAll(pending);
            replayAt = 0;
            replaySpeed = pendingSpeed;
            flow.newGame();
        }
        InputFrame in = window.keyboard.poll();
        if (replaying() && flow.session() != null && flow.mode() == GameFlow.Mode.PLAY) {
            for (int i = 0; i < replaySpeed && replaying() && flow.mode() == GameFlow.Mode.PLAY; i++) {
                GameFlow.Mode before = flow.mode();
                flow.replayStep(replay.get(replayAt++));
                if (flow.session() != null) replaySpaces.add(flow.session().world.player().spaceId);
                sounds(before);
            }
            // Esc avbryter inspelningen och lämnar över styrningen
            if (in.has(Button.PAUSE)) replayAt = replay.size();
        } else {
            replayAt = replay.size();
            GameFlow.Mode before = flow.mode();
            flow.step(in);
            sounds(before);
        }
        editor.sync(level[0]);
        ticks++;
    }

    private void paint(java.awt.Graphics2D g) {
        GameFlow.Mode mode = flow.mode();
        if (mode == GameFlow.Mode.EDIT && editor.active()) {
            editor.render(g, art);
        } else if (flow.session() != null && mode != GameFlow.Mode.TITLE && mode != GameFlow.Mode.EDIT) {
            composer.draw(g, GameWindow.WIDTH, GameWindow.HEIGHT, flow.session().scene(), flow.session().director.camera,
                art);
        } else {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, GameWindow.WIDTH, GameWindow.HEIGHT);
        }
        Ui.draw(g, GameWindow.WIDTH, GameWindow.HEIGHT, flow, icons);
    }

    /** Spelar stegets ljud och väljer bakgrundsljud efter läge och utrymme. */
    private void sounds(GameFlow.Mode before) {
        GameFlow.Mode mode = flow.mode();
        if (mode == GameFlow.Mode.TITLE || mode == GameFlow.Mode.EDIT || flow.session() == null) {
            audio.ambience(null);
            if (mode == GameFlow.Mode.TITLE && before != GameFlow.Mode.TITLE) audio.play("music_title");
            return;
        }
        var world = flow.session().world;
        audio.handle(flow.events(), world);
        for (GameEvent e : flow.events()) {
            if (e instanceof GameEvent.DoorOpened d && "key".equals(d.how())) audio.play("music_key");
        }
        Space s = world.spaces.get(world.player().spaceId);
        if (s != null) audio.room(s.kind);
        double hour = world.day.hour(world.tick);
        boolean night = hour < 5 || hour > 20.5;
        audio.ambience(s == null || mode == GameFlow.Mode.WON ? null : AudioDirector.ambienceFor(s.kind, s.floor, night));
    }
}
