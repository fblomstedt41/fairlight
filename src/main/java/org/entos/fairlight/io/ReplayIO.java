package org.entos.fairlight.io;

import org.entos.fairlight.core.sim.InputFrame;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** A recording: the buttons for each step, packed as pairs of button pattern and number of steps. */
public final class ReplayIO {
    public static final class Replay {
        public String format = "askvinge-replay";
        public String level;
        public int ticks;
        /** Pairs: button pattern, number of steps in a row. */
        public int[] runs;
    }

    private ReplayIO() { }

    public static Replay pack(String level, List<InputFrame> frames) {
        List<Integer> runs = new ArrayList<>();
        int i = 0;
        while (i < frames.size()) {
            int bits = frames.get(i).bits(), n = 1;
            while (i + n < frames.size() && frames.get(i + n).bits() == bits) n++;
            runs.add(bits);
            runs.add(n);
            i += n;
        }
        Replay r = new Replay();
        r.level = level;
        r.ticks = frames.size();
        r.runs = runs.stream().mapToInt(Integer::intValue).toArray();
        return r;
    }

    public static List<InputFrame> unpack(Replay r) {
        List<InputFrame> out = new ArrayList<>(r.ticks);
        for (int i = 0; i + 1 < r.runs.length; i += 2) {
            InputFrame f = new InputFrame(r.runs[i]);
            for (int k = 0; k < r.runs[i + 1]; k++) out.add(f);
        }
        return out;
    }

    public static void save(Replay r, Path file) throws IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.writeString(file, Json.GSON.newBuilder().create().toJson(r), StandardCharsets.UTF_8);
    }

    public static Replay load(Path file) throws IOException {
        return parse(Files.readString(file, StandardCharsets.UTF_8));
    }

    public static final String DEMO = "/replays/playthrough.json";

    /** The playthrough that ships with the game, or null if it is missing. */
    public static Replay loadDemo() {
        try (java.io.InputStream in = ReplayIO.class.getResourceAsStream(DEMO)) {
            return in == null ? null : parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }

    public static Replay parse(String text) {
        Replay r = Json.read(text, Replay.class);
        if (r == null || !"askvinge-replay".equals(r.format)) throw new IllegalArgumentException("the file is not a recording");
        return r;
    }
}
