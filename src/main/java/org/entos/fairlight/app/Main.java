package org.entos.fairlight.app;

import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.MiniLevel;
import org.entos.fairlight.io.LevelIO;
import org.entos.fairlight.io.ReplayIO;

import java.io.IOException;
import java.nio.file.Path;

/**
 * The program's entry point.
 * Flags: --level file, --replay file, --demo (shows the bundled playthrough), --mute,
 * --selftest (tries out the window, keys, mouse, editor and the whole game, and writes a report).
 */
public final class Main {
    private static final String USAGE =
        "Usage: java -jar askvinge.jar [--level file] [--replay file] [--demo] [--mute] [--selftest]";

    private Main() { }

    public static void main(String[] args) throws IOException {
        Path levelFile = null, replayFile = null;
        boolean mute = false, demo = false, selftest = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--level" -> levelFile = Path.of(arg(args, ++i));
                case "--replay" -> replayFile = Path.of(arg(args, ++i));
                case "--mute" -> mute = true;
                case "--demo" -> demo = true;
                case "--selftest" -> selftest = true;
                default -> fail("Unknown flag: " + args[i]);
            }
        }
        if (selftest) {
            System.exit(SelfTest.run());
            return;
        }
        LevelDef level;
        try {
            level = levelFile != null ? LevelIO.load(levelFile) : baseLevel();
        } catch (IOException | RuntimeException e) {
            fail("The level could not be read: " + e.getMessage());
            return;
        }
        Game game = new Game(level, levelFile, mute);
        if (replayFile != null) {
            game.playReplay(ReplayIO.unpack(ReplayIO.load(replayFile)), 1);
        } else if (demo) {
            ReplayIO.Replay r = ReplayIO.loadDemo();
            if (r == null) fail("No playthrough ships with this version.");
            game.playReplay(ReplayIO.unpack(r), 1);
        }
        game.run();
        game.close();
        System.exit(0);
    }

    private static String arg(String[] args, int i) {
        if (i >= args.length) fail("The flag " + args[i - 1] + " needs a file name.");
        return args[i];
    }

    private static void fail(String message) {
        System.err.println(message);
        System.err.println(USAGE);
        System.exit(2);
    }

    /** The main level from the game's own files, or the test course if it is missing. */
    static LevelDef baseLevel() {
        if (Main.class.getResource(LevelIO.BASE_LEVEL) != null) return LevelIO.loadResource(LevelIO.BASE_LEVEL);
        return MiniLevel.def();
    }
}
