package org.entos.fairlight.io;

import org.entos.fairlight.core.save.WorldSnapshot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Saved games on disk: three slots and an automatic one. Written to a temporary file first. */
public final class SaveIO {
    public static final String AUTO = "auto";
    private final Path dir;

    public SaveIO(Path dir) { this.dir = dir; }

    /** The folder for saved games: the property askvinge.home, otherwise .askvinge in the home directory. */
    public static Path defaultDir() {
        String home = System.getProperty("askvinge.home");
        return home != null ? Path.of(home) : Path.of(System.getProperty("user.home"), ".askvinge");
    }

    private Path file(String slot) { return dir.resolve("save-" + slot + ".json"); }

    public boolean exists(String slot) { return Files.isRegularFile(file(slot)); }

    public long modified(String slot) {
        try {
            return exists(slot) ? Files.getLastModifiedTime(file(slot)).toMillis() : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    public void save(String slot, WorldSnapshot snap) throws IOException {
        Files.createDirectories(dir);
        Path tmp = dir.resolve("save-" + slot + ".tmp");
        Files.writeString(tmp, Json.write(snap), StandardCharsets.UTF_8);
        Files.move(tmp, file(slot), StandardCopyOption.REPLACE_EXISTING);
    }

    public WorldSnapshot load(String slot) throws IOException {
        WorldSnapshot s = Json.read(Files.readString(file(slot), StandardCharsets.UTF_8), WorldSnapshot.class);
        if (s == null || !"askvinge-save".equals(s.format)) throw new IOException("the file is not a saved game");
        if (s.version > WorldSnapshot.VERSION) throw new IOException("the saved game is from a newer version");
        return s;
    }
}
