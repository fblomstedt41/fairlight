package org.entos.fairlight.arch;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rules, scene and game modes must run without a window, and the core with nothing but Java. */
class LayerRuleTest {
    private static final Path ROOT = Path.of("src/main/java/org/entos/fairlight");

    @Test
    void headlessLayersDoNotUseWindowLibraries() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String layer : List.of("core", "scene", "game", "io")) {
            scan(ROOT.resolve(layer), List.of("java.awt", "javax.swing", "javax.sound", "javax.imageio"), bad);
        }
        assertTrue(bad.isEmpty(), "Forbidden imports:\n" + String.join("\n", bad));
    }

    @Test
    void coreDependsOnNothingAbove() throws IOException {
        List<String> bad = new ArrayList<>();
        scan(ROOT.resolve("core"), List.of("org.entos.fairlight.scene", "org.entos.fairlight.game",
            "org.entos.fairlight.render", "org.entos.fairlight.app", "org.entos.fairlight.audio",
            "org.entos.fairlight.editor", "org.entos.fairlight.io", "org.entos.fairlight.art", "com.google"), bad);
        scan(ROOT.resolve("scene"), List.of("org.entos.fairlight.game", "org.entos.fairlight.render",
            "org.entos.fairlight.app", "org.entos.fairlight.audio", "org.entos.fairlight.editor"), bad);
        assertTrue(bad.isEmpty(), "Dependencies in the wrong direction:\n" + String.join("\n", bad));
    }

    private static void scan(Path dir, List<String> forbidden, List<String> bad) throws IOException {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                for (String line : Files.readAllLines(f)) {
                    for (String pkg : forbidden) {
                        if (line.contains(pkg + ".") && !line.trim().startsWith("*") && !line.trim().startsWith("//")) {
                            bad.add(f + ": " + line.trim());
                        }
                    }
                }
            }
        }
    }
}
