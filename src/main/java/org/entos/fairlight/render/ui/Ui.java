package org.entos.fairlight.render.ui;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Inventory;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.game.GameFlow;
import org.entos.fairlight.render.BitmapFont;
import org.entos.fairlight.render.ItemPainter;
import org.entos.fairlight.scene.DrawItem;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.List;

/** Everything drawn on top of the world: health, slots, messages, menus and text screens. */
public final class Ui {
    private static final Color INK = new Color(0xf2ead8), DIM = new Color(0xa39d8e), GOLD = new Color(0xe8c050);
    private static final Color PANEL = new Color(0x1c1b22), EDGE = new Color(0x55505e), RED = new Color(0xc8463c);
    private static final Color PAPER = new Color(0xe6d9b0), PAPER_INK = new Color(0x3a2e1c);
    private static final Color VEIL = new Color(10, 10, 16, 190);

    private Ui() { }

    /** A number with at most one decimal; a whole number is shown without a decimal point. */
    public static String num(double v) {
        double r = Math.round(v * 10) / 10.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r);
    }

    public static void draw(Graphics2D g, int w, int h, GameFlow flow, java.util.function.Function<Body, java.awt.image.BufferedImage> icons) {
        switch (flow.mode()) {
            case TITLE -> title(g, w, h, flow);
            case PLAY -> hud(g, w, h, flow, icons);
            case PAUSE, GAME_OVER -> {
                hud(g, w, h, flow, icons);
                veil(g, w, h);
                menu(g, w, h, flow, h / 2 - 120);
            }
            case WON -> {
                veil(g, w, h);
                won(g, w, h, flow);
            }
            case INVENTORY -> {
                veil(g, w, h);
                inventory(g, w, h, flow, icons);
            }
            case READING -> {
                hud(g, w, h, flow, icons);
                veil(g, w, h);
                reading(g, w, h, flow);
            }
            case EDIT -> { }
        }
    }

    private static void veil(Graphics2D g, int w, int h) {
        g.setColor(VEIL);
        g.fillRect(0, 0, w, h);
    }

    private static void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(PANEL);
        g.fillRect(x, y, w, h);
        g.setColor(EDGE);
        g.drawRect(x, y, w - 1, h - 1);
        g.drawRect(x + 2, y + 2, w - 5, h - 5);
    }

    private static void title(Graphics2D g, int w, int h, GameFlow flow) {
        g.setColor(new Color(0x15141b));
        g.fillRect(0, 0, w, h);
        boolean main = "ASKVINGE".equals(flow.menuTitle());
        BitmapFont.drawCentred(g, "ASKVINGE", w / 2, 90, 12, GOLD);
        BitmapFont.drawCentred(g, main ? "An adventure in the castle of Korpnäs" : flow.menuTitle(), w / 2, 200, 3, DIM);
        items(g, w, flow, 290);
        String[] help = {
            "Arrow keys or WASD: walk     Shift: run     Space: jump and climb",
            "E: pick up, open, read     Hold E: grab and pull     J or X: strike",
            "1-5: choose slot     R: eat or drink     Q: drop     I: inventory     Esc: pause" };
        for (int i = 0; i < help.length; i++) BitmapFont.drawCentred(g, help[i], w / 2, h - 110 + i * 26, 2, DIM);
        message(g, w, h, flow);
    }

    private static void menu(Graphics2D g, int w, int h, GameFlow flow, int top) {
        BitmapFont.drawCentred(g, flow.menuTitle(), w / 2, top, 6, GOLD);
        items(g, w, flow, top + 90);
    }

    private static void items(Graphics2D g, int w, GameFlow flow, int top) {
        List<GameFlow.MenuItem> items = flow.menu();
        for (int i = 0; i < items.size(); i++) {
            boolean sel = i == flow.menuIndex();
            String text = (sel ? "> " : "  ") + items.get(i).label() + (sel ? " <" : "  ");
            BitmapFont.drawCentred(g, text, w / 2, top + i * 40, 3, sel ? INK : DIM);
        }
    }

    private static void message(Graphics2D g, int w, int h, GameFlow flow) {
        String m = flow.message();
        if (m.isEmpty()) return;
        int tw = BitmapFont.width(m, 3);
        g.setColor(new Color(10, 10, 16, 200));
        g.fillRect(w / 2 - tw / 2 - 14, h - 170, tw + 28, 40);
        BitmapFont.drawCentred(g, m, w / 2, h - 161, 3, INK);
    }

    private static void hud(Graphics2D g, int w, int h, GameFlow flow, java.util.function.Function<Body, java.awt.image.BufferedImage> icons) {
        if (flow.session() == null) return;
        World world = flow.session().world;
        Body p = world.player();
        // dark band behind the top row, so the text shows even against the sky
        g.setColor(new Color(10, 10, 16, 170));
        g.fillRect(0, 0, w, 48);
        // health
        BitmapFont.draw(g, "HEALTH", 24, 22, 2, INK);
        int max = p.actor.maxHealth, bar = 24 + BitmapFont.width("HEALTH", 2) + 12;
        for (int i = 0; i < max; i++) {
            g.setColor(i < p.actor.health ? RED : new Color(0x3a3038));
            g.fillRect(bar + i * 12, 20, 10, 18);
        }
        BitmapFont.draw(g, p.actor.health + " / " + max, bar + max * 12 + 10, 22, 2, INK);
        // the space's name
        Space s = world.spaces.get(p.spaceId);
        if (s != null) {
            int tw = BitmapFont.width(s.name, 2);
            BitmapFont.draw(g, s.name, w - tw - 24, 22, 2, INK);
        }
        // large creatures
        for (Body b : world.bodies.values()) {
            if (b.brain == null || !"dragon".equals(b.kind) || b.brain.state == Brain.State.SLEEP) continue;
            int bw = 480, x = w / 2 - bw / 2;
            BitmapFont.drawCentred(g, "ASKVINGE", w / 2, 52, 2, GOLD);
            g.setColor(new Color(0x3a3038));
            g.fillRect(x, 72, bw, 12);
            g.setColor(new Color(0xd07030));
            g.fillRect(x, 72, bw * Math.max(0, b.actor.health) / b.actor.maxHealth, 12);
        }
        slots(g, 24, h - 100, world, icons, false, flow.session());
        // what E would do, above the slots on the right
        String prompt = flow.mode() == GameFlow.Mode.PLAY ? flow.session().usePrompt() : null;
        if (prompt != null) {
            int pw = BitmapFont.width(prompt, 2) + 24;
            int px = w - pw - 24, py = h - 100 + 72 - 34;
            g.setColor(new Color(10, 10, 16, 190));
            g.fillRect(px, py, pw, 34);
            g.setColor(GOLD);
            g.drawRect(px, py, pw - 1, 33);
            BitmapFont.draw(g, prompt, px + 12, py + 9, 2, INK);
        }
        // a red rim round the picture just after a blow
        int hurt = p.actor != null && p.actor.health > 0 ? p.actor.invulnerable - 24 : 0;
        if (hurt > 0) {
            int a = Math.min(150, hurt * 7);
            for (int k = 0; k < 6; k++) {
                g.setColor(new Color(200, 30, 20, Math.max(0, a - k * 24)));
                g.drawRect(k * 3, k * 3, w - 1 - k * 6, h - 1 - k * 6);
                g.drawRect(k * 3 + 1, k * 3 + 1, w - 3 - k * 6, h - 3 - k * 6);
                g.drawRect(k * 3 + 2, k * 3 + 2, w - 5 - k * 6, h - 5 - k * 6);
            }
        }
        message(g, w, h, flow);
    }

    private static void slots(Graphics2D g, int x, int y, World world, java.util.function.Function<Body, java.awt.image.BufferedImage> icons, boolean names,
                              org.entos.fairlight.game.Session session) {
        Inventory inv = world.inventory;
        Rules rules = new Rules();
        int size = 72;
        for (int i = 0; i < inv.slots.length; i++) {
            int sx = x + i * (size + 8);
            boolean sel = i == inv.selected;
            g.setColor(PANEL);
            g.fillRect(sx, y, size, size);
            g.setColor(sel ? GOLD : EDGE);
            g.drawRect(sx, y, size - 1, size - 1);
            if (sel) g.drawRect(sx + 1, y + 1, size - 3, size - 3);
            BitmapFont.draw(g, String.valueOf(i + 1), sx + 5, y + 5, 1, DIM);
            int id = inv.slots[i];
            if (id < 0) continue;
            Body it = world.bodies.get(id);
            // a thing just picked up is greeted by a warm glow round its slot that fades
            int age = session == null ? -1 : session.pickedAge(id);
            if (age >= 0) {
                double t = age / 40.0, a = (1 - t) * (0.6 + 0.4 * Math.sin(age * 0.45));
                for (int k = 0; k < 4; k++) {
                    g.setColor(new Color(246, 220, 138, (int) Math.max(0, Math.min(255, a * (200 - k * 45)))));
                    g.drawRect(sx - 2 - k, y - 2 - k, size + 3 + 2 * k, size + 3 + 2 * k);
                }
            }
            icon(g, icons, it, sx + size / 2, y + size / 2);
            String kg = num(it.massKg) + " kg";
            BitmapFont.draw(g, kg, sx + size - BitmapFont.width(kg, 1) - 5, y + size - 12, 1, INK);
        }
        int tx = x + inv.slots.length * (size + 8) + 8;
        double kg = inv.carriedKg(world);
        BitmapFont.draw(g, num(kg) + " / " + num(rules.carryMaxKg) + " kg", tx, y + 8, 2,
            kg > rules.loadedKg ? GOLD : INK);
        if (kg > rules.loadedKg) BitmapFont.draw(g, "heavy load", tx, y + 30, 2, GOLD);
        if (inv.hasSword) BitmapFont.draw(g, "Sword", tx, y + 52, 2, DIM);
    }

    /** Draws a thing as a small pixel-art picture centred on (cx, cy). */
    public static void icon(Graphics2D g, java.util.function.Function<Body, java.awt.image.BufferedImage> icons, Body it, int cx, int cy) {
        java.awt.image.BufferedImage img = icons.apply(it);
        int k = Math.max(1, Math.min(4, 60 / Math.max(img.getWidth(), img.getHeight())));
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, cx - img.getWidth() * k / 2, cy - img.getHeight() * k / 2, img.getWidth() * k, img.getHeight() * k, null);
    }

    public static String label(Body it) {
        if (it.item != null && it.item.label != null) return it.item.label;
        return Catalog.label(it.kind);
    }

    private static void inventory(Graphics2D g, int w, int h, GameFlow flow, java.util.function.Function<Body, java.awt.image.BufferedImage> icons) {
        World world = flow.session().world;
        Inventory inv = world.inventory;
        panel(g, 60, 50, w - 120, h - 100);
        BitmapFont.draw(g, "INVENTORY", 90, 76, 4, GOLD);
        slots(g, 90, 130, world, icons, true, null);
        int y = 230;
        for (int i = 0; i < inv.slots.length; i++) {
            int id = inv.slots[i];
            String line = (i + 1) + "  " + (id < 0 ? "-" : label(world.bodies.get(id)) + ", " + num(world.bodies.get(id).massKg) + " kg");
            BitmapFont.draw(g, line, 90, y + i * 28, 2, i == inv.selected ? INK : DIM);
        }
        BitmapFont.draw(g, "You can lift at most 10 kg per item. Above 12.5 kg you move slower.", 90, y + 160, 2, DIM);
        // journal
        int jx = w / 2 + 40, jw = w / 2 - 130;
        List<String> journal = inv.journal;
        BitmapFont.draw(g, "JOURNAL  " + journal.size() + " of 10 scrolls", jx, 130, 2, GOLD);
        if (journal.isEmpty()) {
            BitmapFont.draw(g, "No scrolls read yet.", jx, 170, 2, DIM);
        } else {
            int idx = Math.max(0, Math.min(journal.size() - 1, flow.journalScroll()));
            BitmapFont.draw(g, "Scroll " + (idx + 1) + "   (up and down to browse)", jx, 164, 2, DIM);
            int ly = 200;
            for (String line : BitmapFont.wrap(journal.get(idx), jw, 2)) {
                BitmapFont.draw(g, line, jx, ly, 2, INK);
                ly += 24;
            }
        }
        BitmapFont.drawCentred(g, "I or Esc closes", w / 2, h - 90, 2, DIM);
    }

    private static void reading(Graphics2D g, int w, int h, GameFlow flow) {
        int pw = 760, x = w / 2 - pw / 2;
        List<String> lines = BitmapFont.wrap(flow.reading(), pw - 80, 3);
        int ph = 110 + lines.size() * 34, y = h / 2 - ph / 2;
        g.setColor(PAPER);
        g.fillRect(x, y, pw, ph);
        g.setColor(PAPER_INK);
        g.drawRect(x + 6, y + 6, pw - 13, ph - 13);
        for (int i = 0; i < lines.size(); i++) BitmapFont.draw(g, lines.get(i), x + 40, y + 40 + i * 34, 3, PAPER_INK);
        BitmapFont.drawCentred(g, "E or Enter closes", w / 2, y + ph - 34, 2, new Color(0x7a6a4a));
    }

    private static void won(Graphics2D g, int w, int h, GameFlow flow) {
        menu(g, w, h, flow, h / 2 - 200);
        if (flow.session() == null) return;
        World world = flow.session().world;
        long secs = world.tick / Rules.TICKS_PER_SECOND;
        String[] lines = {
            "Time: " + secs / 60 + " min " + secs % 60 + " s",
            "Health left: " + world.player().actor.health + " of " + world.player().actor.maxHealth,
            "Scrolls found: " + world.inventory.journal.size() + " of 10" };
        for (int i = 0; i < lines.length; i++) BitmapFont.drawCentred(g, lines[i], w / 2, h / 2 + 20 + i * 36, 3, INK);
    }
}
