package org.entos.fairlight.app;

import org.entos.fairlight.art.ArtPainter;
import org.entos.fairlight.audio.AudioDirector;
import org.entos.fairlight.audio.AudioSink;
import org.entos.fairlight.audio.JavaSoundSink;
import org.entos.fairlight.audio.NullSink;
import org.entos.fairlight.audio.SoundBank;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.MiniLevel;
import org.entos.fairlight.core.save.WorldSnapshot;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.game.GameFlow;
import org.entos.fairlight.io.LevelIO;
import org.entos.fairlight.io.ReplayIO;
import org.entos.fairlight.io.SaveIO;
import org.entos.fairlight.render.FrameComposer;
import org.entos.fairlight.render.ItemPainter;
import org.entos.fairlight.render.ui.Ui;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Programmets start. Flaggor: --level fil, --replay fil, --demo (visar den medföljande genomspelningen), --mute. */
public final class Main {
    private Main() { }

    public static void main(String[] args) throws IOException {
        Path levelFile = null, replayFile = null;
        boolean mute = false, demo = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--level" -> levelFile = Path.of(args[++i]);
                case "--replay" -> replayFile = Path.of(args[++i]);
                case "--mute" -> mute = true;
                case "--demo" -> demo = true;
                default -> {
                    System.err.println("Okänd flagga: " + args[i]);
                    System.err.println("Användning: java -jar askvinge.jar [--level fil] [--replay fil] [--demo] [--mute]");
                    System.exit(2);
                }
            }
        }
        LevelDef[] levelBox = { levelFile != null ? LevelIO.load(levelFile) : baseLevel() };
        SaveIO saves = new SaveIO(SaveIO.defaultDir());
        boolean[] sound = { !mute };
        AudioSink sink0;
        try {
            sink0 = new JavaSoundSink(new SoundBank());
        } catch (Exception | LinkageError e) {
            System.err.println("Inget ljud: " + e.getMessage());
            sink0 = new NullSink();
        }
        AudioSink sink = sink0;
        sink.setMuted(mute);
        AudioDirector audio = new AudioDirector(sink);
        GameWindow window = new GameWindow("Askvinge");
        boolean[] quit = { false };

        GameFlow.Host host = new GameFlow.Host() {
            @Override public LevelDef level() { return levelBox[0]; }

            @Override public List<String> saves() {
                List<String> out = new ArrayList<>();
                for (String s : List.of(SaveIO.AUTO, "1", "2", "3")) if (saves.exists(s)) out.add(s);
                out.sort(Comparator.comparingLong((String s) -> saves.modified(s)).reversed());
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
                    System.err.println("Kunde inte spara: " + e.getMessage());
                }
            }

            @Override public void quit() { quit[0] = true; }
            @Override public boolean sound() { return sound[0]; }
            @Override public void setSound(boolean on) {
                sound[0] = on;
                sink.setMuted(!on);
            }
        };

        GameFlow flow = new GameFlow(host);
        Path editFile = levelFile;
        EditorController editor = new EditorController(window, flow, editFile, saved -> levelBox[0] = saved);
        List<InputFrame> replay = new ArrayList<>();
        int[] replayAt = { 0 };
        if (replayFile != null) {
            replay.addAll(ReplayIO.unpack(ReplayIO.load(replayFile)));
            flow.newGame();
        } else if (demo) {
            ReplayIO.Replay r = ReplayIO.loadDemo();
            if (r == null) {
                System.err.println("Ingen genomspelning följer med den här versionen.");
                System.exit(2);
            }
            levelBox[0] = baseLevel();
            replay.addAll(ReplayIO.unpack(r));
            flow.newGame();
        }
        FrameComposer composer = new FrameComposer();
        ItemPainter painter = new ArtPainter();
        GameLoop[] loop = new GameLoop[1];
        loop[0] = new GameLoop(() -> {
            InputFrame in = window.keyboard.poll();
            GameFlow.Mode before = flow.mode();
            if (replayAt[0] < replay.size() && flow.session() != null) {
                // en inspelning matar spelet direkt, utan pauser för läsning och menyer
                var result = flow.session().step(replay.get(replayAt[0]++));
                audio.handle(result.events(), flow.session().world.playerId, flow.session().world.tick);
                if (in.has(org.entos.fairlight.core.sim.Button.PAUSE)) replayAt[0] = replay.size();
            } else {
                flow.step(in);
            }
            editor.sync(levelBox[0]);
            sounds(flow, audio, before);
            if (quit[0]) loop[0].stop();
        }, () -> window.paint(g -> {
            if (flow.mode() == GameFlow.Mode.EDIT && editor.active()) {
                editor.render(g, painter);
            } else if (flow.session() != null && flow.mode() != GameFlow.Mode.TITLE && flow.mode() != GameFlow.Mode.EDIT) {
                composer.draw(g, GameWindow.WIDTH, GameWindow.HEIGHT, flow.session().scene(), flow.session().director.camera, painter);
            } else {
                g.setColor(Color.BLACK);
                g.fillRect(0, 0, GameWindow.WIDTH, GameWindow.HEIGHT);
            }
            Ui.draw(g, GameWindow.WIDTH, GameWindow.HEIGHT, flow, painter);
        }));
        audio.play("music_title");
        window.show();
        loop[0].run();
        sink.close();
        window.close();
        System.exit(0);
    }

    /** Spelar stegets ljud och väljer bakgrundsljud efter läge och utrymme. */
    private static void sounds(GameFlow flow, AudioDirector audio, GameFlow.Mode before) {
        GameFlow.Mode mode = flow.mode();
        if (mode == GameFlow.Mode.TITLE || mode == GameFlow.Mode.EDIT || flow.session() == null) {
            audio.ambience(null);
            if (mode == GameFlow.Mode.TITLE && before != GameFlow.Mode.TITLE) audio.play("music_title");
            return;
        }
        var world = flow.session().world;
        audio.handle(flow.events(), world.playerId, world.tick);
        for (var e : flow.events()) {
            if (e instanceof org.entos.fairlight.core.event.GameEvent.DoorOpened d && "key".equals(d.how())) audio.play("music_key");
        }
        Space s = world.spaces.get(world.player().spaceId);
        audio.ambience(s == null || mode == GameFlow.Mode.WON ? null : AudioDirector.ambienceFor(s.kind, s.floor));
    }

    /** Huvudkartan ur spelets egna filer, eller provbanan om den saknas. */
    static LevelDef baseLevel() {
        if (Main.class.getResource(LevelIO.BASE_LEVEL) != null) return LevelIO.loadResource(LevelIO.BASE_LEVEL);
        return MiniLevel.def();
    }
}
