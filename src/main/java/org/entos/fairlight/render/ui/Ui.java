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

/** Allt som ritas ovanpå världen: hälsa, platser, meddelanden, menyer och textskärmar. */
public final class Ui {
    private static final Color INK = new Color(0xf2ead8), DIM = new Color(0xa39d8e), GOLD = new Color(0xe8c050);
    private static final Color PANEL = new Color(0x1c1b22), EDGE = new Color(0x55505e), RED = new Color(0xc8463c);
    private static final Color PAPER = new Color(0xe6d9b0), PAPER_INK = new Color(0x3a2e1c);
    private static final Color VEIL = new Color(10, 10, 16, 190);

    private Ui() { }

    /** Tal med svenskt decimalkomma och högst en decimal. */
    public static String num(double v) {
        double r = Math.round(v * 10) / 10.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r).replace('.', ',');
    }

    public static void draw(Graphics2D g, int w, int h, GameFlow flow, ItemPainter painter) {
        switch (flow.mode()) {
            case TITLE -> title(g, w, h, flow);
            case PLAY -> hud(g, w, h, flow, painter);
            case PAUSE, GAME_OVER -> {
                hud(g, w, h, flow, painter);
                veil(g, w, h);
                menu(g, w, h, flow, h / 2 - 120);
            }
            case WON -> {
                veil(g, w, h);
                won(g, w, h, flow);
            }
            case INVENTORY -> {
                veil(g, w, h);
                inventory(g, w, h, flow, painter);
            }
            case READING -> {
                hud(g, w, h, flow, painter);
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
        BitmapFont.drawCentred(g, main ? "Ett äventyr i borgen Korpnäs" : flow.menuTitle(), w / 2, 200, 3, DIM);
        items(g, w, flow, 290);
        String[] help = {
            "Piltangenter eller WASD: gå     Skift: spring     Mellanslag: hoppa och klättra",
            "E: plocka upp, öppna, läs     Håll E: greppa och dra     J eller X: hugg",
            "1-5: välj plats     R: ät eller drick     Q: släpp     I: inventory     Esc: paus" };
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

    private static void hud(Graphics2D g, int w, int h, GameFlow flow, ItemPainter painter) {
        if (flow.session() == null) return;
        World world = flow.session().world;
        Body p = world.player();
        // mörkt band bakom översta raden, så att texten syns även mot himlen
        g.setColor(new Color(10, 10, 16, 170));
        g.fillRect(0, 0, w, 48);
        // hälsa
        BitmapFont.draw(g, "HÄLSA", 24, 22, 2, INK);
        int max = p.actor.maxHealth;
        for (int i = 0; i < max; i++) {
            g.setColor(i < p.actor.health ? RED : new Color(0x3a3038));
            g.fillRect(96 + i * 12, 20, 10, 18);
        }
        BitmapFont.draw(g, p.actor.health + " / " + max, 96 + max * 12 + 10, 22, 2, INK);
        // utrymmets namn
        Space s = world.spaces.get(p.spaceId);
        if (s != null) {
            int tw = BitmapFont.width(s.name, 2);
            BitmapFont.draw(g, s.name, w - tw - 24, 22, 2, INK);
        }
        // stora varelser
        for (Body b : world.bodies.values()) {
            if (b.brain == null || !"dragon".equals(b.kind) || b.brain.state == Brain.State.SLEEP) continue;
            int bw = 480, x = w / 2 - bw / 2;
            BitmapFont.drawCentred(g, "ASKVINGE", w / 2, 52, 2, GOLD);
            g.setColor(new Color(0x3a3038));
            g.fillRect(x, 72, bw, 12);
            g.setColor(new Color(0xd07030));
            g.fillRect(x, 72, bw * Math.max(0, b.actor.health) / b.actor.maxHealth, 12);
        }
        slots(g, 24, h - 100, world, painter, false);
        message(g, w, h, flow);
    }

    private static void slots(Graphics2D g, int x, int y, World world, ItemPainter painter, boolean names) {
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
            icon(g, painter, it, sx + size / 2, y + size / 2 + 12);
            String kg = num(it.massKg) + " kg";
            BitmapFont.draw(g, kg, sx + size - BitmapFont.width(kg, 1) - 5, y + size - 12, 1, INK);
        }
        int tx = x + inv.slots.length * (size + 8) + 8;
        double kg = inv.carriedKg(world);
        BitmapFont.draw(g, num(kg) + " / " + num(rules.carryMaxKg) + " kg", tx, y + 8, 2,
            kg > rules.loadedKg ? GOLD : INK);
        if (kg > rules.loadedKg) BitmapFont.draw(g, "tung last", tx, y + 30, 2, GOLD);
        if (inv.hasSword) BitmapFont.draw(g, "Svärd", tx, y + 52, 2, DIM);
    }

    /** Ritar en sak som en liten bild, med mitten av dess fot i (cx, cy). */
    public static void icon(Graphics2D g, ItemPainter painter, Body it, int cx, int cy) {
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        double f = Math.min(2.0, 0.75 / Math.max(it.sx, Math.max(it.sy, it.sz)));
        g.scale(f + 1, f + 1);
        Bounds3D box = Bounds3D.ofCentre(0, 0, 0, it.sx, it.sy, it.sz);
        painter.paint(g, new DrawItem(DrawItem.Kind.BODY, box, it.kind, it.id, Dir8.S, "", 0), false);
        g.setTransform(old);
    }

    public static String label(Body it) {
        if (it.item != null && it.item.label != null) return it.item.label;
        return Catalog.label(it.kind);
    }

    private static void inventory(Graphics2D g, int w, int h, GameFlow flow, ItemPainter painter) {
        World world = flow.session().world;
        Inventory inv = world.inventory;
        panel(g, 60, 50, w - 120, h - 100);
        BitmapFont.draw(g, "INVENTORY", 90, 76, 4, GOLD);
        slots(g, 90, 130, world, painter, true);
        int y = 230;
        for (int i = 0; i < inv.slots.length; i++) {
            int id = inv.slots[i];
            String line = (i + 1) + "  " + (id < 0 ? "-" : label(world.bodies.get(id)) + ", " + num(world.bodies.get(id).massKg) + " kg");
            BitmapFont.draw(g, line, 90, y + i * 28, 2, i == inv.selected ? INK : DIM);
        }
        BitmapFont.draw(g, "Plocka upp högst 10 kg per sak. Över 12,5 kg går det tyngre.", 90, y + 160, 2, DIM);
        // dagbok
        int jx = w / 2 + 40, jw = w / 2 - 130;
        List<String> journal = inv.journal;
        BitmapFont.draw(g, "DAGBOK  " + journal.size() + " av 10 rullar", jx, 130, 2, GOLD);
        if (journal.isEmpty()) {
            BitmapFont.draw(g, "Inga rullar lästa ännu.", jx, 170, 2, DIM);
        } else {
            int idx = Math.max(0, Math.min(journal.size() - 1, flow.journalScroll()));
            BitmapFont.draw(g, "Rulle " + (idx + 1) + "   (upp och ned bläddrar)", jx, 164, 2, DIM);
            int ly = 200;
            for (String line : BitmapFont.wrap(journal.get(idx), jw, 2)) {
                BitmapFont.draw(g, line, jx, ly, 2, INK);
                ly += 24;
            }
        }
        BitmapFont.drawCentred(g, "I eller Esc stänger", w / 2, h - 90, 2, DIM);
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
        BitmapFont.drawCentred(g, "E eller Enter stänger", w / 2, y + ph - 34, 2, new Color(0x7a6a4a));
    }

    private static void won(Graphics2D g, int w, int h, GameFlow flow) {
        menu(g, w, h, flow, h / 2 - 200);
        if (flow.session() == null) return;
        World world = flow.session().world;
        long secs = world.tick / Rules.TICKS_PER_SECOND;
        String[] lines = {
            "Tid: " + secs / 60 + " min " + secs % 60 + " s",
            "Hälsa kvar: " + world.player().actor.health + " av " + world.player().actor.maxHealth,
            "Hittade rullar: " + world.inventory.journal.size() + " av 10" };
        for (int i = 0; i < lines.length; i++) BitmapFont.drawCentred(g, lines[i], w / 2, h / 2 + 20 + i * 36, 3, INK);
    }
}
