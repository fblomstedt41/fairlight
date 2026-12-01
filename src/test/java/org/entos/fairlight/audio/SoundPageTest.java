package org.entos.fairlight.audio;

import org.entos.fairlight.audio.legacy.OldSoundBank;
import org.entos.fairlight.audio.legacy.OldSynth;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Skriver lyssningssidan target/sounds/index.html: varje ljud med vad det föreställer, dess kategori, mätvärden, en
 * spelare för varje variant och det gamla ljudet bredvid. Ljuden skrivs som WAV-filer bredvid sidan.
 */
class SoundPageTest {
    /** Where a sound that was split up or is new came from among the old sounds. */
    private static final Map<String, String> OLD = Map.ofEntries(
        Map.entry("land_stone", "land"), Map.entry("land_wood", "land"), Map.entry("land_soft", "land"),
        Map.entry("drop_metal", "drop"), Map.entry("drop_wood", "drop"), Map.entry("drop_glass", "drop"), Map.entry("drop_soft", "drop"),
        Map.entry("scrape_wood", "scrape"), Map.entry("scrape_stone", "scrape"), Map.entry("scrape_metal", "scrape"),
        Map.entry("pickup_key", "pickup"), Map.entry("pickup_bread", "pickup"), Map.entry("pickup_flask", "pickup"),
        Map.entry("pickup_scroll", "pickup"), Map.entry("pickup_sword", "pickup"), Map.entry("pickup_metal", "pickup"),
        Map.entry("pickup_wood", "pickup"), Map.entry("drink", "eat"), Map.entry("hatch_open", "door_open"), Map.entry("notice_hound", "notice"),
        Map.entry("step_cobble", "step_stone"), Map.entry("swing_heavy", "swing"), Map.entry("amb_forest_night", "amb_forest"),
        Map.entry("amb_yard_night", "amb_yard"));

    private static final Map<String, String> KIND = Map.ofEntries(
        Map.entry("STEP", "Steg"), Map.entry("RING", "Stål mot stål"), Map.entry("IRON", "Tungt järn"), Map.entry("WOOD", "Trä"),
        Map.entry("STONE", "Sten"), Map.entry("FLESH", "Kött och päls"), Map.entry("SCALE", "Fjäll"), Map.entry("GLASS", "Glas"),
        Map.entry("SOFT", "Mjukt"), Map.entry("PAPER", "Papper"), Map.entry("SCRAPE", "Skrap"), Map.entry("WHOOSH", "Svep"),
        Map.entry("VOICE", "Röst"), Map.entry("ROAR", "Vrål"), Map.entry("FIRE", "Eld"), Map.entry("MECHANISM", "Mekanik"),
        Map.entry("WATER", "Vatten"), Map.entry("HEAVY", "Tungt"), Map.entry("MUSIC", "Musik"), Map.entry("AMBIENCE", "Bakgrund"));

    private static String group(String name) {
        if (name.startsWith("step_") || name.startsWith("land_")) return "Steg och landningar";
        if (name.equals("jump") || name.equals("climb") || name.startsWith("scrape_")) return "Rörelse";
        if (name.startsWith("pickup") || name.startsWith("drop_") || List.of("eat", "drink", "well", "scroll", "refuse").contains(name)) return "Saker";
        if (name.startsWith("door_") || name.startsWith("chain_") || List.of("hatch_open", "unlock", "bolt", "plate").contains(name)) return "Dörrar och mekanik";
        if (name.startsWith("dragon_")) return "Draken";
        if (name.startsWith("music_")) return "Musik";
        if (name.startsWith("amb_")) return "Bakgrund";
        return "Strid";
    }

