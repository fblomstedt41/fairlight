package org.entos.fairlight.app;

import org.entos.fairlight.io.SaveIO;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Fel som uppstår medan spelet körs. Spelet fortsätter, och varje nytt slags fel skrivs till
 * fel.log i spelets mapp, så att det går att felsöka i efterhand.
 */
final class Problems {
    private final Set<String> seen = new HashSet<>();
    private int count;

    synchronized void report(String where, Throwable t) {
        count++;
        StackTraceElement[] st = t.getStackTrace();
        String key = where + "|" + t.getClass().getName() + "|" + (st.length > 0 ? st[0] : "");
        if (!seen.add(key)) return;
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String text = LocalDateTime.now() + " error in " + where + "\n" + sw + "\n";
        System.err.print(text);
        try {
            Path dir = SaveIO.defaultDir();
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("errors.log"), text, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // utan loggfil finns felet ändå i standardfel
        }
    }

    synchronized int count() { return count; }
}
