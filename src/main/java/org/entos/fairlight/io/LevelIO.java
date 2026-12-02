package org.entos.fairlight.io;

import org.entos.fairlight.core.level.LevelDef;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads and writes level files. Reading a file and writing it again gives the same text. */
public final class LevelIO {
    public static final String BASE_LEVEL = "/levels/askvinge.json";

    private LevelIO() { }

    public static LevelDef parse(String text) {
        LevelDef def = Json.read(text, LevelDef.class);
        if (def == null || !"askvinge-level".equals(def.format)) throw new IllegalArgumentException("the file is not a level");
        if (def.version > LevelDef.VERSION) {
            throw new IllegalArgumentException("the level is made for a newer version of the game: " + def.version);
        }
        return Migrations.upgrade(def);
    }

    public static String write(LevelDef def) { return Json.write(def); }

    public static LevelDef load(Path file) throws IOException {
        return parse(Files.readString(file, StandardCharsets.UTF_8));
    }

    public static void save(LevelDef def, Path file) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.writeString(tmp, write(def), StandardCharsets.UTF_8);
        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    public static LevelDef loadResource(String name) {
        try (InputStream in = LevelIO.class.getResourceAsStream(name)) {
            if (in == null) throw new IllegalStateException("the level " + name + " is missing from the game");
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