    @Test
    void theListeningPage() throws IOException {
        SoundBank bank = new SoundBank();
        OldSoundBank old = new OldSoundBank();
        Path dir = Path.of("target/sounds");
        Files.createDirectories(dir.resolve("new"));
        Files.createDirectories(dir.resolve("old"));
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String g : List.of("Steg och landningar", "Rörelse", "Saker", "Dörrar och mekanik", "Strid", "Draken", "Musik", "Bakgrund")) {
            groups.put(g, new ArrayList<>());
        }
        StringBuilder rows = new StringBuilder();
        Map<String, StringBuilder> byGroup = new LinkedHashMap<>();
        for (String g : groups.keySet()) byGroup.put(g, new StringBuilder());
        for (String name : bank.all().keySet()) {
            SoundBank.Info info = bank.info(name);
            short[][] vs = bank.variants(name);
            StringBuilder players = new StringBuilder();
            for (int i = 0; i < vs.length; i++) {
                String file = "new/" + name + (vs.length > 1 ? "_" + (i + 1) : "") + ".wav";
                Files.write(dir.resolve(file), wav(vs[i], SoundBank.rate()));
                players.append("<audio controls preload=\"none\" src=\"").append(file).append("\"></audio>");
            }
            String was = OLD.getOrDefault(name, name);
            short[] o = old.get(was);
            String oldCell;
            if (o != null) {
                Files.write(dir.resolve("old/" + was + ".wav"), wav(o, OldSynth.RATE));
                oldCell = "<audio controls preload=\"none\" src=\"old/" + was + ".wav\"></audio>" + (was.equals(name) ? "" : "<div class=note>förr: " + was + "</div>");
            } else {
                oldCell = "<span class=note>fanns inte</span>";
            }
            SoundAnalysis a = SoundAnalysis.of(vs[0], SoundBank.rate());
            SoundAnalysis b = o == null ? null : SoundAnalysis.of(o, OldSynth.RATE);
            byGroup.get(group(name)).append("<tr><td><code>").append(name).append("</code><div class=what>").append(esc(info.what()))
                .append("</div></td><td>").append(KIND.get(info.kind().name())).append("</td><td class=num>")
                .append(String.format("%.0f ms<br>%.0f Hz%s<br>klingar %.0f ms", a.ms(), a.centroidHz(),
                    b == null ? "" : String.format(" <span class=note>(förr %.0f)</span>", b.centroidHz()), a.decayMs()))
                .append("</td><td class=play>").append(players).append("</td><td class=play>").append(oldCell).append("</td></tr>\n");
        }
        for (var e : byGroup.entrySet()) {
            rows.append("<h2>").append(e.getKey()).append("</h2>\n<table><thead><tr><th>Ljud</th><th>Kategori</th><th>Mätt</th><th>Nu</th><th>Förr</th></tr></thead><tbody>\n")
                .append(e.getValue()).append("</tbody></table>\n");
        }
        String html = """
            <!doctype html>
            <html lang="sv"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Askvinges ljud</title>
            <style>
            :root { --bg: #f6f4ef; --fg: #1f1c18; --muted: #6b645a; --line: #ddd6c8; --head: #ebe6db; }
            @media (prefers-color-scheme: dark) { :root { --bg: #17150f; --fg: #ece6da; --muted: #a39b8c; --line: #3a352c; --head: #221f18; } }
            body { margin: 0 auto; max-width: 1100px; padding: 24px 16px 64px; background: var(--bg); color: var(--fg);
                   font: 15px/1.5 system-ui, -apple-system, "Segoe UI", sans-serif; }
            h1 { font-size: 26px; margin: 0 0 4px; } h2 { font-size: 19px; margin: 36px 0 8px; }
            p.lead { color: var(--muted); margin: 0 0 8px; max-width: 70ch; }
            table { width: 100%; border-collapse: collapse; }
            th { text-align: left; font-weight: 600; font-size: 13px; color: var(--muted); background: var(--head); padding: 6px 8px; }
            td { border-top: 1px solid var(--line); padding: 8px; vertical-align: top; }
            code { font-size: 14px; font-weight: 600; }
            .what { color: var(--muted); font-size: 13px; max-width: 42ch; }
            .num { font-variant-numeric: tabular-nums; font-size: 13px; white-space: nowrap; }
            .note { color: var(--muted); font-size: 12px; }
            audio { display: block; height: 32px; width: 220px; margin: 0 0 4px; }
            @media (max-width: 760px) { table, thead, tbody, tr, td, th { display: block; } thead { display: none; }
                tr { border-top: 1px solid var(--line); padding: 8px 0; } td { border: 0; padding: 4px 0; } audio { width: 100%; } }
            </style></head><body>
            <h1>Askvinges ljud</h1>
            <p class="lead">Varje ljud i spelet, med vad det föreställer, dess kategori och mätvärden: längd, ljushet (spektral tyngdpunkt)
            och hur länge det klingar. Under <b>Nu</b> finns varje variant, och under <b>Förr</b> ljudet som spelades före omgörningen.
            Analysen av varje ljud står i docs/LJUD.md.</p>
            """ + rows + "</body></html>\n";
        Files.writeString(dir.resolve("index.html"), html, StandardCharsets.UTF_8);
        assertTrue(Files.size(dir.resolve("index.html")) > 10_000);
    }

    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    /** Mono 16-bit PCM as a WAV file. */
    static byte[] wav(short[] s, int rate) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(44 + s.length * 2);
        int data = s.length * 2;
        out.writeBytes("RIFF".getBytes(StandardCharsets.US_ASCII));
        le32(out, 36 + data);
        out.writeBytes("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        le32(out, 16);
        le16(out, 1);
        le16(out, 1);
        le32(out, rate);
        le32(out, rate * 2);
        le16(out, 2);
        le16(out, 16);
        out.writeBytes("data".getBytes(StandardCharsets.US_ASCII));
        le32(out, data);
        for (short v : s) le16(out, v);
        return out.toByteArray();
    }

    private static void le16(ByteArrayOutputStream o, int v) {
        o.write(v & 255);
        o.write(v >> 8 & 255);
    }

    private static void le32(ByteArrayOutputStream o, int v) {
        le16(o, v & 0xffff);
        le16(o, v >>> 16);
    }
}
